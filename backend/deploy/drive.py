"""Publish private scheduled bundles through a dedicated rclone crypt remote."""
import argparse
from contextlib import contextmanager
from datetime import datetime, timedelta
import fcntl
import hashlib
import json
import os
from pathlib import Path
import re
import secrets
import shutil
import socket
import stat
import subprocess
import syslog
import tempfile
import time

import backup_schedule
import maintenance
import scheduled
import stack
from stack import require

ROOT = Path("/etc/timesheet-drive")
HOME = Path("/usr/local/lib/timesheet-drive")
CRON = Path("/etc/cron.d/timesheet-drive")
JOB = """# Managed by timesheet drive.py
PATH=/usr/sbin:/usr/bin:/sbin:/bin
45 * * * * root cd / && umask 077 && /usr/bin/python3 -IB /usr/local/lib/timesheet-drive/backup.pyz run
"""
RCLONE = "/usr/bin/rclone"
PREFIX = "vault:v1"
SOURCE = r"[0-9]{8}T[0-9]{6}Z-[a-z0-9_]{8}"
ATTEMPT = SOURCE + r"/[0-9a-f]{32}"
COMPLETE = "complete.json"


def private(path, kind):
    backup_schedule.trusted(path, kind)
    require(not path.stat().st_mode & 0o077, "Require private Drive settings.")


@contextmanager
def locked():
    private(ROOT, stat.S_ISDIR)
    with (ROOT / "export.lock").open("a") as lock:
        try:
            fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        except BlockingIOError:
            raise SystemExit("Another Drive command is running.")
        yield


class Remote:
    def __init__(self):
        self.limit = time.monotonic() + 3000
        self.config = ROOT / "rclone.conf"
        private(ROOT, stat.S_ISDIR)
        private(self.config, stat.S_ISREG)
        # Ask rclone itself to parse the configuration. Never echo its output.
        config = json.loads(self.call("config", "dump"))
        drive, crypt = config.get("drive", {}), config.get("vault", {})
        require(set(config) == {"drive", "vault"} and drive.get("type") == "drive"
                and drive.get("scope") == "drive.file" and drive.get("token")
                and set(drive) <= {"type", "scope", "token", "client_id", "client_secret", "team_drive"}
                and not drive.get("team_drive")
                and crypt.get("type") == "crypt" and crypt.get("remote") == "drive:TimesheetBackups"
                and crypt.get("password") and crypt.get("password2")
                and crypt.get("filename_encryption", "standard") == "standard"
                and crypt.get("directory_name_encryption", "true") == "true"
                and crypt.get("no_data_encryption", "false") == "false"
                and set(crypt) <= {"type", "remote", "password", "password2", "filename_encryption",
                                   "directory_name_encryption", "no_data_encryption"},
                "Check dedicated Drive and crypt configuration.")

    def call(self, *args, data=None):
        remaining = self.limit - time.monotonic()
        require(remaining > 0, "Drive time budget exhausted.")
        return subprocess.run(
            [RCLONE, "--config", self.config, "--ask-password=false", "--drive-skip-shortcuts",
             "--retries", "2", "--low-level-retries", "3", "--timeout", "2m", *args],
            env={"PATH": "/usr/sbin:/usr/bin:/sbin:/bin"}, input=data or b"", capture_output=True,
            timeout=remaining, check=True).stdout

    def probe(self):
        require(self.call("cat", PREFIX + "/identity") == b"timesheet-v1",
                "Check Drive destination and keys.")


def install(remove):
    require(socket.gethostname() == stack.MINI, "Expected the Ubuntu mini.")

    def check():
        require(scheduled.history().is_dir(), "Install local scheduling first.")
        Remote().probe()

    backup_schedule.install_job(remove, HOME, CRON, JOB, b"timesheet drive export",
                                backup_schedule.MODULES + ["backup_schedule", "drive"], "drive",
                                enable, check)
    print("Drive schedule removed." if remove else "Drive schedule installed at minute 45.")


def hashes(folder):
    result = {}
    for name in scheduled.CONTENTS:
        digest = hashlib.sha256()
        with (folder / name).open("rb") as stream:
            for chunk in iter(lambda: stream.read(1024 * 1024), b""):
                digest.update(chunk)
        result[name] = digest.hexdigest()
    return result


def evidence(folder):
    stamp = scheduled.eligible(folder)
    require(stamp and (folder / "SHA256SUMS").read_text() == maintenance.checksums(folder),
            "Invalid scheduled bundle.")
    release = stack.settings(folder)
    for key in ("PG_ID", "APP_ID"):
        require(re.fullmatch("sha256:[a-f0-9]{64}", release[key]), "Invalid image identity.")
    return {"name": folder.name, "completed": stamp.isoformat(), "files": hashes(folder)}


