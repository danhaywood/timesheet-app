"""Disposable crypt destination. Never read the operator's rclone config."""
import os
from pathlib import Path
import secrets
import shutil
import subprocess
from unittest.mock import patch

import drive


class LocalCrypt(drive.Remote):
    def __init__(self, parent, credentials=None):
        import time
        self.limit = time.monotonic() + 300
        self.config = parent / "local.conf"
        if credentials:
            shutil.copyfile(credentials, self.config)
        else:
            def password():
                return subprocess.check_output(
                    [drive.RCLONE, "--config", os.devnull, "obscure", "-"],
                    input=secrets.token_hex(32).encode()).decode().strip()
            self.config.write_text(f"[vault]\ntype = crypt\nremote = {parent}/ciphertext\n"
                                   f"password = {password()}\npassword2 = {password()}\n")
            self.call("rcat", drive.PREFIX + "/identity", "--immutable", data=b"timesheet-v1")


def roundtrip(parent, source):
    with patch.object(drive, "RCLONE", shutil.which("rclone")):
        remote = LocalCrypt(parent)
        info = drive.evidence(source)
        drive.publish(remote, source, info, None)
        replacement = parent / "replacement"
        replacement.mkdir(mode=0o700)
        other = LocalCrypt(replacement, remote.config)
        remote.config.unlink()
        folder = drive.download(other, drive.inventory(other)[source.name], replacement)
        print("Verified encrypted replacement-host download.")
        return folder
