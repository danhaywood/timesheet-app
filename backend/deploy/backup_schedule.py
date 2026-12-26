"""Install or remove the mini's root cron job from a reviewed checkout."""
import argparse
import os
from pathlib import Path
import socket
import stat
import tempfile
import zipfile

import scheduled
import stack
from stack import require

HOME = Path("/usr/local/lib/timesheet-backup")
CRON = Path("/etc/cron.d/timesheet-backup")
JOB = """# Managed by timesheet backup_schedule.py
PATH=/usr/sbin:/usr/bin:/sbin:/bin
15 3 * * * root cd / && umask 077 && /usr/bin/python3 -IB /usr/local/lib/timesheet-backup/backup.pyz run
"""
OWNER = b"timesheet scheduled backup"
MODULES = ["stack", "maintenance", "release", "check_migrations", "scheduled"]


def trusted(path, kind):
    info = path.lstat()
    require(kind(info.st_mode) and info.st_uid == os.geteuid() and not info.st_mode & 0o022,
            f"Unsafe ownership, type or permissions on {path}")


def configure(remove):
    require(socket.gethostname() == stack.MINI, "Expected the Ubuntu mini.")
    with stack.maintenance():
        install_job(remove, HOME, CRON, JOB, OWNER, MODULES, "scheduled", enable_local, stack.verify_live)
    if remove:
        print("Removed schedule. Backups and history retained.")
    else:
        print("Installed", CRON, "for 03:15 local time.")


def enable_local(refresh):
    history = scheduled.history()
    history.mkdir(mode=0o700, exist_ok=True)
    trusted(history, stat.S_ISDIR)
    enabled = history / "enabled"
    if not refresh or not enabled.exists():
        with tempfile.NamedTemporaryFile(dir=history, mode="w", delete=False) as tmp:
            tmp.write(scheduled.now().isoformat())
        Path(tmp.name).replace(enabled)


def install_job(remove, home, cron, job, owner, modules, entry, enable, preflight):
    app = home / "backup.pyz"
    for directory in (home.parent, cron.parent):
        trusted(directory, stat.S_ISDIR)
    if os.path.lexists(cron):
        trusted(cron, stat.S_ISREG)
        require(cron.read_text() == job, "Keep unrelated cron file.")
    if os.path.lexists(home):
        trusted(home, stat.S_ISDIR)
        require(set(home.iterdir()) <= {app}, "Unexpected helper directory contents.")
        if os.path.lexists(app):
            trusted(app, stat.S_ISREG)
            with zipfile.ZipFile(app) as archive:
                require(archive.comment == owner, "Unexpected helper archive.")
    if remove:
        cron.unlink(missing_ok=True)
        app.unlink(missing_ok=True)
        if home.exists():
            home.rmdir()
        return

    stack.run("systemctl", "is-active", "--quiet", "cron.service")
    preflight()
    home.mkdir(mode=0o700, exist_ok=True)
    with tempfile.NamedTemporaryFile(dir=home, delete=False) as tmp:
        with zipfile.ZipFile(tmp, "w") as archive:
            archive.comment = owner
            for module in modules:
                source = Path(__file__).with_name(module + ".py")
                archive.write(source, source.name)
            archive.writestr("__main__.py", f"import {entry}\n{entry}.main()\n")
    candidate = Path(tmp.name)
    try:
        stack.output("/usr/bin/python3", "-IB", candidate, "--help")
        candidate.replace(app)
    finally:
        candidate.unlink(missing_ok=True)
    enable(cron.exists())
    with tempfile.NamedTemporaryFile(dir=cron.parent, prefix=".timesheet-", mode="w", delete=False) as tmp:
        tmp.write(job)
        os.fchmod(tmp.fileno(), 0o644)
    Path(tmp.name).replace(cron)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=("install", "remove"))
    configure(parser.parse_args().action == "remove")
