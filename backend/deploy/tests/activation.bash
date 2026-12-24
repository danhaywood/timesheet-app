# Invoked only by tests/upgrade.sh in a fresh offline container.
set -euo pipefail
[[ -f /.dockerenv && $PWD == /checkout && ! -e /opt/timesheet ]]
old=$(printf '%040d' 1)
next=$(printf '%040d' 2)
base=/opt/timesheet
mkdir -p "$base/releases/"{"$old","$next"} /etc/{systemd/system,timesheet} /var/lib/timesheet /mock
cp backend/deploy/timesheet.service /etc/systemd/system/
echo origin >/etc/timesheet/access.env
echo original >/var/lib/timesheet/bookings.mv.db
echo old >"$base/releases/$old/timesheet.jar"
echo new >"$base/releases/$next/timesheet.jar"
ln -s "$base/releases/$old" "$base/current"
export PATH=/mock:$PATH
# The Python archive validator is exercised separately with real zip entries.
printf '#!/bin/bash\nexit 0\n' >/mock/python3
cat >/mock/systemctl <<'SCRIPT'
#!/bin/bash
case $1 in
    is-active) grep -qx active /state ;;
    stop) echo stopped >/state ;;
    start)
        cat /opt/timesheet/current/timesheet.jar >>/starts
        echo active >/state
        if [[ $MODE == failure ]]; then
            echo partial >/var/lib/timesheet/bookings.mv.db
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
for mode in legacy checksum failure timeout success; do
    export MODE=$mode
    echo active >/state
    : >/starts
    ln -sfnT "$base/releases/$old" "$base/current"
    echo original >/var/lib/timesheet/bookings.mv.db
    flag=--activate-migrations
    if [[ $mode == legacy ]]; then flag=--activate-reviewed; fi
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
                [[ $(tar -xOf "$snap/backup.tar" var/lib/timesheet/bookings.mv.db) == original ]]
                if [[ $mode == failure ]]; then grep -qx partial /var/lib/timesheet/bookings.mv.db; fi ;;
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