def stage(source, parent):
    require(source.parent == stack.BACKUPS and scheduled.eligible(source), "Invalid scheduled source.")
    folder = parent / source.name
    folder.mkdir(mode=0o700)
    for name in scheduled.CONTENTS:
        shutil.copyfile(source / name, folder / name, follow_symlinks=False)
    (folder / scheduled.MARKER).chmod(0o600, follow_symlinks=False)
    info = evidence(folder)
    require(source.exists() and scheduled.eligible(source) and scheduled.digest(source) == info["files"]["SHA256SUMS"],
            "Source changed during staging.")
    return folder, info


def completion(remote, name, entries):
    files = {}
    seen = set()
    for entry in entries:
        path = entry["Path"]
        require(path not in seen, "Duplicate Drive path.")
        seen.add(path)
        if entry["IsDir"]:
            continue
        parts = path.split("/", 2)
        if len(parts) == 3 and re.fullmatch(ATTEMPT, "/".join(parts[:2])):
            files.setdefault("/".join(parts[:2]), set()).add(parts[2])
    result = None
    for attempt, names in files.items():
        if COMPLETE not in names:
            print("Incomplete attempt", attempt)
            continue
        require(names == {"data/" + item for item in scheduled.CONTENTS} | {COMPLETE}
                and result is None, "Incomplete or ambiguous published backup.")
        path = PREFIX + "/" + attempt
        info = json.loads(remote.call("cat", path + "/" + COMPLETE))
        require(info["name"] == name and set(info["files"]) == scheduled.CONTENTS
                and all(re.fullmatch("[0-9a-f]{64}", h) for h in info["files"].values())
                and datetime.fromisoformat(info["completed"]).utcoffset() == timedelta(0),
                "Invalid Drive completion.")
        result = (path, info)
    return result


def inventory(remote, selected=None, *, listing=False):
    remote.probe()
    groups = {}
    for entry in json.loads(remote.call("lsjson", PREFIX, "-R")):
        name = entry["Path"].split("/")[0]
        if re.fullmatch(SOURCE, name) and (selected is None or selected == name):
            groups.setdefault(name, []).append(entry)
    results = {}
    for name, entries in groups.items():
        try:
            item = completion(remote, name, entries)
        except (SystemExit, ValueError, KeyError, TypeError, subprocess.CalledProcessError):
            if not listing:
                raise
            print("Unavailable or ambiguous", name)
            continue
        if item:
            results[name] = item
    return results


def publish(remote, folder, info, existing):
    if existing:
        path, saved = existing
        require(saved == info, "Conflicting remote backup.")
    else:
        path = f"{PREFIX}/{folder.name}/{secrets.token_hex(16)}"
        remote.call("copy", folder, path + "/data", "--immutable")
    remote.call("check", folder, path + "/data", "--download")
    if not existing:
        remote.call("rcat", path + "/" + COMPLETE, data=json.dumps(info).encode())
    require(inventory(remote, folder.name).get(folder.name) == (path, info), "Unconfirmed Drive publication.")


def download(remote, item, parent):
    path, info = item
    folder = parent / info["name"]
    folder.mkdir(mode=0o700)
    for name in scheduled.CONTENTS:
        remote.call("copyto", path + "/data/" + name, folder / name, "--immutable")
        (folder / name).chmod(0o600)
    require(evidence(folder) == info, "Downloaded backup failed verification.")
    return folder


def clean_scratch(record):
    if not record.exists():
        return
    saved = json.loads(record.read_text())
    require(re.fullmatch(r"stage-[a-z0-9_]{8}", saved["name"]), "Unexpected scratch path.")
    scratch = ROOT / saved["name"]
    if os.path.lexists(scratch):
        private(scratch, stat.S_ISDIR)
        info = scratch.lstat()
        require([info.st_dev, info.st_ino] == saved["identity"], "Scratch directory changed.")
        for folder in scratch.iterdir():
            private(folder, stat.S_ISDIR)
            require(re.fullmatch(SOURCE, folder.name), "Unexpected scratch contents.")
            for path in folder.iterdir():
                require(path.name in scheduled.CONTENTS and stat.S_ISREG(path.lstat().st_mode),
                        "Unexpected staged file.")
                path.unlink()
            folder.rmdir()
        scratch.rmdir()
    record.unlink()


@contextmanager
def staging():
    record = ROOT / "scratch.json"
    clean_scratch(record)
    scratch = Path(tempfile.mkdtemp(dir=ROOT, prefix="stage-"))
    info = scratch.stat()
    scheduled.write_json(record, dict(name=scratch.name, identity=[info.st_dev, info.st_ino]))
    try:
        yield scratch
    finally:
        clean_scratch(record)


