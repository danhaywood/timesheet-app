# Replace H2 with PostgreSQL on the Ubuntu mini

[Deployment roadmap](../README.md#deployment-on-the-ubuntu-mac-mini) · Outline proposal

## Scope

Move the production backend to a local PostgreSQL database with a dedicated application role.
Keep the database off the public network and keep credentials outside the repository.
Adapt the [Flyway migrations](../../changes/archive/2026-12-24-introduce-flyway-migrations/proposal.md) and run integration tests against PostgreSQL.
Rehearse the transfer from a closed H2 snapshot and compare owner bindings, bookings, ticket numbers, revisions and retry receipts.
Retain the matching H2 release and backup until the cutover checks pass.

Replace H2 file backups with PostgreSQL dumps and test restoration into an empty database.
Update the [deployment runbook](../../../backend/runbook-backend-deploy.md), service configuration and backup helper together.
Retire the live H2 reset procedure when PostgreSQL becomes the production store.
