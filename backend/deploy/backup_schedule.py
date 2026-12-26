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
    app = HOME / "backup.pyz"
    with stack.maintenance():
        for directory in (HOME.parent, CRON.parent):
            trusted(directory, stat.S_ISDIR)
        if os.path.lexists(CRON):
            trusted(CRON, stat.S_ISREG)
            require(CRON.read_text() == JOB, "Keep unrelated cron file.")
        if os.path.lexists(HOME):
            trusted(HOME, stat.S_ISDIR)
            require(set(HOME.iterdir()) <= {app}, "Unexpected helper directory contents.")
            if os.path.lexists(app):
                trusted(app, stat.S_ISREG)
                with zipfile.ZipFile(app) as archive:
                    require(archive.comment == OWNER, "Unexpected helper archive.")
        if remove:
            CRON.unlink(missing_ok=True)
            app.unlink(missing_ok=True)
            if HOME.exists():
                HOME.rmdir()
            print("Removed schedule. Backups and history retained.")
            return

        stack.run("systemctl", "is-active", "--quiet", "cron.service")
        stack.verify_live()
        HOME.mkdir(mode=0o700, exist_ok=True)
        history = scheduled.history()
        history.mkdir(mode=0o700, exist_ok=True)
        trusted(history, stat.S_ISDIR)
        with tempfile.NamedTemporaryFile(dir=HOME, delete=False) as tmp:
            with zipfile.ZipFile(tmp, "w") as archive:
                archive.comment = OWNER
                for module in MODULES:
                    source = Path(__file__).with_name(module + ".py")
                    archive.write(source, source.name)
                archive.writestr("__main__.py", "import scheduled\nscheduled.main()\n")
        candidate = Path(tmp.name)
        try:
            stack.output("/usr/bin/python3", "-IB", candidate, "--help")
            candidate.replace(app)
        finally:
            candidate.unlink(missing_ok=True)
        enabled = history / "enabled"
        if not CRON.exists() or not enabled.exists():
            with tempfile.NamedTemporaryFile(dir=history, mode="w", delete=False) as tmp:
                tmp.write(scheduled.now().isoformat())
            Path(tmp.name).replace(enabled)
        with tempfile.NamedTemporaryFile(dir=CRON.parent, prefix=".timesheet-", mode="w", delete=False) as tmp:
            tmp.write(JOB)
            os.fchmod(tmp.fileno(), 0o644)
        Path(tmp.name).replace(CRON)
        print("Installed", CRON, "for 03:15 local time.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("action", choices=("install", "remove"))
    configure(parser.parse_args().action == "remove")
