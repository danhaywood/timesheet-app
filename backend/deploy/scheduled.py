"""Unattended backups for the installed Compose project."""
import argparse
from datetime import datetime, timedelta, timezone
import hashlib
import json
import os
from pathlib import Path
import re
import stat
import subprocess
import syslog
import tempfile
import time

import maintenance
import stack
from stack import require

MARKER = ".scheduled.json"
CONTENTS = {*maintenance.FILES, "SHA256SUMS", MARKER}


def now():
    return datetime.now(timezone.utc)


def write_json(path, value):
    with tempfile.NamedTemporaryFile(dir=path.parent, mode="w", delete=False) as tmp:
        json.dump(value, tmp)
        tmp.write("\n")
    Path(tmp.name).replace(path)


def digest(folder):
    return hashlib.sha256((folder / "SHA256SUMS").read_bytes()).hexdigest()


def eligible(folder):
    info = folder.lstat()
    if (not re.fullmatch(r"[0-9]{8}T[0-9]{6}Z-[a-z0-9_]{8}", folder.name)
            or info.st_uid != os.geteuid() or not stat.S_ISDIR(info.st_mode)
            or stat.S_IMODE(info.st_mode) != 0o700
            or {p.name for p in folder.iterdir()} != CONTENTS):
        return None
    for name in CONTENTS:
        info = (folder / name).lstat()
        if (not stat.S_ISREG(info.st_mode) or info.st_nlink != 1 or info.st_uid != os.geteuid()
                or info.st_mode & 0o022 or (name == MARKER and info.st_mode & 0o077)):
            return None
    try:
        marker = json.loads((folder / MARKER).read_text())
        if marker["name"] == folder.name and marker["digest"] == digest(folder):
            stamp = datetime.fromisoformat(marker["completed"])
            if stamp.utcoffset() == timedelta(0):
                return stamp
    except (ValueError, KeyError, TypeError):
        pass
    return None


def finish_cleanup(pending):
    # Resume only an already authorised deletion, even if the marker went first.
    plan = json.loads(pending.read_text())
    folder = stack.BACKUPS / plan["name"]
    require(folder.parent == stack.BACKUPS and folder.name == plan["name"], "Invalid cleanup path.")
    if os.path.lexists(folder):
        info = folder.lstat()
        require(stat.S_ISDIR(info.st_mode) and info.st_uid == os.geteuid()
                and stat.S_IMODE(info.st_mode) == 0o700 and [info.st_dev, info.st_ino] == plan["directory"],
                "Cleanup directory changed.")
        entries = list(folder.iterdir())
        for path in entries:
            file = path.lstat()
            require(path.name in CONTENTS and stat.S_ISREG(file.st_mode)
                    and [file.st_ino, file.st_ctime_ns] == plan["files"][path.name],
                    "Cleanup contents changed.")
        for path in entries:
            path.unlink()
        folder.rmdir()
    pending.unlink()


def rotate(current):
    pending = history() / "pending-cleanup"
    if pending.exists():
        finish_cleanup(pending)
    older = []
    for folder in stack.BACKUPS.iterdir():
        stamp = eligible(folder)
        if stamp and folder != current:
            older.append((stamp, folder))
    for _, folder in sorted(older, reverse=True)[6:]:
        info = folder.lstat()
        files = {}
        for name in CONTENTS:
            file = (folder / name).lstat()
            files[name] = [file.st_ino, file.st_ctime_ns]
        write_json(pending, dict(name=folder.name, directory=[info.st_dev, info.st_ino], files=files))
        finish_cleanup(pending)


class RecoveryFailure(Exception):
    """The original release could not be verified after the snapshot attempt."""


def snapshot():
    if os.path.lexists(stack.BACKUPS):
        info = stack.BACKUPS.lstat()
        require(stat.S_ISDIR(info.st_mode) and info.st_uid == os.geteuid()
                and not info.st_mode & 0o077, "Expected private backup storage.")
    installed = stack.verify_live()
    try:
        folder = maintenance.snapshot(installed, resume=True)
    finally:
        # A dump error can also be followed by a failed restart.
        try:
            limit = time.monotonic() + 120
            while not stack.ready():
                require(time.monotonic() < limit, "Backend readiness timed out.")
                time.sleep(2)
            require(stack.verify_live() == installed, "Running release changed during backup.")
        except (Exception, SystemExit) as error:
            raise RecoveryFailure from error
    write_json(folder / MARKER, dict(name=folder.name, digest=digest(folder), completed=now().isoformat()))
    require(eligible(folder), "Invalid scheduled bundle.")
    return folder


def history():
    return stack.ROOT / "backup-history"


def record(path, outcome, folder=None):
    event = dict(outcome=outcome, time=now().isoformat(), bundle=folder.name if folder else None)
    message = f"{event['time']} {outcome} {folder or ''}"
    syslog.syslog(message)
    print(message, flush=True)
    write_json(path, event)


def run():
    # One file per attempt keeps lock rejections separate from a concurrent success.
    attempt = history() / (now().isoformat() + f"-{os.getpid()}.json")
    stage = "maintenance lock"
    folder = None
    record(attempt, "started")
    try:
        with stack.maintenance():
            stage = "snapshot"
            folder = snapshot()
            stage = "cleanup"
            rotate(folder)
            record(attempt, "success", folder)
    except (Exception, SystemExit) as error:
        if isinstance(error, RecoveryFailure):
            stage = "backend recovery"
        record(attempt, f"failed during {stage} ({type(error).__name__})", folder)
        return 1
    return 0


def deadline(utc):
    local = utc.astimezone().replace(tzinfo=None)
    due = local.replace(hour=3, minute=15, second=0, microsecond=0)
    if local < due + timedelta(hours=1):
        due -= timedelta(days=1)
    # Interpret the chosen calendar date with its own local UTC offset.
    return due.astimezone(timezone.utc)


def status():
    installed = datetime.fromisoformat((history() / "enabled").read_text())
    attempts = sorted(history().glob("*.json"), reverse=True)
    latest = json.loads(attempts[0].read_text()) if attempts else None
    print("Latest attempt:", attempts[0].stem if latest else "none", latest["outcome"] if latest else "")
    failed = latest and latest["outcome"] != "success"
    due = deadline(now())
    for attempt in attempts:
        name = json.loads(attempt.read_text())["bundle"]
        if not name:
            continue
        folder = stack.BACKUPS / name
        try:
            if folder.parent == stack.BACKUPS:
                stamp = eligible(folder)
                if stamp and (folder / "SHA256SUMS").read_text() == maintenance.checksums(folder):
                    print("Last intact scheduled backup:", stamp.isoformat(), folder)
                    if stamp >= due or due < installed:
                        return int(bool(failed))
                    break
        except (OSError, ValueError, subprocess.CalledProcessError):
            pass
        print("Missing or corrupt scheduled backup:", name)
        failed = True
    if due >= installed:
        print("Missed scheduled backup since", due.astimezone().isoformat())
        return 1
    print("Awaiting first scheduled backup")
    return int(bool(failed))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=("run", "status"))
    action = parser.parse_args().action
    require(os.geteuid() == 0, "Use sudo.")
    syslog.openlog("timesheet-backup")
    raise SystemExit(run() if action == "run" else status())


if __name__ == "__main__":
    main()
