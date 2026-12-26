from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch, Mock
import zipfile

import decommission
import install
import maintenance
import release
import stack


class Guards(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name).resolve()

    def test_release_label_and_assets(self):
        with patch.object(release, "inspect", return_value="wrong"):
            with self.assertRaisesRegex(ValueError, "revision"):
                release.verify_image("image", "expected")

        def no_assets(image, jar):
            with zipfile.ZipFile(jar, "w"):
                pass
        with patch.object(release, "inspect", return_value="expected"), patch.object(release, "extract", no_assets):
            with self.assertRaises(KeyError):
                release.verify_image("image", "expected")

    def test_maintenance_lock(self):
        with patch.object(stack, "LOCK", self.root / "lock"), patch("os.geteuid", return_value=0), \
                patch("os.umask"), stack.maintenance(), self.assertRaisesRegex(SystemExit, "maintenance"):
            with stack.maintenance():
                self.fail()

    def test_unexpected_volume_stops_before_bootstrap(self):
        with patch.object(stack, "container", return_value="db"), \
                patch.object(stack, "inspect", side_effect=['[]', '{"5432/tcp":[{"HostIp":"127.0.0.1","HostPort":"5432"}]}', "postgres", "healthy"]), \
                self.assertRaisesRegex(SystemExit, "volume"):
            stack.check_storage({"PG_ID": "postgres"})

    def test_backup_rejection_keeps_candidate_stopped(self):
        with patch.object(stack, "verify_live", return_value=dict(REVISION="old", APP_ID="id")), \
                patch.object(stack, "checkout", return_value="new"), patch.object(maintenance, "image_id", return_value="new"), \
                patch.object(maintenance, "verify_image"), patch.object(stack, "activate") as activate, \
                patch.object(maintenance, "snapshot", side_effect=SystemExit("backup failed")):
            with self.assertRaisesRegex(SystemExit, "backup failed"):
                maintenance.upgrade("new", "new", "old")
            activate.assert_not_called()

    def test_h2_refusal_preserves_file(self):
        db = self.root / "bookings.mv.db"
        db.write_text("disposable")
        with patch.object(install, "H2", db), patch.object(install, "check_h2"), patch("os.isatty", return_value=True), \
                patch.object(install, "run") as run, patch.object(install, "output", return_value="inactive"), \
                patch("subprocess.run", return_value=Mock(returncode=1)), \
                patch.object(stack, "check_database", side_effect=SystemExit("occupied")):
            with patch("builtins.input", return_value="no"), self.assertRaisesRegex(SystemExit, "Cancelled"):
                install.retire_h2({"ORIGIN": "private"})
            run.assert_not_called()
            with patch("builtins.input", return_value=f"DISCARD {stack.MINI} {db}"), \
                    self.assertRaisesRegex(SystemExit, "occupied"):
                install.retire_h2({"ORIGIN": "private"})
            run.assert_called_once_with("systemctl", "stop", "timesheet.service")
        self.assertEqual(db.read_text(), "disposable")

    def test_disposal_disables_native_unit_and_keeps_siblings(self):
        db = self.root / "bookings.mv.db"
        db.touch()
        password = self.root / "owner-password"
        password.write_text("keep")
        with patch.object(install, "H2", db), patch.object(install, "check_h2"), patch("os.isatty", return_value=True), \
                patch.object(install, "run") as run, patch.object(install, "output", return_value="inactive"), \
                patch("subprocess.run", return_value=Mock(returncode=1)), patch.object(stack, "check_database"), \
                patch("builtins.input", return_value=f"DISCARD {stack.MINI} {db}"):
            install.retire_h2({"ORIGIN": "private"})
            self.assertFalse(db.exists())
            self.assertEqual(password.read_text(), "keep")
            self.assertEqual([c.args for c in run.call_args_list], [
                ("systemctl", "stop", "timesheet.service"), ("systemctl", "disable", "timesheet.service")])

    def test_resume_after_disposal_requires_disabled_service_and_valid_database(self):
        data = dict(REPLACE_H2=True, DATABASE="timesheet")
        with patch.object(stack, "ROOT", self.root), patch.object(install, "H2", self.root / "gone"), \
                patch("socket.gethostname", return_value=stack.MINI), patch.object(stack, "check_storage"), \
                patch.object(stack, "sql", return_value="f"), patch.object(stack, "check_database") as check, \
                patch.object(stack, "activate", side_effect=[SystemExit("timeout"), None]) as activate:
            with self.assertRaisesRegex(SystemExit, "timeout"):
                install.start_backend(data)
            self.assertFalse((self.root / "installed").exists())
            with patch.object(install, "output", side_effect=["", "active"]), self.assertRaisesRegex(SystemExit, "disabled"):
                install.check_resume(data)
            check.assert_not_called()
            with patch.object(install, "output", side_effect=["", "inactive", "disabled"]):
                install.check_resume(data)
            check.assert_called_once_with(data, empty=False)
            install.start_backend(data)
            self.assertTrue((self.root / "installed").exists())
            self.assertEqual(activate.call_count, 2)

    def test_cleanup_preserves_secrets_links_backups_and_unknown_files(self):
        base = self.root / "opt/timesheet"
        config = self.root / "etc/timesheet"
        folder = base / "releases" / ("a" * 64)
        folder.mkdir(parents=True)
        config.mkdir(parents=True)
        secret = config / "owner-password"
        secret.write_text("keep")
        (base / "java").symlink_to(secret)
        (base / "current").symlink_to(folder)
        (config / "access.env").write_text("TIMESHEET_SERVE_ORIGIN=private\n")
        (folder / "unknown").touch()
        backup = self.root / "var/backups/timesheet"
        backup.mkdir(parents=True)
        (backup / "database.dump").touch()
        with zipfile.ZipFile(folder / "timesheet.jar", "w") as jar:
            jar.writestr("BOOT-INF/classes/com/danhaywood/timesheetapp/TimesheetApplication.class", b"x")

        def inventory():
            return decommission.inventory(self.root, "private", self.root / "sdk", set())[0]
        self.assertEqual(set(inventory()), {config / "access.env", base / "current", folder / "timesheet.jar"})
        for path in inventory():
            path.unlink()
        self.assertFalse(inventory())
        self.assertTrue((folder / "unknown").exists() and (backup / "database.dump").exists())
        self.assertTrue((base / "java").is_symlink())
        self.assertEqual(secret.read_text(), "keep")

    def test_active_service_prevents_cleanup(self):
        with patch("socket.gethostname", return_value=stack.MINI), patch.object(stack, "verify_live"), \
                patch.object(decommission, "output", return_value="active"), self.assertRaisesRegex(SystemExit, "inactive"):
            decommission.plan()

    def test_shared_account_is_kept(self):
        state = Path("/var/lib/timesheet")
        user = Mock(pw_dir=str(state), pw_shell="/usr/sbin/nologin", pw_uid=950, pw_gid=950)
        with patch("pwd.getpwnam", return_value=user), patch("grp.getgrnam", return_value=Mock(gr_gid=950, gr_mem=["dan"])):
            self.assertFalse(decommission.unused_account(state))

    def test_cleanup_requires_confirmation_and_checks_live_service(self):
        with patch.object(decommission, "plan", return_value=(([], [], []), False)), \
                patch("os.isatty", return_value=True), patch("builtins.input", return_value="no"), \
                patch.object(decommission, "run") as run:
            decommission.main(False)
            with self.assertRaisesRegex(SystemExit, "Cancelled"):
                decommission.main(True)
            run.assert_not_called()
        with patch("socket.gethostname", return_value=stack.MINI), \
                patch.object(stack, "verify_live", side_effect=SystemExit("unhealthy")), \
                self.assertRaisesRegex(SystemExit, "unhealthy"):
            decommission.main(True)

    def test_snapshot_resumes_on_partial_stop_failure(self):
        for name in maintenance.FILES[2:]:
            (self.root / name).touch()
        with patch.multiple(stack, ROOT=self.root, BACKUPS=self.root / "backups"), \
                patch.object(stack, "compose", side_effect=[RuntimeError("stop failed"), None]) as compose, \
                patch.object(maintenance, "verify_image"), patch.object(maintenance, "run"), \
                self.assertRaisesRegex(RuntimeError, "stop failed"):
            maintenance.snapshot({"APP_ID": "image", "REVISION": "rev"}, resume=True)
        compose.assert_called_with("start", "backend")
