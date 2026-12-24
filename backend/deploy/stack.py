"""Installed Compose project and its maintenance invariants."""
import contextlib
import fcntl
import json
import os
import re
import subprocess
import time
from pathlib import Path

from release import image_id, inspect, output, run

ROOT = Path("/etc/timesheet-compose")
BACKUPS = Path("/var/backups/timesheet")
LOCK = Path("/run/timesheet-maintenance.lock")
PROJECT = "timesheet"
VOLUME = "timesheet-postgres16"
MINI = "dans-mac-mini-ubuntu"


def require(condition, message):
    if not condition:
        raise SystemExit(message)


@contextlib.contextmanager
def maintenance():
    require(os.geteuid() == 0, "Use sudo for maintenance.")
    os.umask(0o077)
    with LOCK.open("a") as lock:
        try:
            fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
        except BlockingIOError:
            raise SystemExit("Another maintenance operation is running.")
        yield


def checkout():
    git = ["git"]
    if os.environ.get("SUDO_USER"):
        git = ["runuser", "-u", os.environ["SUDO_USER"], "--", "git"]
    require(not output(*git, "status", "--porcelain"), "Deployment checkout has changed.")
    rev = output(*git, "rev-parse", "HEAD")
    require(output(*git, "branch", "--show-current") == "main" and
            rev == output(*git, "rev-parse", "origin/main"), "Expected main at origin/main.")
    return rev


def settings(folder):
    data = json.loads((folder / "release.json").read_text())
    require(re.fullmatch(r"timesheet(_[a-z0-9]+)*", data["DATABASE"]) and
            re.fullmatch(r"[a-f0-9]{40}([a-f0-9]{24})?", data["REVISION"]) and
            data["VOLUME"] == VOLUME, "Unexpected deployment settings.")
    return data


def write_settings(data):
    temp = ROOT / "release.tmp"
    temp.write_text(json.dumps(data, indent=2) + "\n")
    temp.replace(ROOT / "release.json")


def compose(*args):
    data = settings(ROOT)
    env = {k: data[k] for k in ("PG_IMAGE", "APP_IMAGE", "DATABASE", "VOLUME", "ORIGIN")}
    return output("env", *[f"{key}={value}" for key, value in env.items()],
                  "docker", "compose", "--env-file", "/dev/null", "-p", PROJECT,
                  "-f", ROOT / "compose.yaml", *args)


def container(service):
    ref = compose("ps", "-q", service)
    require(ref and "\n" not in ref, f"Expected one running {service} container.")
    return ref


def db_command(*args):
    return ["docker", "exec", "-i", "-u", "postgres", container("db"), *args]


def sql(statement, database="postgres"):
    return output(*db_command("psql", "-XAtqw", "-v", "ON_ERROR_STOP=1", "-d", database, "-c", statement))


def check_storage(data):
    ref = container("db")
    mounts = json.loads(inspect("container", ref, "json .Mounts"))
    ports = json.loads(inspect("container", ref, "json .HostConfig.PortBindings"))
    require(ports == {"5432/tcp": [{"HostIp": "127.0.0.1", "HostPort": "5432"}]},
            "PostgreSQL must publish only IPv4 loopback port 5432.")
    require(inspect("container", ref, ".Image") == data["PG_ID"] and
            inspect("container", ref, ".State.Health.Status") == "healthy" and
            any(m.get("Name") == VOLUME and m["Destination"] == "/var/lib/postgresql/data" for m in mounts) and
            inspect("volume", VOLUME, 'index .Labels "timesheet.identity"') == data["IDENTITY"],
            "Unexpected PostgreSQL image, health or volume.")
    return ref


def check_database(data, empty=False):
    ref = check_storage(data)
    name = data["DATABASE"]
    query = """SELECT current_database() FROM pg_roles WHERE rolname = current_user
        AND current_schema()='public' AND NOT rolsuper AND NOT rolcreatedb AND NOT rolcreaterole
        AND has_schema_privilege('public','CREATE')"""
    if empty:
        query += """ AND NOT EXISTS (SELECT FROM pg_class WHERE relnamespace='public'::regnamespace)
            AND NOT EXISTS (SELECT FROM pg_proc WHERE pronamespace='public'::regnamespace)
            AND NOT EXISTS (SELECT FROM pg_type WHERE typnamespace='public'::regnamespace)"""
    else:
        query += """ AND EXISTS (SELECT FROM public.startup_fixture WHERE name='reference-v1')
            AND EXISTS (SELECT FROM public.flyway_schema_history WHERE success AND version IS NOT NULL)
            AND NOT EXISTS (SELECT FROM public.flyway_schema_history WHERE NOT success)
            AND NOT EXISTS (SELECT FROM pg_tables WHERE schemaname='public' AND tableowner <> 'timesheet')"""
    result = output("docker", "exec", "-u", "postgres", ref, "sh", "-ec",
                    'export PGPASSWORD="$(cat /run/secrets/database)"; exec psql -XAtqw -v ON_ERROR_STOP=1 '
                    '-h 127.0.0.1 -U timesheet -d "$1" -c "$2"', "probe", name, query)
    require(result == name, "Check database privileges, contents, history and fixture.")


def ready():
    curl = ["docker", "exec", container("backend"), "curl", "--noproxy", "*", "-s", "--max-time", "3"]
    url = "http://127.0.0.1:8080/"
    try:
        return ('href="/timesheet/index.html"' in output(*curl, "-f", url) and
                output(*curl, "-o", "/dev/null", "-w", "%{http_code}", "-H", "Content-Type: application/json",
                       "--data", "{}", url + "graphql") == "401")
    except subprocess.CalledProcessError:
        return False


def verify_live():
    data = settings(ROOT)
    check_database(data)
    ref = container("backend")
    env = json.loads(inspect("container", ref, "json .Config.Env"))
    require(inspect("container", ref, ".HostConfig.NetworkMode") == "host" and
            "SERVER_ADDRESS=127.0.0.1" in env and "SERVER_PORT=8080" in env and
            inspect("container", ref, ".Image") == data["APP_ID"] and
            "TIMESHEET_PG_DATABASE=" + data["DATABASE"] in env and
            "TIMESHEET_SERVE_ORIGIN=" + data["ORIGIN"] in env and ready(),
            "Running backend does not match the recorded release or is unhealthy.")
    return data


def activate(data):
    require(image_id(data["APP_IMAGE"]) == data["APP_ID"], "Image tag changed.")
    write_settings(data)
    try:
        compose("up", "-d", "--no-deps", "--force-recreate", "backend")
        ref = container("backend")
        for _ in range(60):
            if inspect("container", ref, ".State.Running") != "true":
                break
            if ready():
                verify_live()
                run("docker", "update", "--restart=unless-stopped", ref)
                print("Running", data["REVISION"], "on", data["DATABASE"])
                return
            time.sleep(2)
        raise SystemExit("Backend startup checks failed.")
    except BaseException:
        compose("stop", "backend")
        raise
