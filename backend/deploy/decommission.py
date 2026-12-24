"""Conservative, separately confirmed retirement of the mini's old H2 service."""
import argparse
import grp
import json
import hashlib
import os
from pathlib import Path
import pwd
import re
import shutil
import socket
import subprocess
import zipfile

import stack
from release import output, run

# SHA-256 of the H2 unit and helper versions shipped before Compose.
KNOWN = {
    "etc/systemd/system/timesheet.service": {
        "0dcad515504f6c82dc32f51a207f1a397c555bcbb7aec610bfe04839778ed3ae",
        "945bad46e7ce16e6a3957c772fa876da9f14dca78a0ec796018c4f3f52de0490"},
    "usr/local/sbin/timesheet-backup": {
        "dac54187811bdd2b63123111a38700de12172de5e8b082cdfdaef01173f3174d",
        "036aa7ef42800e5795e5a70c26f0a76475b7b779cbf16e12efe3178b96d3c184",
        "69828ef6ed32b2491a5e94ec51946154a51c7652417d42cd1852afa6ce048774",
        "e6d70d9576c67e53294c8fc4128bcd7f2dc0e2010e694f77f4022496a86abefd"}
}
REV = r"[0-9a-f]{40}([0-9a-f]{24})?"
JDK = r"21[.][a-zA-Z0-9.+_-]+"


def regular(path):
    return path.is_file() and not path.is_symlink() and path.stat().st_nlink == 1


def release_jar(path):
    if not regular(path) or not zipfile.is_zipfile(path):
        return False
    with zipfile.ZipFile(path) as jar:
        return "BOOT-INF/classes/com/danhaywood/timesheetapp/TimesheetApplication.class" in jar.namelist()


def inventory(root, origin, sdk, mounts):
    base = root / "opt/timesheet"
    state = root / "var/lib/timesheet"
    config = root / "etc/timesheet"
    files, trees, dirs = [], [], []
    for path in [base, base / "releases", base / "jdks", state, config, *(root / f for f in KNOWN)]:
        stack.require(path.resolve() == path, f"Unexpected link at {path}. Inspect before proceeding.")
    stack.require(not any(state.glob("*.mv.db")), "A database remains. Inspect the cutover first.")
    for name, checksums in KNOWN.items():
        path = root / name
        if regular(path) and hashlib.sha256(path.read_bytes()).hexdigest() in checksums:
            files.append(path)
        elif path.exists():
            print("Keep unrecognised file", path)
    env = config / "access.env"
    if regular(env) and env.read_text().splitlines() == ["TIMESHEET_SERVE_ORIGIN=" + origin]:
        files.append(env)
    for suffix in ("trace.db", "lock.db", "temp.db"):
        path = state / ("bookings." + suffix)
        if regular(path):
            files.append(path)
    for link, folder, pattern in (("current", "releases", REV), ("java", "jdks", JDK)):
        parent = base / folder
        pointer = base / link
        if pointer.is_symlink():
            target = pointer.readlink()
            if target.parent == parent and re.fullmatch(pattern, target.name):
                files.append(pointer)
            else:
                print("Keep unexpected link", pointer)
        for item in parent.glob("*"):
            if item.is_symlink() or not item.is_dir() or not re.fullmatch(pattern, item.name):
                print("Keep unknown path", item)
                continue
            if folder == "releases":
                jar = item / "timesheet.jar"
                if release_jar(jar):
                    files.append(jar)
                dirs.append(item)
            elif (regular(item / "release") and (sdk / item.name).is_dir() and
                  subprocess.run(["diff", "-qr", "--no-dereference", item, sdk / item.name],
                                 stdout=subprocess.DEVNULL).returncode == 0):
                trees.append(item)
            else:
                print("Keep unmatched runtime", item)
        dirs.append(parent)
    dirs.extend([base, config, state])
    for path in files + trees + dirs:
        stack.require(not any(m == path or m.is_relative_to(path) or
                              (path.is_relative_to(m) and m != root and m != root / "var" and
                               m != root / "opt") for m in mounts), f"Inspect mount at {path}")
    return files, trees, dirs


