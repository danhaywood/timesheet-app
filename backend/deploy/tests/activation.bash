# Invoked only by tests/upgrade.sh in a fresh offline container.
set -euo pipefail
[[ -f /.dockerenv && $PWD == /checkout && ! -e /opt/timesheet ]]
old=$(printf '%040d' 1)
next=$(printf '%040d' 2)
base=/opt/timesheet
mkdir -p "$base/releases/"{"$old","$next"} /etc/{systemd/system,timesheet} /var/lib/timesheet /mock
cp backend/deploy/timesheet.service /etc/systemd/system/
for i in {1..60}; do pg_isready -U postgres -h 127.0.0.1 >/dev/null && break; sleep 1; done
runuser -u postgres -- psql -X -v ON_ERROR_STOP=1 <<'SQL'
\getenv pw POSTGRES_PASSWORD
CREATE ROLE timesheet LOGIN PASSWORD :'pw';
CREATE DATABASE timesheet;
\connect timesheet
GRANT CREATE ON SCHEMA public TO timesheet;
SET ROLE timesheet;
CREATE TABLE startup_fixture(name text);
INSERT INTO startup_fixture VALUES ('reference-v1');
CREATE TABLE flyway_schema_history(version text, success boolean);
INSERT INTO flyway_schema_history VALUES ('1',true);
CREATE TABLE editorreceipt(body text);
INSERT INTO editorreceipt VALUES ('original');
SQL
export TIMESHEET_PG_DATABASE=timesheet
printf 'TIMESHEET_SERVE_ORIGIN=https://mini.test.ts.net\nTIMESHEET_PG_DATABASE=timesheet\n' >/etc/timesheet/access.env
echo "$POSTGRES_PASSWORD" >/etc/timesheet-postgresql.password
echo test >/etc/timesheet/owner-password
trap 'cat /log /retry 2>/dev/null || true' ERR
echo old >"$base/releases/$old/timesheet.jar"
echo new >"$base/releases/$next/timesheet.jar"
ln -s "$base/releases/$old" "$base/current"
export PATH=/mock:$PATH
# The Python archive validator is exercised separately with real zip entries.
printf '#!/bin/bash\nexit 0\n' >/mock/python3
cat >/mock/systemctl <<'SCRIPT'
#!/bin/bash
case $1 in
    show) echo "$PPID" ;;
    is-active) grep -qx active /state ;;
    stop) echo stopped >/state ;;
    start)
        cat /opt/timesheet/current/timesheet.jar >>/starts
        echo active >/state
        if [[ $MODE == failure ]]; then
            runuser -u postgres -- psql timesheet -c "UPDATE editorreceipt SET body='partial'"
            exit 1
        fi ;;
esac
SCRIPT
cat >/mock/curl <<'SCRIPT'
#!/bin/bash
if [[ $* == *graphql* ]]; then echo 401; else echo 'href="/timesheet/index.html"'; fi
SCRIPT
cat >/mock/sha256sum <<'SCRIPT'
#!/bin/bash
if [[ $MODE == checksum && $1 == -c ]]; then exit 1; fi
exec /usr/bin/sha256sum "$@"
SCRIPT
cat >/mock/git <<'SCRIPT'
#!/bin/bash
case $1 in
    branch) echo main ;;
    remote) echo https://github.com/danhaywood/timesheet-app.git ;;
    rev-parse)
        if [[ $2 == --abbrev-ref ]]; then echo origin/main; else printf "%040d\n" 2; fi ;;
    pull|status) ;;
    *) exit 1 ;;
