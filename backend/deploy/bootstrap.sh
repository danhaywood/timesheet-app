#!/usr/bin/env bash
# The postgres entrypoint runs this only on an empty data volume.
set -euo pipefail
psql -X -v ON_ERROR_STOP=1 -U postgres -d postgres <<'SQL'
CREATE ROLE timesheet LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE;
CREATE DATABASE timesheet TEMPLATE template0;
REVOKE ALL ON DATABASE timesheet FROM PUBLIC;
GRANT CONNECT ON DATABASE timesheet TO timesheet;
\connect timesheet
GRANT CREATE, USAGE ON SCHEMA public TO timesheet;
SQL
# psql encrypts the password client-side. Do not print it or put it in SQL.
pw=$(cat /run/secrets/database)
printf '%s\n%s\n' "$pw" "$pw" | psql -X -v ON_ERROR_STOP=1 -U postgres -d postgres -c '\password timesheet'
