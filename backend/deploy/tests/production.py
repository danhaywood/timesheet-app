"""Black-box checks for postgresql.sh, using only its disposable container."""
from concurrent.futures import ThreadPoolExecutor
import contextlib
import http.cookiejar
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid

container, jar, directory = sys.argv[1:]
work = Path(directory)
docker = ["docker", "exec", "-i", "-u", "postgres", container]
login = "dan@haywood-associates.co.uk"
origin = os.environ["TIMESHEET_SERVE_ORIGIN"]
if not __debug__:
    raise RuntimeError("Enable Python assertions")


def sql(statement, database="timesheet"):
    return subprocess.check_output(docker + ["psql", "-XAtq", "-v", "ON_ERROR_STOP=1", database],
                                   input=statement, text=True).strip()


@contextlib.contextmanager
def application(*args, database="timesheet", failure=None):
    log = work / str(uuid.uuid4())
    command = ["java", "-jar", jar, "--server.port=0", "--spring.profiles.active=" + ("prod" if failure else "production,demo"),
               # Only the test browser connects directly over HTTP.
               "--server.servlet.session.cookie.secure=false", *args]
    with log.open("w") as output:
        process = subprocess.Popen(command, env=dict(os.environ, TIMESHEET_PG_DATABASE=database),
                                   stdout=output, stderr=subprocess.STDOUT)
    try:
        for _ in range(300):
            if process.poll() is not None:
                assert failure and process.returncode and failure.lower() in log.read_text().lower(), log.read_text()[-4000:]
                print("Refused", failure, flush=True)
                yield None
                return
            match = re.search(r"Tomcat started on port (\d+)", log.read_text())
            if match:
                root = "http://127.0.0.1:" + match[1]
                try:
                    with urllib.request.urlopen(root, timeout=3) as page:
                        assert b'/timesheet/index.html' in page.read()
                except urllib.error.URLError:
                    pass
                else:
                    assert not failure, failure
                    yield root
                    return
            time.sleep(.2)
        raise TimeoutError(log.read_text()[-3000:])
    finally:
        if process.poll() is None:
            process.terminate()
            process.wait(timeout=30)


def mobile(root, user, status):
    request = urllib.request.Request(root + "/graphql", Path("contract/graphql/samples/mobile.apollo.json").read_bytes(),
                                     {"X-Timesheet-Mobile": "1", "Content-Type": "application/json",
                                      "Tailscale-User-Login": user})
    try:
        response = urllib.request.urlopen(request, timeout=10)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        assert response.code == status, response.code
        if status == 200:
            return json.load(response)["data"]["simple"]["timesheet_WeeklyEditor"]["typedWeek"]


def browser(root):
    session = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))
    with session.open(root + "/wicket/") as page:
        html = page.read().decode()
        url = urllib.parse.urljoin(page.url, re.search('<form[^>]+action="([^"]+)', html)[1])
        zone = re.search('value="([0-9]+)">Europe/London', html)[1]
    form = urllib.parse.urlencode(dict(username="owner", password=os.environ["TIMESHEET_PASSWORD"], timezone=zone))
    with session.open(urllib.request.Request(url, form.encode(), {"Referer": page.url})) as home:
        assert b"Open Day" in home.read()
    return session


def submit(session, root, command):
    body = dict(query="mutation Save($input:String!){timesheet_WeeklyEditor__submit(command:$input)}",
                variables=dict(input=json.dumps(command)))
    request = urllib.request.Request(root + "/graphql", json.dumps(body).encode(),
                                     {"Content-Type": "application/json", "X-Timesheet": "1", "Origin": origin})
    with session.open(request) as response:
        return json.load(response)["data"]["timesheet_WeeklyEditor__submit"]