def prune(remote, confirm):
    copies = inventory(remote)
    ordered = sorted(copies.values(), key=lambda item: item[1]["completed"], reverse=True)
    victims = ordered[14:]
    if not victims:
        print("Nothing to prune.")
        return
    token = hashlib.sha256(json.dumps(ordered, sort_keys=True).encode()).hexdigest()
    for _, info in victims:
        print("Expire", info["name"])
    if not confirm:
        print("Review and confirm with prune --confirm", token)
        return
    require(token == confirm, "Preview changed.")
    for item in ordered:
        with staging() as parent:
            download(remote, item, parent)
    require(inventory(remote) == copies, "Drive changed during verification.")
    for path, _ in victims:
        # Never purge a tree or delete unrecognised entries.
        remote.call("deletefile", path + "/" + COMPLETE)
        for name in scheduled.CONTENTS:
            remote.call("deletefile", path + "/data/" + name)


def local_sources(state):
    # History survives local rotation. Ignore already expired pre-installation backups.
    sources = {}
    for attempt in scheduled.history().glob("*.json"):
        event = json.loads(attempt.read_text())
        name = event["bundle"]
        if name:
            require(re.fullmatch(SOURCE, name), "Invalid local backup name.")
            if event["time"] >= state["enabled"] or (stack.BACKUPS / name).exists() or name in state["pending"]:
                sources[name] = datetime.fromisoformat(event["time"])
    return sources


def save(state):
    scheduled.write_json(ROOT / "state.json", state)


def update(action, name):
    state = json.loads((ROOT / "state.json").read_text())
    uploaded = state["uploaded"]
    sources = local_sources(state)
    pending = sorted(set(sources) - set(uploaded) - set(state["acknowledged"]), key=sources.get, reverse=True)
    lost = [key for key in pending if not (stack.BACKUPS / key).exists()]
    if action == "acknowledge":
        require(name in lost, "Expected a missing local source.")
        state["acknowledged"].append(name)
        save(state)
        return
    if action == "status":
        print("Last attempt", state.get("attempt"), state["outcome"])
        print("Last verified", state.get("last"))
        overdue = False
        for key in pending:
            print("Lost" if key in lost else "Pending", key)
            overdue |= scheduled.now() >= sources[key] + timedelta(hours=2)
        copies = inventory(Remote())
        for key in sorted(uploaded, key=lambda k: uploaded[k]["completed"], reverse=True)[:14]:
            require(key in copies and copies[key][1] == uploaded[key], "Missing or conflicting remote completion.")
        require(not lost and not overdue and state["outcome"] in ("success", "waiting"),
                "Check export history and retry.")
        return

    state.update(attempt=scheduled.now().isoformat(), outcome="running", pending=pending)
    save(state)
    syslog.syslog("Drive export started")
    try:
        if pending:
            remote = Remote()
            for key in pending:
                if key in lost:
                    continue
                print("Checking", key)
                with staging() as parent:
                    folder, info = stage(stack.BACKUPS / key, parent)
                    publish(remote, folder, info, inventory(remote, key).get(key))
                uploaded[key] = info
                state["last"] = [key, scheduled.now().isoformat()]
                state["pending"].remove(key)
                save(state)
                syslog.syslog("Verified Drive export " + key)
        state["outcome"] = "success"
    except (Exception, SystemExit):
        state["outcome"] = "failed"
        raise
    finally:
        save(state)
        syslog.syslog("Drive export " + state["outcome"])
    require(not lost, "Unacknowledged lost exports.")


def enable(refresh):
    if not (ROOT / "state.json").exists():
        save(dict(enabled=scheduled.now().isoformat(), uploaded={}, pending=[], acknowledged=[], outcome="waiting"))


def main():
    parser = argparse.ArgumentParser()
    actions = parser.add_subparsers(dest="action", required=True)
    for name in ("install", "remove", "run", "status", "list", "init"):
        actions.add_parser(name)
    actions.add_parser("acknowledge").add_argument("name")
    actions.add_parser("prune").add_argument("--confirm")
    recover = actions.add_parser("download")
    recover.add_argument("name")
    recover.add_argument("destination", type=Path)
    args = parser.parse_args()
    require(os.geteuid() == 0, "Use sudo.")
    os.umask(0o077)
    syslog.openlog("timesheet-drive")
    try:
        with locked():
            if args.action in ("install", "remove"):
                install(args.action == "remove")
            elif args.action in ("run", "status", "acknowledge"):
                update(args.action, getattr(args, "name", None))
            else:
                remote = Remote()
                if args.action == "init":
                    remote.call("rcat", PREFIX + "/identity", "--immutable", data=b"timesheet-v1")
                    remote.probe()
                elif args.action == "prune":
                    prune(remote, args.confirm)
                elif args.action == "list":
                    for key in sorted(inventory(remote, listing=True), reverse=True):
                        print(key)
                else:
                    private(args.destination, stat.S_ISDIR)
                    print(download(remote, inventory(remote, args.name)[args.name], args.destination))
    except (Exception, SystemExit) as error:
        # Never pass through rclone stderr, configuration values or payload data.
        reason = str(error) if isinstance(error, SystemExit) else type(error).__name__
        message = f"Drive {args.action} failed: {reason}"
        syslog.syslog(syslog.LOG_ERR, message)
        raise SystemExit(message) from None


if __name__ == "__main__":
    main()