esac
SCRIPT
chmod +x /mock/*
overrides=/etc/systemd/system/timesheet.service.d
mkdir "$overrides"
touch "$overrides/rehearsal.conf"
if backend/deploy/backup.sh >/guard 2>&1; then exit 1; fi
grep 'Inspect service overrides' /guard
rm "$overrides/rehearsal.conf"
# A completed H2 restore rehearsal can leave the empty directory behind.
for mode in legacy checksum failure timeout success; do
    export MODE=$mode
    echo active >/state
    : >/starts
    ln -sfnT "$base/releases/$old" "$base/current"
    runuser -u postgres -- psql timesheet -c "UPDATE editorreceipt SET body='original'"
    flag=--activate-postgresql
    if [[ $mode == legacy ]]; then flag=--activate-migrations; fi
    if [[ $mode == timeout ]]; then sed -i 's/SECONDS + 120/SECONDS + 0/' backend/deploy/upgrade.sh; fi
    if [[ $mode == success ]]; then sed -i 's/SECONDS + 0/SECONDS + 120/' backend/deploy/upgrade.sh; fi
    result=0
    backend/deploy/upgrade.sh "$flag" "$old" "$next" >/log 2>&1 || result=$?
    if [[ $mode == success ]]; then
        [[ $result == 0 && $(cat /state) == active && $(cat /starts) == new ]]
    else
        [[ $result != 0 ]]
        case $mode in
            legacy) grep -q 'Old upgrade prompt' /log && [[ ! -s /starts ]] || exit 1 ;;
            checksum) [[ $(cat /starts) == old && $(cat /state) == active ]] ;;
            failure|timeout)
                [[ $(cat /state) == stopped && $(cat /starts) == new ]]
                snap=$(sed -n 's/^Backup: //p' /log)
                grep -F "restore" /log -i
                [[ $(runuser -u postgres -- pg_restore -f - -a -t editorreceipt < "$snap/database.dump" | grep "^original$") == original ]]
                if [[ $mode == failure ]]; then [[ $(runuser -u postgres -- psql -At timesheet -c 'TABLE editorreceipt') == partial ]]; fi ;;
        esac
    fi
    if [[ $mode == failure || $mode == success ]]; then
        if runuser -u nobody -- backend/deploy/upgrade.sh >/retry 2>&1; then
            [[ $mode == success ]]
            grep -q "Already deployed" /retry
        else
            [[ $mode == failure ]]
            grep -q "selected but unhealthy" /retry
        fi
    fi
    echo "Passed: $mode"
done

backend/deploy/restore.sh "$snap" timesheet_restore_demo
[[ $(cat /state) == stopped && $(cat "$base/current/timesheet.jar") == old ]]
[[ $(runuser -u postgres -- psql -At timesheet_restore_demo -c 'TABLE editorreceipt') == original ]]
grep -qx TIMESHEET_PG_DATABASE=timesheet_restore_demo /etc/timesheet/access.env
if backend/deploy/restore.sh "$snap" timesheet_restore_demo; then exit 1; fi
echo damage >> "$snap/database.dump"
if backend/deploy/restore.sh "$snap" timesheet_restore_corrupt; then exit 1; fi
echo "Passed: isolated restore and damaged backup rejection"

# Simulate the old unit and SDKMAN runtime, keeping the destination database real.
chmod 600 /etc/timesheet-postgresql.password
useradd --system timesheet
h2=/var/lib/timesheet/bookings.mv.db
echo disposable > "$h2"
echo unrelated > /var/lib/timesheet/keep
if backend/deploy/install-service.sh --replace-h2 >/install 2>&1; then exit 1; fi
grep 'empty public schema' /install
[[ -s $h2 ]]
runuser -u postgres -- psql -v ON_ERROR_STOP=1 timesheet -c 'DROP TABLE startup_fixture, flyway_schema_history, editorreceipt'
echo TIMESHEET_SERVE_ORIGIN=https://mini.test.ts.net >/etc/timesheet/access.env
mkdir -p "$base/java/bin" /usr/local/sbin
printf '#!/bin/bash\necho version \\"21.0.1\\"\n' >"$base/java/bin/java"
printf '#!/bin/bash\necho dans-mac-mini-ubuntu\n' >/mock/hostname
printf '#!/bin/bash\necho https://mini.test.ts.net\n' >backend/deploy/tailscale-origin.sh
printf '#!/bin/bash\nexit 1\n' >/mock/fuser
cp /mock/python3 /mock/systemd-analyze
cat >/mock/systemctl <<'SCRIPT'
#!/bin/bash
case "$*" in
    *Environment*) echo TIMESHEET_DATABASE=/var/lib/timesheet/bookings ;;
    *ActiveState*) echo inactive ;;
esac
SCRIPT
chmod +x /mock/* "$base/java/bin/java"
if echo cancel | script -qec 'backend/deploy/install-service.sh --replace-h2' /dev/null; then exit 1; fi
[[ -s $h2 ]]
echo "DISCARD dans-mac-mini-ubuntu $h2" | script -qec 'backend/deploy/install-service.sh --replace-h2' /dev/null
[[ ! -e $h2 && -s /var/lib/timesheet/keep && $(cat /etc/timesheet/owner-password) == test ]]
grep -qx 'TIMESHEET_PG_DATABASE=timesheet' /etc/timesheet/access.env
echo "Passed: destination guard, cancellation and targeted H2 disposal"