def verify_seed():
    assert sql("SELECT name FROM startup_fixture") == "reference-v1"
    assert sql("""SELECT name, bookingincrement, records_times, login, tailscale_login
                  FROM timesheetowner WHERE active ORDER BY name""") == (
        "Andi||t||\nDan|0.25|t|owner|" + login + "\nSeb|0.50|f||")
    assert sql("SELECT code,name,included,ticketpolicy,ticket_prefix FROM client ORDER BY code") == (
        "DSP|DSP|t|ITEMISED|WI#\nECP|ECP|t|OPTIONAL|\nHAL|HAL|t|OPTIONAL|\nHOME|Home|f|OPTIONAL|")
    palette = ["#4772E8", "#009579", "#E18A19", "#9153D6", "#DA526C", "#64778C"]
    codes = ["TDA1", "TDA2", "BA-CM (MNT)", "BA_CM (ADM)", "BA-CP-EINVFR", "BA-CP-GRANIM",
             "BA-CS (INCIDENTS)", "BA-M-ESTUIX", "DP-CM-PFMAIN", "DP-CP-UPGDT", "HAL ADMIN", "CAUSEWAY", "DOMESTIC"]
    names = {"BA-CM (MNT)": "BA-CM (MAINT)", "BA_CM (ADM)": "BA-CM (ADMIN)"}
    clients = ["DSP"] * 2 + ["ECP"] * 8 + ["HAL"] * 2 + ["HOME"]
    actual = sql("""SELECT c.code,p.code,p.name,p.colour,p.paletteposition FROM project p JOIN client c ON c.id=p.client_id
                    WHERE active AND coalesce(aliases,'')='' AND coalesce(project_description,'')=''
                    ORDER BY paletteposition""")
    assert actual.splitlines() == [f"{clients[i]}|{code}|{names.get(code,code)}|{palette[i%6]}|{i}"
                                   for i, code in enumerate(codes)], actual
    assert sql("""SELECT count(*) FROM invoicingperiod p JOIN client c ON p.client_id=c.id
                  WHERE c.code IN ('DSP','ECP') AND period_start BETWEEN '2026-12-01' AND '2027-06-01'
                  AND extract(day from period_start)=1 AND enddate=period_start+interval '1 month - 1 day'
                  AND label=to_char(period_start,'FMMonth YYYY')""") == "14"
    assert sql("SELECT count(*) FROM invoicingperiod") == "14"
    for table in ["ticket", "activity", "workingday", "editorreceipt"]:
        assert sql("SELECT count(*) FROM " + table) == "0"


with application() as root:
    verify_seed()
    week = mobile(root, login, 200)
    assert week["owner"]["name"] == "Dan" and week["owner"]["recordsTimes"]
    mobile(root, "unknown@example.org", 403)
    command = dict(operation=str(uuid.uuid4()), owner=week["owner"]["id"], kind="create",
                   base=dict(date="2027-01-04", persisted=False, revision=0, entries=[]),
                   project=dict(id="TDA1", version=1, name="TDA1", client="DSP", clientName="DSP",
                                clientVersion=1, colour="#4772E8", active=True, ticketPrefix="WI#"),
                   patch=dict(start=36000, seconds=900, notes="x"*1800,
                              ticketNumbers=[f"WI#{100000+i}" for i in range(55)]))
    session = browser(root)
    receipt = submit(session, root, command)
    assert json.loads(receipt)["status"] == "accepted", receipt[:300]
    conflict = dict(command, operation=str(uuid.uuid4()))
    rejected = submit(session, root, conflict)
    assert json.loads(rejected)["status"] == "conflict" and len(rejected) > 2000
    print("Verified catalogue, mobile identity, Wicket and save", flush=True)

sql("""UPDATE invoicingperiod SET label='Edited' WHERE id=(SELECT min(id) FROM invoicingperiod);
       DELETE FROM invoicingperiod WHERE id=(SELECT max(id) FROM invoicingperiod);
       UPDATE project SET active=false WHERE code='DOMESTIC';""")
snapshot = """SELECT o.uuid,o.tailscale_login,w.version,a.id,a.version,a.starttime,a.durationseconds,
                     a.creation_origin,p.code,a.ticketnumbers
              FROM activity a JOIN workingday w ON w.id=a.day_id JOIN timesheetowner o ON o.id=w.owner_id
              JOIN project p ON p.id=a.project_id"""
before = sql(snapshot)
assert "|10:00:00|900|WEB|TDA1|" in before and before.endswith(",".join(command["patch"]["ticketNumbers"]))
dump = subprocess.check_output(docker + ["pg_dump", "-Fc", "timesheet"])
subprocess.run(docker + ["pg_restore", "--list"], input=dump, stdout=subprocess.DEVNULL, check=True)
sql("CREATE DATABASE timesheet_recovered", "postgres")
subprocess.run(docker + ["pg_restore", "-1", "-e", "-d", "timesheet_recovered"], input=dump, check=True)
# Rehearse a populated backup from the immediately preceding schema on the disposable copy.
identity = sql("SELECT dataset_id,restore_id FROM catalogue_identity")
sql("""DROP FUNCTION journal_booking(), journal_ticket() CASCADE;
       DROP VIEW activity_entry_source, activity_link_source;
       DROP TABLE activity_link, activity_entry, activity_day, activity_clock, activity_cursor, activity_receipt;
       ALTER TABLE timesheetowner DROP COLUMN activity_writes;
       DELETE FROM flyway_schema_history WHERE script='V20261224_1730__activity_sync.sql';
       DROP TABLE catalogue_identity, catalogue_receipt, catalogue_deletion;
       ALTER TABLE timesheetowner DROP COLUMN catalogue_writes;
       DELETE FROM flyway_schema_history WHERE script='V20261224_1401__catalogue_sync.sql'""", "timesheet_recovered")