def unused_account(state):
    try:
        user = pwd.getpwnam("timesheet")
        group = grp.getgrnam("timesheet")
    except KeyError:
        return False
    if (user.pw_dir != str(state) or user.pw_shell != "/usr/sbin/nologin" or
            user.pw_gid != group.gr_gid or group.gr_mem or
            not 0 < user.pw_uid < 1000 or not 0 < user.pw_gid < 1000 or
            999 in (user.pw_uid, user.pw_gid) or
            any(u.pw_name != "timesheet" and (u.pw_gid == user.pw_gid or u.pw_uid == user.pw_uid)
                for u in pwd.getpwall()) or any("timesheet" in g.gr_mem for g in grp.getgrall())):
        return False
    if subprocess.run(["pgrep", "-u", str(user.pw_uid)], stdout=subprocess.DEVNULL).returncode != 1:
        return False
    # Preserve the account on scan errors or any retained ownership.
    scan = subprocess.run(["find", "/", "(", "-path", "/proc", "-o", "-path", "/sys", ")", "-prune",
                           "-o", "(", "-uid", str(user.pw_uid), "-o", "-gid", str(user.pw_gid),
                           ")", "!", "-path", str(state), "-print", "-quit"], stdout=subprocess.PIPE)
    return scan.returncode == 0 and not scan.stdout


def plan():
    stack.require(socket.gethostname() == stack.MINI, "Unexpected host.")
    data = stack.verify_live()
    show = lambda field: output("systemctl", "show", "timesheet.service", "-p", field, "--value")
    stack.require(show("ActiveState") == "inactive" and
                  (show("UnitFileState") == "disabled" or show("LoadState") == "not-found") and
                  not show("DropInPaths"), "The native service must be inactive and disabled or absent.")
    mounts = {Path(p) for p in output("findmnt", "-rn", "-o", "TARGET").splitlines()}
    for ref in output("docker", "ps", "-aq").splitlines():
        for source in json.loads(stack.inspect("container", ref, "json .Mounts")):
            mounts.add(Path(source["Source"]))
    sdk = Path("/home/danhaywood/.sdkman/candidates/java")
    paths = inventory(Path("/"), data["ORIGIN"], sdk, mounts)
    return paths, unused_account(Path("/var/lib/timesheet"))


def main(apply):
    paths, account = plan()
    for kind, group in zip(("Remove", "Remove matched runtime", "Remove if empty"), paths):
        for path in group:
            if path.exists() or path.is_symlink():
                print(kind, path)
    print("Remove" if account else "Keep if present", "timesheet user and group")
    print("Keep credentials, Compose state, Tailscale, backups, checkout, SDKMAN and unknown files.")
    if not apply:
        print("Preview only. Use --apply after verifying private access.")
        return
    phrase = "DECOMMISSION " + stack.MINI
    stack.require(os.isatty(0) and input(f"Type {phrase} to proceed: ") == phrase, "Cancelled.")
    stack.require(plan() == (paths, account), "Inventory changed. Preview again.")
    files, trees, dirs = paths
    for path in files:
        path.unlink()
    run("systemctl", "daemon-reload")
    for tree in trees:
        shutil.rmtree(tree)
    for path in dirs:
        if path.is_dir():
            if any(path.iterdir()):
                print("Retained contents in", path)
            else:
                path.rmdir()
    state = Path("/var/lib/timesheet")
    if account and not state.exists() and unused_account(state):
        run("userdel", "timesheet")
        if subprocess.run(["getent", "group", "timesheet"], stdout=subprocess.DEVNULL).returncode == 0:
            run("groupdel", "timesheet")
    stack.verify_live()


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--apply", action="store_true")
    args = parser.parse_args()
    with stack.maintenance():
        main(args.apply)
