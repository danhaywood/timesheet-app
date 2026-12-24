"""First installation only. Keep the previous service intact until the database is ready."""
import argparse
import os
import secrets
import shutil
import re
import socket
import subprocess
from pathlib import Path

from release import HERE, image_id, output, run, verify_image
import stack

H2 = Path("/var/lib/timesheet/bookings.mv.db")
UNIT = Path("/etc/systemd/system/timesheet.service")
OWNER = Path("/etc/timesheet/owner-password")


def check_h2(origin):
    stack.require(socket.gethostname() == stack.MINI and H2.is_file() and H2.stat().st_size and
                  H2.resolve() == H2 and UNIT.is_file() and UNIT.resolve() == UNIT and
                  OWNER.resolve() == OWNER and OWNER.is_file() and OWNER.stat().st_size,
                  "Expected the mini's native H2 installation.")
    env = output("systemctl", "show", UNIT.name, "-p", "Environment", "--value")
    stack.require("TIMESHEET_DATABASE=/var/lib/timesheet/bookings" in env.split() and
                  not output("systemctl", "show", UNIT.name, "-p", "DropInPaths", "--value") and
                  "TIMESHEET_SERVE_ORIGIN=" + origin in OWNER.with_name("access.env").read_text().splitlines(),
                  "Unexpected database, systemd override or Serve origin.")


def retire_h2(data):
    check_h2(data["ORIGIN"])
    phrase = f"DISCARD {stack.MINI} {H2}"
    print("Permanently discard all H2 rehearsal data without backup or conversion.")
    stack.require(os.isatty(0) and input(f"Type {phrase} to continue: ") == phrase, "Cancelled.")
    run("systemctl", "stop", UNIT.name)
    check_h2(data["ORIGIN"])
    stack.require(output("systemctl", "show", UNIT.name, "-p", "ActiveState", "--value") == "inactive" and
                  subprocess.run(["fuser", "-s", H2]).returncode == 1, "H2 is still in use.")
    stack.check_database(data, empty=True)
    run("systemctl", "disable", UNIT.name)
    H2.unlink()


def provision(rev, origin, replace):
    root = stack.ROOT
    app = "timesheet-backend:" + rev
    image = image_id(app)
    verify_image(image, rev)
    if root.exists():
        data = stack.settings(root)
        stack.require(data["APP_ID"] == image and data["ORIGIN"] == origin and
                      data["REPLACE_H2"] == replace and not (root / "installed").exists(),
                      "Inspect existing installation. Use upgrade.sh for an installed release.")
        return data
    stack.require(stack.VOLUME not in output("docker", "volume", "ls", "-q").splitlines(),
                  "Existing PostgreSQL volume. Inspect before installation.")
    stack.require(not output("ss", "-H", "-ltn", "sport = :5432"), "Port 5432 is already occupied.")
    run("docker", "pull", "postgres:16")
    pg = output("docker", "image", "inspect", "-f", "{{index .RepoDigests 0}}", "postgres:16")
    identity = secrets.token_hex(16)
    data = dict(APP_IMAGE=app, APP_ID=image, REVISION=rev, PG_IMAGE=pg, PG_ID=image_id(pg),
                ORIGIN=origin, IDENTITY=identity, DATABASE="timesheet", VOLUME=stack.VOLUME, REPLACE_H2=replace)
    root.mkdir(mode=0o700)
    (root / "secrets").mkdir(mode=0o700)
    for name in ("owner", "database", "admin"):
        dest = root / "secrets" / name
        dest.write_bytes(OWNER.read_bytes() if replace and name == "owner" else secrets.token_hex(24).encode())
        # File-backed secrets retain host mode. Both parent directories are root-only.
        dest.chmod(0o444)
    for filename in ("compose.yaml", "bootstrap.sh"):
        shutil.copyfile(HERE / filename, root / filename)
    (root / "bootstrap.sh").chmod(0o755)
    stack.write_settings(data)
    run("docker", "volume", "create", "--label", "timesheet.identity=" + identity, stack.VOLUME)
    return data


def check_resume(data):
    stack.require(not H2.exists() and not H2.is_symlink() and
                  not output("ss", "-H", "-ltn", "sport = :8080"),
                  "Inspect H2 and the backend port before resuming.")
    if data["REPLACE_H2"]:
        stack.require(socket.gethostname() == stack.MINI and
                      output("systemctl", "show", UNIT.name, "-p", "ActiveState", "--value") == "inactive" and
                      output("systemctl", "show", UNIT.name, "-p", "UnitFileState", "--value") == "disabled",
                      "The native service must remain inactive and disabled.")
    else:
        stack.require(not UNIT.exists(), "Unexpected native service.")
    stack.check_storage(data)
    empty = stack.sql("SELECT to_regclass('public.flyway_schema_history') IS NULL", data["DATABASE"]) == "t"
    stack.check_database(data, empty=empty)


def start_backend(data):
    try:
        stack.activate(data)
    except BaseException:
        if data["REPLACE_H2"]:
            print("H2 was discarded. Leave the native service disabled and inspect the Compose logs.")
        raise
    (stack.ROOT / "installed").touch()


def install(replace, resume):
    stack.require(int(output("docker", "version", "-f", "{{.Server.Version}}").split(".")[0]) >= 28,
                  "Install Docker Engine 28 or newer.")
    version = output("docker", "compose", "version", "--short")
    match = re.match(r"v?(\d+)[.](\d+)", version)
    stack.require(match and tuple(map(int, match.groups())) >= (2, 20), "Install Compose 2.20 or newer.")
    origin = output(HERE / "tailscale-origin.sh")
    print("Private origin", origin)
    if resume:
        stack.require((stack.ROOT / "activation-pending").is_file() and not (stack.ROOT / "installed").exists(),
                      "Only a failed first activation can be resumed.")
        replace = stack.settings(stack.ROOT)["REPLACE_H2"]
    elif replace:
        check_h2(origin)
    else:
        stack.require(not UNIT.exists() and not H2.exists() and not OWNER.exists(),
                      "Inspect the native installation before using --replace-h2.")
        stack.require(not output("ss", "-H", "-ltn", "sport = :8080"), "Port 8080 is already occupied.")
    data = provision(stack.checkout(), origin, replace)
    for folder in (stack.ROOT, stack.ROOT / "secrets"):
        stack.require(folder.resolve() == folder and folder.stat().st_uid == 0 and
                      folder.stat().st_mode & 0o777 == 0o700, "Expected private root-owned settings.")
    for name in ("owner", "database", "admin"):
        secret = stack.ROOT / "secrets" / name
        stack.require(secret.is_file() and not secret.is_symlink() and secret.stat().st_uid == 0 and
                      secret.stat().st_mode & 0o777 == 0o444 and secret.stat().st_size,
                      "Check the installed secret files and permissions.")
    if replace:
        stack.require((stack.ROOT / "secrets/owner").read_bytes() == OWNER.read_bytes(),
                      "Wicket password changed since staging.")
    stack.require(stack.inspect("volume", stack.VOLUME, 'index .Labels "timesheet.identity"') == data["IDENTITY"],
                  "Unexpected data volume.")
    if resume:
        check_resume(data)
    else:
        stack.compose("up", "-d", "--wait", "--wait-timeout", "120", "db")
        stack.check_database(data, empty=True)
        if replace:
            retire_h2(data)
        (stack.ROOT / "activation-pending").touch()
    start_backend(data)
    (stack.ROOT / "activation-pending").unlink()


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--resume", action="store_true")
    mode.add_argument("--replace-h2", action="store_true")
    args = parser.parse_args()
    with stack.maintenance():
        install(args.replace_h2, args.resume)
