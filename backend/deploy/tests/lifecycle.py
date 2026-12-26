"""Real Compose lifecycle on isolated storage. Requires idle ports 5432 and 8080."""
import contextlib
import json
import os
from pathlib import Path
import secrets
import shutil
import subprocess
import sys
import tempfile
import time
from unittest.mock import patch

import maintenance
import scheduled
import stack
from release import HERE, image_id, output, run, verify_image


def mobile(user, expected, command=None):
    response = subprocess.check_output([
        "docker", "exec", "-i", stack.container("backend"), "curl", "-sS",
        "-H", "X-Timesheet-Mobile: 1", "-H", "Tailscale-User-Login: " + user,
        "-H", "Content-Type: application/json", "--data-binary", "@-",
        "-w", "\n%{http_code}", "http://127.0.0.1:8080/graphql"],
        input=command or Path("contract/graphql/samples/mobile.apollo.json").read_bytes())
    body, code = response.rsplit(b"\n", 1)
    assert int(code) == expected, code
    if command and expected == 200:
        return json.loads(body)
    if expected == 200:
        return json.loads(body)["data"]["simple"]["timesheet_WeeklyEditor"]["typedWeek"]["owner"]["id"]


def scheduled_recovery():
    """Check a scheduled dump on separate storage without activating the copy."""
    live = stack.verify_live()
    backend = stack.container("backend")
    scheduled.history().mkdir()
    (scheduled.history() / "enabled").write_text(scheduled.now().isoformat())
    with patch.object(stack, "maintenance", contextlib.nullcontext):
        assert scheduled.run() == 0
    assert scheduled.status() == 0
    folder, = [p for p in stack.BACKUPS.iterdir() if (p / scheduled.MARKER).exists()]
    assert maintenance.verify_bundle(folder)["DATABASE"] == live["DATABASE"]
    if os.environ.get("TEST_DRIVE") == "1":
        from drive_fixture import roundtrip
        folder = roundtrip(stack.ROOT, folder)
        recovered = maintenance.verify_bundle(folder)
        assert recovered["APP_ID"] == live["APP_ID"] and recovered["PG_ID"] == live["PG_ID"]
        run("docker", "image", "load", "-i", folder / "backend.tar")
        verify_image(recovered["APP_ID"], recovered["REVISION"])
    ref = output("docker", "run", "-d", "--rm", "--network", "none",
                 "-e", "POSTGRES_PASSWORD=" + secrets.token_hex(24), live["PG_ID"])
    try:
        pg = ["docker", "exec", "-i", "-u", "postgres", ref]
        for _ in range(60):
            if subprocess.call([*pg, "pg_isready", "-h", "127.0.0.1"]) == 0:
                break
            time.sleep(1)
        with (folder / "database.dump").open("rb") as dump:
            run(*pg, "pg_restore", "-1", "--no-owner", "--no-privileges", "-d", "postgres", stdin=dump)
        for table in ("catalogue_identity", "flyway_schema_history", "activity", "editorreceipt",
                      "activity_receipt", "catalogue_receipt"):
            query = f"SELECT row_to_json(t)::text FROM {table} t ORDER BY 1"
            expected = stack.sql(query, live["DATABASE"])
            assert expected and output(*pg, "psql", "-XAtqw", "-c", query) == expected, table
        assert stack.verify_live() == live and stack.container("backend") == backend
        print("Verified scheduled restore in isolated PostgreSQL 16 and unchanged source.")
    finally:
        run("docker", "rm", "-f", ref)


