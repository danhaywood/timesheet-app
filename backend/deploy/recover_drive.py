"""Cold replacement on an empty, isolated host only. Never overwrite a deployment."""
import argparse
import os
from pathlib import Path
import secrets
import shutil
import stat

import drive
import maintenance
import stack
from release import HERE, image_id, output, run, verify_image
from stack import require


def fresh_host():
    require(not os.path.lexists(stack.ROOT), "Existing deployment directory.")
    require(stack.VOLUME not in output("docker", "volume", "ls", "-q").splitlines(),
            "Existing PostgreSQL volume.")
    require(not output("docker", "ps", "-aq", "--filter", "label=com.docker.compose.project=" + stack.PROJECT)
            and not output("ss", "-Hltn", "( sport = :5432 or sport = :8080 )"),
            "Existing Compose installation or occupied ports.")


def prepare(folder, info, origin, clone):
    require(drive.evidence(folder) == info, "Changed download.")
    saved = stack.settings(folder)
    for name in ("compose.yaml", "bootstrap.sh"):
        require((folder / name).read_bytes() == (HERE / name).read_bytes(),
                "Use the reviewed deployment scripts matching this bundle.")
    run("docker", "pull", saved["PG_IMAGE"])
    require(image_id(saved["PG_IMAGE"]) == saved["PG_ID"], "PostgreSQL image mismatch.")
    data = dict(saved, IDENTITY=secrets.token_hex(16), DATABASE="timesheet", ORIGIN=origin,
                APP_IMAGE="timesheet-recovered:" + saved["APP_ID"].split(":")[1], REPLACE_H2=False)
    data.pop("CATALOGUE")
    stack.ROOT.mkdir(mode=0o700)
    credentials = stack.ROOT / "secrets"
    credentials.mkdir(mode=0o700)
    for key in ("owner", "admin", "database"):
        dest = credentials / key
        dest.write_text(secrets.token_hex(24))
        dest.chmod(0o444)
    for name in ("compose.yaml", "bootstrap.sh"):
        shutil.copyfile(folder / name, stack.ROOT / name)
    (stack.ROOT / "bootstrap.sh").chmod(0o755)
    stack.write_settings(data)
    run("docker", "volume", "create", "--label", "timesheet.identity=" + data["IDENTITY"], stack.VOLUME)
    stack.compose("up", "-d", "--wait", "--wait-timeout", "120", "db")
    stack.check_database(data, empty=True)
    require(maintenance.verify_bundle(folder) == saved, "Bundle changed.")
    run("docker", "image", "load", "-i", folder / "backend.tar")
    verify_image(saved["APP_ID"], saved["REVISION"])
    run("docker", "tag", saved["APP_ID"], data["APP_IMAGE"])
    with (folder / "database.dump").open("rb") as dump:
        run(*stack.db_command("pg_restore", "-e", "-1", "-d", data["DATABASE"]), stdin=dump)
    stack.check_database(data)
    maintenance.rotate_restored_identity(saved, data["DATABASE"])
    stack.sql("UPDATE timesheetowner SET activity_writes=false, catalogue_writes=false", data["DATABASE"])
    if clone:
        stack.sql("UPDATE catalogue_identity SET dataset_id=gen_random_uuid()::text", data["DATABASE"])
    return data


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("folder", type=Path)
    parser.add_argument("--clone", action="store_true")
    args = parser.parse_args()
    with stack.maintenance(), drive.locked():
        fresh_host()
        drive.private(args.folder.parent, stat.S_ISDIR)
        _, info = drive.inventory(drive.Remote(), args.folder.name)[args.folder.name]
        data = prepare(args.folder, info, output(HERE / "tailscale-origin.sh"), args.clone)
        print("Check the database in another terminal before activation. Keep Serve off.")
        require(input("Type START to activate the recovered image: ") == "START", "Left backend offline.")
        stack.activate(data)
        (stack.ROOT / "installed").touch()


if __name__ == "__main__":
    main()
