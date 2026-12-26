"""Cold backups and backend-only release switches for the installed project."""
import argparse
import datetime
import os
from pathlib import Path
import re
import shutil
import sys
import subprocess
import tempfile
import json
import uuid

import stack
from release import HERE, image_id, output, run, verify_image
from stack import require

FILES = ("database.dump", "backend.tar", "release.json", "compose.yaml", "bootstrap.sh")


def checksums(folder):
    return output("sha256sum", *[folder / f for f in FILES]).replace(str(folder) + "/", "") + "\n"


def verify_bundle(folder):
    require((folder / "SHA256SUMS").read_text() == checksums(folder), "Backup checksum mismatch.")
    with (folder / "database.dump").open("rb") as dump:
        catalogue = subprocess.check_output(stack.db_command("pg_restore", "--list"), stdin=dump)
    for table in (b"startup_fixture", b"flyway_schema_history", b"editorreceipt"):
        require(b"TABLE DATA public " + table + b" " in catalogue, "Incomplete database catalogue.")
    return stack.settings(folder)


def catalogue_identity(database):
    # A release predating this migration still needs its normal pre-upgrade backup.
    if stack.sql("SELECT to_regclass('public.catalogue_identity') IS NULL", database) == "t":
        require(not stack.sql("SELECT 1 FROM flyway_schema_history WHERE script = "
                              "'V20261224_1401__catalogue_sync.sql'", database), "Missing catalogue identity.")
        return None
    pair = stack.sql("SELECT dataset_id, restore_id FROM catalogue_identity WHERE singleton=1", database)
    dataset, restore = pair.split("|")
    return [str(uuid.UUID(dataset)), str(uuid.UUID(restore))]


def rotate_restored_identity(saved, target):
    original = catalogue_identity(target)
    require(original == saved.get("CATALOGUE"), "Backup catalogue identity mismatch.")
    if original:
        rotated = str(uuid.uuid4())
        stack.sql(f"UPDATE catalogue_identity SET restore_id='{rotated}' WHERE singleton=1", target)
        require(catalogue_identity(target) == [original[0], rotated], "Restore identity rotation failed.")


def snapshot(data, resume):
    """Leave the backend stopped for activation. Only resume it on a pre-switch failure or standalone backup."""
    stack.BACKUPS.mkdir(mode=0o700, parents=True, exist_ok=True)
    stamp = datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%dT%H%M%SZ-")
    folder = Path(tempfile.mkdtemp(prefix=stamp, dir=stack.BACKUPS))
    for name in FILES[2:]:
        shutil.copyfile(stack.ROOT / name, folder / name)
    verify_image(data["APP_ID"], data["REVISION"])
    run("docker", "image", "save", "-o", folder / "backend.tar", data["APP_ID"])
    try:
        stack.compose("stop", "backend")
        manifest = dict(data, CATALOGUE=catalogue_identity(data["DATABASE"]))
        (folder / "release.json").write_text(json.dumps(manifest, indent=2) + "\n")
        with (folder / "database.dump").open("wb") as dump:
            run(*stack.db_command("pg_dump", "-Fc", data["DATABASE"]), stdout=dump)
        (folder / "SHA256SUMS").write_text(checksums(folder))
        require(verify_bundle(folder) == manifest, "Backup release changed.")
        print("Verified backup", folder, flush=True)
    except BaseException:
        stack.compose("start", "backend")
        raise
    if resume:
        stack.compose("start", "backend")
    return folder


def upgrade(rev, expected, previous):
    old = stack.verify_live()
    require(old["REVISION"] == previous, "Running release changed during build.")
    tag = "timesheet-backend:" + rev
    require(stack.checkout() == rev and image_id(tag) == expected, "Checkout or staged image changed.")
    if old["REVISION"] == rev:
        require(old["APP_ID"] == expected, "Already deployed revision has a different image.")
        print("Already deployed", rev)
        return
    verify_image(expected, rev, old["APP_ID"])
    new = dict(old, REVISION=rev, APP_IMAGE=tag, APP_ID=expected)
    folder = snapshot(old, resume=False)
    try:
        shutil.copyfile(HERE / "compose.yaml", stack.ROOT / "compose.yaml")
        stack.activate(new)
    except BaseException:
        print(f"Upgrade failed. Keep writes paused and restore {folder} using step 10.", file=sys.stderr)
        raise


def restore(folder, target):
    require(folder.resolve().parent == stack.BACKUPS and not folder.is_symlink() and
            folder.stat().st_uid == os.geteuid() and folder.stat().st_mode & 0o777 == 0o700,
            "Use a trusted root-owned private snapshot.")
    require(re.fullmatch("timesheet_restore_[a-z0-9]{1,40}", target), "Choose timesheet_restore_NAME.")
    saved = verify_bundle(folder)
    current = stack.settings(stack.ROOT)
    require(all(current[k] == saved[k] for k in ("PG_ID", "IDENTITY", "ORIGIN", "VOLUME")) and
            target not in (current["DATABASE"], saved["DATABASE"]), "Check the target, origin and database volume.")
    stack.check_storage(saved)
    require((stack.ROOT / "bootstrap.sh").read_bytes() == (folder / "bootstrap.sh").read_bytes(),
            "Review changed database bootstrap before restore.")
    require(not stack.sql(f"SELECT 1 FROM pg_database WHERE datname='{target}'"), "Target already exists.")
    run("docker", "image", "load", "-i", folder / "backend.tar")
    verify_image(saved["APP_ID"], saved["REVISION"])
    tag = "timesheet-recovered:" + saved["APP_ID"].split(":")[1]
    run("docker", "tag", saved["APP_ID"], tag)
    stack.compose("stop", "backend")
    run(*stack.db_command("createdb", "-T", "template0", target))
    stack.sql(f"REVOKE ALL ON DATABASE {target} FROM PUBLIC; GRANT CONNECT ON DATABASE {target} TO timesheet")
    with (folder / "database.dump").open("rb") as dump:
        run(*stack.db_command("pg_restore", "-e", "-1", "-d", target), stdin=dump)
    rotate_restored_identity(saved, target)
    saved.pop("CATALOGUE", None)
    recovered = dict(saved, APP_IMAGE=tag, DATABASE=target)
    stack.check_database(recovered)
    shutil.copyfile(folder / "compose.yaml", stack.ROOT / "compose.yaml")
    stack.activate(recovered)
    print("Keep access restricted until the restored week and receipt checks pass.")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    commands = parser.add_subparsers(dest="action", required=True)
    commands.add_parser("backup")
    commands.add_parser("status")
    switch = commands.add_parser("activate")
    switch.add_argument("revision")
    switch.add_argument("image")
    switch.add_argument("previous")
    recovery = commands.add_parser("restore")
    recovery.add_argument("folder", type=Path)
    recovery.add_argument("database")
    args = parser.parse_args()
    with stack.maintenance():
        if args.action == "backup":
            snapshot(stack.verify_live(), resume=True)
        elif args.action == "restore":
            restore(args.folder, args.database)
        elif args.action == "activate":
            upgrade(args.revision, args.image, args.previous)
        else:
            print(stack.verify_live()["REVISION"])