def exercise(data):
    stack.compose("up", "-d", "--wait", "--wait-timeout", "120", "db")
    stack.check_database(data, empty=True)
    stack.activate(data)
    owner = mobile("dan@haywood-associates.co.uk", 200)
    mobile("unbound@example.org", 403)
    assert stack.sql("SELECT count(*) FROM invoicingperiod", "timesheet") == "14"
    assert stack.inspect("container", stack.container("backend"), ".HostConfig.RestartPolicy.Name") == "unless-stopped"
    stack.sql("INSERT INTO editorreceipt VALUES ('test','request','original')", "timesheet")
    assert stack.inspect("container", stack.container("db"), ".HostConfig.RestartPolicy.Name") == "unless-stopped"
    original = maintenance.catalogue_identity("timesheet")
    assert original
    user = "dan@haywood-associates.co.uk"
    envelope = json.loads(Path("contract/graphql/samples/catalogue-write.request.json").read_text())
    command = json.loads(envelope["variables"]["input"])
    parent, version = stack.sql("SELECT uuid,version FROM client WHERE code='DSP'", "timesheet").split("|")
    command.update(datasetId=original[0], restoreId=original[1], ownerId=owner)
    command["parent"].update(generation=parent, revision=int(version))
    envelope["variables"]["input"] = json.dumps(command)
    payload = json.dumps(envelope).encode()
    stack.sql("UPDATE timesheetowner SET catalogue_writes=true WHERE name='Dan'", "timesheet")
    receipt = mobile(user, 200, payload)
    assert "ACCEPTED" in receipt["data"]["timesheet_WeeklyEditor__applyCatalogueChange"]
    stack.sql("UPDATE timesheetowner SET catalogue_writes=false WHERE name='Dan'", "timesheet")
    mobile(user, 403, payload)
    mobile(user, 200)
    stack.sql("UPDATE timesheetowner SET catalogue_writes=true WHERE name='Dan'", "timesheet")
    assert mobile(user, 200, payload) == receipt
    # Exercise a real activity receipt on the isolated database only.
    booking = json.loads(Path("contract/graphql/samples/activity-write.request.json").read_text())
    edit = json.loads(booking["variables"]["input"])
    edit.update(datasetId=original[0], restoreId=original[1], ownerId=owner)
    edit["edit"]["owner"] = owner
    edit["generations"]["P/TDA1"] = stack.sql("SELECT uuid FROM project WHERE code='TDA1'", "timesheet")
    booking["variables"]["input"] = json.dumps(edit)
    booking_payload = json.dumps(booking).encode()
    mobile(user, 403, booking_payload)
    stack.sql("UPDATE timesheetowner SET activity_writes=true WHERE name='Dan'", "timesheet")
    booking_receipt = mobile(user, 200, booking_payload)
    assert "accepted" in booking_receipt["data"]["timesheet_WeeklyEditor__applyActivityChange"]
    snapshot = Path("contract/graphql/samples/activity-snapshot.request.json").read_bytes()
    state = mobile(user, 200, snapshot)["data"]["simple"]["timesheet_WeeklyEditor"]
    changes = json.loads(Path("contract/graphql/samples/activity-changes.request.json").read_text())
    changes["variables"]["cursor"] = json.loads(state["myActivitySnapshot"])["cursor"]
    stack.compose("restart", "db", "backend")
    for _ in range(60):
        if stack.ready():
            break
        time.sleep(2)
    assert mobile("dan@haywood-associates.co.uk", 200) == owner
    assert mobile(user, 200, payload) == receipt
    assert mobile(user, 200, booking_payload) == booking_receipt
    assert stack.sql("SELECT count(*) FROM catalogue_receipt", "timesheet") == "1"
    # Give the same executable a unique test release identity without touching any deployment tag.
    db = stack.container("db")
    candidate = secrets.token_hex(32)
    tag = "timesheet-backend:" + candidate
    ref = output("docker", "create", data["APP_IMAGE"])
    try:
        run("docker", "commit", "--change", "LABEL org.opencontainers.image.revision=" + candidate, ref, tag)
    finally:
        run("docker", "rm", ref)
    with patch.object(stack, "checkout", return_value=candidate):
        maintenance.upgrade(candidate, image_id(tag), data["REVISION"])
    assert stack.container("db") == db
    assert stack.verify_live()["REVISION"] == candidate
    folder = maintenance.snapshot(stack.verify_live(), resume=False)
    stack.sql("UPDATE editorreceipt SET responsebody='failed'", "timesheet")
    # Exercise the post-switch failure path without waiting for a real migration error.
    with patch.object(stack, "ready", side_effect=SystemExit("forced readiness failure")):
        try:
            stack.activate(data)
        except SystemExit as exc:
            assert str(exc) == "forced readiness failure"
        else:
            raise AssertionError("Unsafe activation")
    assert not stack.compose("ps", "-q", "backend")
    # The stopped failed container uses the original test image, so the saved candidate can be pruned.
    run("docker", "image", "rm", tag)
    saved = (folder / "SHA256SUMS").read_text()
    (folder / "SHA256SUMS").write_text("damaged")
    try:
        maintenance.restore(folder, "timesheet_restore_invalid")
    except SystemExit as exc:
        assert "checksum" in str(exc)
    else:
        raise AssertionError("Corrupt bundle accepted")
    (folder / "SHA256SUMS").write_text(saved)
    target = "timesheet_restore_test"
    maintenance.restore(folder, target)
    assert stack.sql("SELECT responsebody FROM editorreceipt", target) == "original"
    assert stack.sql("SELECT responsebody FROM editorreceipt", "timesheet") == "failed"
    assert mobile("dan@haywood-associates.co.uk", 200) == owner
    assert maintenance.catalogue_identity("timesheet") == original
    rotated = maintenance.catalogue_identity(target)
    assert mobile(user, 200, payload).get("errors")
    assert mobile(user, 200, booking_payload).get("errors")
    assert mobile(user, 200, json.dumps(changes).encode()).get("errors")
    assert stack.sql("SELECT count(*) FROM activity_receipt", target) == "1"
    assert stack.sql("SELECT count(*) FROM activity", target) == "1"
    assert stack.sql("SELECT count(*) FROM catalogue_receipt", target) == "1"
    assert rotated[0] == original[0] and rotated[1] != original[1]
    try:
        maintenance.rotate_restored_identity({"CATALOGUE": original}, target)
    except SystemExit as exc:
        assert "identity mismatch" in str(exc)
    else:
        raise AssertionError("accepted incorrect metadata")
    scheduled_recovery()
    second = maintenance.snapshot(stack.verify_live(), resume=True)
    assert maintenance.verify_bundle(second)["CATALOGUE"] == rotated
    assert maintenance.verify_bundle(second)["DATABASE"] == target
    print("Verified bootstrap, private reads, failed activation, restore and subsequent backup.")


