import contextlib
from datetime import datetime, timedelta, timezone
import io
import os
from pathlib import Path
import subprocess
import tempfile
import time
import unittest
from unittest.mock import patch

import backup_schedule as installer
import maintenance
import scheduled
import stack


class Schedule(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name).resolve()
        self.mock(stack, "ROOT", self.root)
        self.mock(stack, "BACKUPS", self.root / "backups")
        stack.BACKUPS.mkdir(mode=0o700)
        self.mock(stack, "maintenance", contextlib.nullcontext)
        self.live = self.mock(stack, "verify_live", return_value={"REVISION": "a"})
        self.ready = self.mock(stack, "ready", return_value=True)
        self.snapshot = self.mock(maintenance, "snapshot", side_effect=self.bundle)
        self.mock(scheduled.syslog, "syslog")
        scheduled.history().mkdir(mode=0o700)
        (scheduled.history() / "enabled").write_text(scheduled.now().isoformat())

    def mock(self, *args, **kwargs):
        obj = patch.object(*args, **kwargs)
        self.addCleanup(obj.stop)
        return obj.start()

    def bundle(self, *args, **kwargs):
        folder = Path(tempfile.mkdtemp(prefix="20261226T031500Z-", dir=stack.BACKUPS))
        for name in maintenance.FILES:
            (folder / name).write_text(name)
        (folder / "SHA256SUMS").write_text(maintenance.checksums(folder))
        return folder

    def test_install_refresh_minimal_environment_and_removal(self):
        cron = self.root / "cron"
        home = self.root / "home"
        self.mock(installer, "CRON", cron)
        self.mock(installer, "HOME", home)
        self.mock(installer.socket, "gethostname", return_value=stack.MINI)
        self.mock(stack, "run")
        other = self.root / "another-job"
        other.touch()
        cron.write_text("other")
        with self.assertRaises(SystemExit):
            installer.configure(False)
        self.assertEqual(cron.read_text(), "other")
        cron.unlink()
        installer.configure(False)
        first = (scheduled.history() / "enabled").read_text()
        installer.configure(False)
        self.assertEqual(first, (scheduled.history() / "enabled").read_text())
        self.assertEqual(cron.read_text().count("15 3 * * * root"), 1)
        subprocess.run(["/usr/bin/python3", "-IB", home / "backup.pyz", "--help"],
                       env={"PATH": "/usr/sbin:/usr/bin:/sbin:/bin"}, cwd="/", check=True)
        # Exercise the installed modules from / with only the machine-specific calls stubbed.
        subprocess.run(["/usr/bin/python3", "-IB", "-c", """
from pathlib import Path
import contextlib, sys
sys.path.insert(0, sys.argv[1])
import scheduled, stack, maintenance
stack.ROOT = Path(sys.argv[2])
stack.BACKUPS = stack.ROOT / "backups"
stack.maintenance = contextlib.nullcontext
stack.verify_live = lambda: {"REVISION": "a"}
stack.ready = lambda: True
maintenance.snapshot = lambda installed, resume: Path(sys.argv[3])
sys.exit(scheduled.run() or scheduled.status())
""", home / "backup.pyz", self.root, self.bundle()], env={"PATH": "/usr/sbin:/usr/bin:/sbin:/bin"}, cwd="/", check=True)
        installer.configure(True)
        installer.configure(True)
        self.assertTrue(other.exists() and scheduled.history().exists())
        self.assertFalse(home.exists() or cron.exists())

    def test_retention_only_removes_marked_private_bundles(self):
        manual, upgrade, incomplete = self.bundle(), self.bundle(), self.bundle()
        (incomplete / "backend.tar").unlink()
        linked, extra, damaged = [scheduled.snapshot() for _ in range(3)]
        (linked / "backend.tar").unlink()
        (linked / "backend.tar").symlink_to(manual / "backend.tar")
        (extra / "notes").touch()
        (damaged / scheduled.MARKER).write_text("{}")
        bundles = [scheduled.snapshot() for _ in range(8)]
        scheduled.rotate(bundles[-1])
        self.assertFalse(bundles[0].exists())
        for folder in [manual, upgrade, incomplete, linked, extra, damaged, *bundles[1:]]:
            self.assertTrue(folder.is_dir())

    def test_partial_deletion_is_retried_on_next_success(self):
        oldest = scheduled.snapshot()
        for _ in range(6):
            scheduled.snapshot()
        unlink = Path.unlink

        def interrupt(path, *args, **kwargs):
            if path.parent == oldest and len(list(oldest.iterdir())) < len(scheduled.CONTENTS):
                raise OSError("interrupted cleanup")
            unlink(path, *args, **kwargs)

        with patch.object(Path, "unlink", interrupt):
            self.assertEqual(scheduled.run(), 1)
        self.assertTrue(oldest.exists())
        self.assertEqual(scheduled.status(), 1)
        self.assertEqual(scheduled.run(), 0)
        self.assertFalse(oldest.exists())
        self.assertEqual(len(list(stack.BACKUPS.iterdir())), 7)

    def test_busy_or_failed_run_never_prunes(self):
        rotate = self.mock(scheduled, "rotate")
        with patch.object(stack, "maintenance", side_effect=SystemExit("busy")):
            self.assertEqual(scheduled.run(), 1)
            self.live.assert_not_called()
        for failure in (OSError("dump failed"), SystemExit("checksum mismatch")):
            self.snapshot.side_effect = failure
            self.assertEqual(scheduled.run(), 1)
            self.assertEqual(scheduled.status(), 1)
        rotate.assert_not_called()

    def test_timeout_and_wrong_release_never_mark_success(self):
        self.ready.return_value = False
        with patch.object(time, "monotonic", side_effect=[0, 121]):
            self.assertEqual(scheduled.run(), 1)
        self.ready.return_value = True
        self.live.side_effect = [{"REVISION": "a"}, {"REVISION": "b"}]
        self.assertEqual(scheduled.run(), 1)
        self.assertFalse(list(stack.BACKUPS.glob("*/.scheduled.json")))

    def test_cleanup_failure_retry_and_corruption(self):
        with patch.object(scheduled, "rotate", side_effect=OSError("cleanup failed")):
            self.assertEqual(scheduled.run(), 1)
        first, = stack.BACKUPS.iterdir()
        self.assertEqual(scheduled.status(), 1)
        self.assertEqual(scheduled.run(), 0)
        self.assertEqual(scheduled.status(), 0)
        second, = set(stack.BACKUPS.iterdir()) - {first}
        (second / "backend.tar").write_text("corruption")
        with contextlib.redirect_stdout(io.StringIO()) as log:
            self.assertEqual(scheduled.status(), 1)
        self.assertIn(str(first), log.getvalue())

    def test_first_run_grace_and_clock_changes(self):
        self.addCleanup(time.tzset)
        with patch.dict(os.environ, TZ="Europe/London"):
            time.tzset()
            for month, day, hour in [(3, 29, 2), (10, 25, 3)]:
                due = datetime(2026, month, day, hour, 15, tzinfo=timezone.utc)
                (scheduled.history() / "enabled").write_text((due - timedelta(minutes=1)).isoformat())
                with patch.object(scheduled, "now", return_value=due + timedelta(minutes=59)):
                    self.assertEqual(scheduled.status(), 0)
                self.bundle()
                with patch.object(scheduled, "now", return_value=due + timedelta(hours=1)):
                    self.assertEqual(scheduled.status(), 1)