extra = work / "extra"
extra.mkdir()
later = extra / "V20990101_0000__index.sql"
later.write_text("CREATE INDEX activity_start ON activity(starttime);")
locations = "--spring.flyway.locations=classpath:db/migration/postgresql,filesystem:" + str(extra)
for database, options in [("timesheet", [locations]), ("timesheet_recovered", [])]:
    with application(*options, database=database) as root:
        assert sql(snapshot, database) == before
        assert sql("SELECT count(*) FROM timesheetowner WHERE catalogue_writes", database) == "0"
        assert sql("SELECT count(*) FROM timesheetowner WHERE activity_writes", database) == "0"
        assert sql("SELECT count(*) FROM activity_entry WHERE entry_uuid IN (SELECT uuid FROM activity)", database) != "0"
        current = sql("SELECT dataset_id,restore_id FROM catalogue_identity", database)
        assert len(current) == 73 and (current == identity) == (database == "timesheet")
        assert sql("SELECT count(*),count(*) FILTER (WHERE label='Edited') FROM invoicingperiod", database) == "13|1"
        assert sql("SELECT active FROM project WHERE code='DOMESTIC'", database) == "f"
        assert sql("SELECT count(*) FROM flyway_schema_history WHERE version LIKE '2099%'", database) == str(len(options))
        session = browser(root)
        assert submit(session, root, command) == receipt
        assert submit(session, root, conflict) == rejected
        assert sql("SELECT count(*) FROM activity", database) == "1"
        new = dict(command, operation=str(uuid.uuid4()), base=dict(command["base"], date="2027-01-05"))
        assert json.loads(submit(session, root, new))["status"] == "accepted"
        assert sql("SELECT count(DISTINCT id) FROM activity", database) == "2"
        print("Verified restart and replay on", database, flush=True)

with application(locations) as root:
    assert sql("SELECT count(*) FROM flyway_schema_history WHERE version LIKE '2099%'") == "1"
    assert submit(browser(root), root, command) == receipt
    assert sql("SELECT count(*) FROM activity") == "2"
sql("UPDATE timesheetowner SET tailscale_login=NULL", "timesheet_recovered")
with application(database="timesheet_recovered") as root:
    mobile(root, login, 403)
with application(failure="not resolved locally"):
    pass
later.write_text("SELECT 1;")
with application(locations, failure="checksum mismatch"):
    pass
later.write_text("INSERT INTO missing_table VALUES (1);")
with application(locations, database="timesheet_recovered", failure="missing_table"):
    pass
for option, failure in [("--spring.datasource.password=", "Missing PostgreSQL password"),
                        ("--spring.datasource.url=jdbc:h2:mem:wrong", "Expected the local"),
                        ("--TIMESHEET_PG_PORT=1", "refused")]:
    with application(option, failure=failure):
        pass

# Simulate a crash between migration and initialization, then interrupt the last stage of seeding.
fresh = "timesheet_retry"
sql("CREATE DATABASE timesheet_retry", "postgres")
sql("GRANT CREATE ON SCHEMA public TO timesheet; CREATE TABLE unmanaged(id int)", fresh)
with application(database=fresh, failure="non-empty schema"):
    pass
sql("DROP TABLE unmanaged", fresh)
schema_dump = subprocess.check_output(docker + ["pg_dump", "-Fc", "--schema-only", "timesheet_recovered"])
subprocess.run(docker + ["pg_restore", "-1", "-e", "-d", fresh], input=schema_dump, check=True)
sql("INSERT INTO sequence VALUES ('SEQ_GEN',0)", fresh)
history = subprocess.check_output(docker + ["pg_dump", "-a", "-t", "flyway_schema_history", "timesheet_recovered"])
sql(history.decode(), fresh)
sql("INSERT INTO catalogue_identity VALUES (1,gen_random_uuid(),gen_random_uuid())", fresh)
sql("INSERT INTO editorreceipt VALUES ('x','a','b')", fresh)
with application(database=fresh, failure="Unmarked business data"):
    pass
sql("DELETE FROM editorreceipt; ALTER TABLE invoicingperiod ADD CONSTRAINT reject_may CHECK(label <> 'May 2027')", fresh)
with application(database=fresh, failure="reject_may"):
    pass
for table in ("startup_fixture", "timesheetowner", "client", "project", "invoicingperiod"):
    assert sql("SELECT count(*) FROM " + table, fresh) == "0"
sql("ALTER TABLE invoicingperiod DROP CONSTRAINT reject_may", fresh)


def race():
    with application(database=fresh) as root:
        return mobile(root, login, 200)["owner"]["id"]


with ThreadPoolExecutor(2) as pool:
    starts = [pool.submit(race) for _ in range(2)]
    assert starts[0].result() == starts[1].result()
assert sql("SELECT count(*) FROM invoicingperiod", fresh) == "14"
assert sql("SELECT count(*) FROM startup_fixture", fresh) == "1"
print("Verified atomic rollback and concurrent retry")
