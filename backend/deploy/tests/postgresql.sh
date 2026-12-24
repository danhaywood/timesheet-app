#!/usr/bin/env bash
# Isolated PostgreSQL exercise. No connection settings from the deployment are needed.
set -euo pipefail
cd "$(dirname "$0")/../../.."
d=$(mktemp -d)
db=
cleanup() {
    if [[ -n $db ]]; then docker rm -f "$db" >/dev/null; fi
    rm -rf "$d"
}
trap cleanup EXIT
POSTGRES_PASSWORD=$(openssl rand -hex 24)
export POSTGRES_PASSWORD
db=$(docker run --rm -d -e POSTGRES_PASSWORD -p 127.0.0.1::5432 postgres:16)
export TIMESHEET_PG_PORT=$(docker port "$db" 5432/tcp | cut -d: -f2)
sql() { docker exec -i -u postgres "$db" psql -X -v ON_ERROR_STOP=1 -At "$@"; }
for i in {1..60}; do docker exec "$db" pg_isready -U postgres -h 127.0.0.1 >/dev/null && break; sleep 1; done
sql postgres <<'SQL'
\getenv pw POSTGRES_PASSWORD
CREATE ROLE timesheet LOGIN PASSWORD :'pw';
CREATE DATABASE timesheet;
\connect timesheet
GRANT CREATE ON SCHEMA public TO timesheet;
SQL
export SPRING_DATASOURCE_PASSWORD="$POSTGRES_PASSWORD" TIMESHEET_PASSWORD=fixture-test TIMESHEET_SERVE_ORIGIN=https://mini.example.ts.net

(
unset TIMESHEET_SERVE_ORIGIN TIMESHEET_PASSWORD
for name in andi imports demo mobile activity; do
  sql postgres -c "CREATE DATABASE timesheet_$name"
  sql "timesheet_$name" -c 'GRANT CREATE ON SCHEMA public TO timesheet'
done
export SPRING_DATASOURCE_USERNAME=timesheet SPRING_FLYWAY_LOCATIONS=classpath:db/migration/postgresql
export TEST_PG_URL="jdbc:postgresql://127.0.0.1:$TIMESHEET_PG_PORT/timesheet_"
mvn -B -Peditor -f backend/pom.xml -Dtest.url.andi="${TEST_PG_URL}andi" \
    -Dtest.url.imports="${TEST_PG_URL}imports" -Dtest.url.demo="${TEST_PG_URL}demo" \
    -Dtest.url.activity="${TEST_PG_URL}activity" -Dtest.url.mobile="${TEST_PG_URL}mobile" \
    -Dtest=AndiImportTest,SebImportTest,EditorTest,MobileAccessTest,ActivitySyncTest -Dsurefire.failIfNoSpecifiedTests=false verify
)
jar=(backend/webapp/target/*-exec.jar)
[[ ${#jar[@]} == 1 ]]
python3 backend/deploy/check_migrations.py "$jar"
# Keep the tested artefact stable while restarting it across recovery scenarios.
cp "$jar" "$d/verified.jar"
python3 backend/deploy/tests/production.py "$db" "$d/verified.jar" "$d"