def main(tag, revision, root):
    stack.ROOT = root
    stack.PROJECT = stack.VOLUME = "timesheet-test-" + secrets.token_hex(6)
    stack.BACKUPS = root / "backups"
    verify_image(tag, revision)
    (root / "secrets").mkdir(mode=0o700)
    for name in ("owner", "admin", "database"):
        path = root / "secrets" / name
        path.write_text(secrets.token_hex(24))
        path.chmod(0o444)
    for name in ("compose.yaml", "bootstrap.sh"):
        shutil.copy(HERE / name, root)
    run("docker", "pull", "postgres:16")
    data = dict(PG_IMAGE="postgres:16", PG_ID=image_id("postgres:16"), APP_IMAGE=tag, APP_ID=image_id(tag),
                REVISION=revision, VOLUME=stack.VOLUME, IDENTITY=secrets.token_hex(16),
                ORIGIN="https://mini.example.ts.net", DATABASE="timesheet")
    stack.write_settings(data)
    run("docker", "volume", "create", "--label", "timesheet.identity=" + data["IDENTITY"], stack.VOLUME)
    try:
        exercise(data)
    finally:
        stack.compose("down")
        run("docker", "volume", "rm", stack.VOLUME)
    if os.environ.get("TEST_DRIVE") == "1":
        import drive
        import recover_drive
        folder, = (root / "replacement").glob("*Z-*")
        info = drive.evidence(folder)
        saved = stack.settings(folder)
        stack.ROOT = root / "fresh"
        try:
            restored = recover_drive.prepare(folder, info, data["ORIGIN"], clone=False)
            dataset, restore = maintenance.catalogue_identity("timesheet")
            assert dataset == saved["CATALOGUE"][0] and restore != saved["CATALOGUE"][1]
            assert restored["IDENTITY"] != saved["IDENTITY"]
            stack.activate(restored)
            assert stack.sql("SELECT count(*) FROM timesheetowner WHERE catalogue_writes OR activity_writes",
                             "timesheet") == "0"
            assert stack.sql("SELECT count(*) FROM activity_receipt", "timesheet") == "1"
            assert stack.sql("SELECT count(*) FROM activity", "timesheet") == "1"
            print("Verified fresh-volume activation with rotated restore ID and blocked mobile writes.")
        finally:
            if (stack.ROOT / "release.json").exists():
                stack.compose("down")
                run("docker", "volume", "rm", stack.VOLUME)


if __name__ == "__main__":
    if not __debug__:
        sys.exit("Enable Python assertions")
    with tempfile.TemporaryDirectory() as tmp:
        main(sys.argv[1], sys.argv[2], Path(tmp).resolve())
