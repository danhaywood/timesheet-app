import contextlib
import io
import json
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest
from datetime import timedelta
from unittest.mock import Mock, patch

import drive
from drive_fixture import LocalCrypt
import maintenance
import scheduled
import stack


class DriveTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name).resolve()
        self.replace(drive, "ROOT", self.root)
        self.replace(stack, "ROOT", self.root)
        self.replace(stack, "BACKUPS", self.root / "backups")
        self.replace(drive, "RCLONE", shutil.which("rclone"))
        self.replace(drive.syslog, "syslog", Mock())
        stack.BACKUPS.mkdir(mode=0o700)
        scheduled.history().mkdir()
        drive.enable(False)

    def replace(self, obj, name, value):
        change = patch.object(obj, name, value)
        self.addCleanup(change.stop)
        return change.start()

    def bundle(self, n=1):
        folder = stack.BACKUPS / f"20261226T031500Z-{n:08d}"
        folder.mkdir(mode=0o700)
        for name in maintenance.FILES:
            (folder / name).write_text(name)
        image = "sha256:" + "1" * 64
        (folder / "release.json").write_text(json.dumps(dict(APP_ID=image, PG_ID=image,
            REVISION="b" * 40, VOLUME=stack.VOLUME, DATABASE="timesheet")))
        (folder / "SHA256SUMS").write_text(maintenance.checksums(folder))
        scheduled.write_json(folder / scheduled.MARKER, dict(name=folder.name, digest=scheduled.digest(folder),
                              completed=scheduled.now().isoformat()))
        scheduled.record(scheduled.history() / f"{n}.json", "success", folder)
        return folder

    def test_install_and_remove_independently(self):
        home, cron = self.root / "app", self.root / "cron"
        self.replace(drive, "HOME", home)
        self.replace(drive, "CRON", cron)
        with patch.object(drive.socket, "gethostname", return_value=stack.MINI), patch.object(stack, "run"), \
                patch.object(drive, "Remote"), patch.object(stack, "maintenance", side_effect=AssertionError):
            for _ in range(2):
                drive.install(False)
            self.assertEqual(cron.read_text().count("45 * * * * root"), 1)
            subprocess.run(["/usr/bin/python3", "-IB", home / "backup.pyz", "--help"], cwd="/",
                           env={"PATH": "/usr/bin:/bin"}, check=True)
            drive.install(True)
            drive.install(True)
        self.assertFalse(home.exists() or cron.exists())
        self.assertTrue(scheduled.history().exists())

    def test_reject_insecure_settings(self):
        config = self.root / "rclone.conf"
        config.touch(mode=0o644)
        config.chmod(0o644)
        with self.assertRaises(SystemExit):
            drive.Remote()
        config.chmod(0o600)
        settings = {"drive": dict(type="drive", token="example", scope="drive.file"),
                    "vault": dict(type="crypt", remote="drive:TimesheetBackups", password="p", password2="q")}
        for key, value in [("type", "alias"), ("remote", "drive:"), ("filename_encryption", "off"),
                           ("directory_name_encryption", "false"), ("no_data_encryption", "true")]:
            with patch.dict(settings["vault"], {key: value}), \
                    patch.object(drive.Remote, "call", return_value=json.dumps(settings)), self.assertRaises(SystemExit):
                drive.Remote()

    def test_stage_and_local_rotation(self):
        folder = self.bundle()
        with drive.staging() as parent:
            staged, info = drive.stage(folder, parent)
            self.assertEqual(info, drive.evidence(staged))
        (folder / scheduled.MARKER).unlink()
        with self.assertRaises(SystemExit):
            drive.stage(folder, self.root)
        linked = self.bundle(2)
        (linked / "database.dump").unlink()
        (linked / "database.dump").symlink_to(folder / "database.dump")
        with self.assertRaises(SystemExit):
            drive.stage(linked, self.root)
        rotating = self.bundle(3)
        with patch.object(drive, "evidence", side_effect=lambda p: shutil.rmtree(rotating)), self.assertRaises(SystemExit):
            drive.stage(rotating, self.root)

    def test_staging_leaves_unrelated_private_files_alone(self):
        other = self.root / "staging"
        other.mkdir(mode=0o700)
        sentinel = other / "manual"
        sentinel.write_text("original")
        with drive.staging() as scratch:
            self.assertNotEqual(other, scratch)
        self.assertEqual(sentinel.read_text(), "original")
        self.assertFalse(scratch.exists())

    def test_lost_source_and_unavailable_remote(self):
        folder = self.bundle()
        with patch.object(drive, "Remote", side_effect=OSError), self.assertRaises(OSError):
            drive.update("run", None)
        self.assertEqual(json.loads((self.root / "state.json").read_text())["outcome"], "failed")
        with patch.object(drive, "Remote"), patch.object(drive, "inventory", return_value={}):
            with patch.object(scheduled, "now", return_value=scheduled.now() + timedelta(hours=3)), self.assertRaises(SystemExit):
                drive.update("status", None)
            shutil.rmtree(folder)
            with self.assertRaises(SystemExit):
                drive.update("run", None)
            with self.assertRaises(SystemExit):
                drive.update("status", None)
            drive.update("acknowledge", folder.name)
            drive.update("status", None)

    def test_retention_preview_and_guards(self):
        copies = {str(i): (f"remote/{i}", dict(name=str(i), completed=f"{i:02d}")) for i in range(15)}
        remote = Mock()
        with patch.object(drive, "inventory", return_value=copies) as inventory, \
                patch.object(drive, "download") as verify, contextlib.redirect_stdout(io.StringIO()) as log:
            drive.prune(remote, None)
            token = log.getvalue().split()[-1]
            with self.assertRaises(SystemExit):
                drive.prune(remote, "old-preview")
            verify.side_effect = ValueError
            with self.assertRaises(ValueError):
                drive.prune(remote, token)
            verify.side_effect = None
            inventory.side_effect = [copies, {}]
            with self.assertRaises(SystemExit):
                drive.prune(remote, token)
            remote.call.assert_not_called()
            inventory.side_effect = None
            drive.prune(remote, token)
            self.assertEqual(len(remote.call.call_args_list), 8)
            self.assertTrue(all(call.args[1].startswith("remote/0/") for call in remote.call.call_args_list))

    @unittest.skipUnless(shutil.which("rclone"), "install rclone for crypt rehearsal")
    def test_crypt_retry_recovery_and_damage(self):
        source = self.bundle()
        remote = LocalCrypt(self.root)
        with patch.object(drive, "Remote", return_value=remote), \
                patch.object(stack, "maintenance", side_effect=AssertionError):
            drive_fixture_call = remote.call
            with patch.object(remote, "call") as invoke:
                def interrupted(command, *args, **kwargs):
                    if command == "check":
                        raise OSError
                    return drive_fixture_call(command, *args, **kwargs)
                invoke.side_effect = interrupted
                with self.assertRaises(OSError):
                    drive.update("run", None)
            self.assertEqual({}, drive.inventory(remote))
            drive.update("run", None)
            first = drive.inventory(remote)
            (self.root / "state.json").unlink()
            drive.enable(False)
            drive.update("run", None)
            self.assertEqual(drive.inventory(remote), first)
            drive.update("status", None)
            shutil.rmtree(source)
            self.assertEqual(drive.inventory(remote), first)
            item = first[source.name]
            path = item[0] + "/data/backend.tar"
            remote.call("rcat", path, data=b"broken")
            with drive.staging() as parent, self.assertRaises(SystemExit):
                drive.download(remote, item, parent)

    @unittest.skipUnless(shutil.which("rclone"), "install rclone for crypt rehearsal")
    def test_damaged_old_copy_does_not_block_new_copy(self):
        old = self.bundle()
        remote = LocalCrypt(self.root)
        with patch.object(drive, "Remote", return_value=remote):
            drive.update("run", None)
            path, _ = drive.inventory(remote)[old.name]
            remote.call("deletefile", path + "/data/database.dump")
            current = self.bundle(2)
            drive.update("run", None)
            self.assertEqual(set(drive.inventory(remote, listing=True)), {current.name})
            item = drive.inventory(remote, current.name)[current.name]
            with drive.staging() as parent:
                self.assertEqual(drive.evidence(drive.download(remote, item, parent)), item[1])
            with self.assertRaises(SystemExit):
                drive.update("status", None)
            with self.assertRaises(SystemExit):
                drive.prune(remote, None)
