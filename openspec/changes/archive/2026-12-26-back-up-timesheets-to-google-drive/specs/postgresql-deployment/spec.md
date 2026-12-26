## ADDED Requirements

### Requirement: Encrypted scheduled backup export

The deployment SHALL support an independently enabled hourly rclone export of complete verified scheduled bundles to a dedicated Google Drive destination with client-side encryption of contents and names.
Credentials and recovery keys SHALL remain outside version control, transferred bundles and logs.

#### Scenario: Enable and remove the exporter

- **WHEN** the operator installs twice with valid private configuration
- **THEN** one export schedule exists and can run without the checkout
- **AND** removing it preserves local scheduling and both backup sets

#### Scenario: Reject unsafe configuration

- **WHEN** the configured destination bypasses encryption or the credentials are accessible to other users
- **THEN** the exporter fails before transferring data and reports the problem without exposing secrets

#### Scenario: Select an eligible recovery point

- **WHEN** a successful scheduled bundle is available alongside manual, upgrade, linked or incomplete directories
- **THEN** only the eligible scheduled bundle is exported under a unique dated path after verifying its staged contents
- **AND** no backend interruption, new database dump or maintenance lock is required

### Requirement: Verified publication and independent export health

The exporter SHALL check every decrypted file against the source before publishing a completion record.
It SHALL support bounded retries, independent failure reporting and discovery without the original host.

#### Scenario: Interrupted or corrupt transfer

- **WHEN** a transfer is interrupted or a downloaded file differs from the staged source
- **THEN** the attempt is excluded from recovery and the next hourly invocation can retry safely
- **AND** local success, previous verified remote backups and service availability are preserved

#### Scenario: Retry after losing the local acknowledgement

- **WHEN** Drive already holds a verified matching completion for the same source and local acknowledgement is absent
- **THEN** the exporter recognises the existing valid copy without duplicating it
- **AND** conflicting or ambiguous completions cause a visible failure without overwrite

#### Scenario: Missed export or lost source

- **WHEN** an eligible local success remains unverified remotely for two hours, a transfer fails or Drive cannot be checked
- **THEN** independent status returns nonzero and identifies the problem and last known verified export if available
- **AND** an unexported source lost to local rotation remains visible until acknowledged

### Requirement: Independent Drive retention

Remote deletion SHALL require explicit confirmation of a fresh preview and protect the fourteen newest verified remote recovery points.

#### Scenario: Local rotation

- **WHEN** the local scheduler removes a bundle
- **THEN** the remote copy remains available without relying on the original directory

#### Scenario: Confirm a safe prune

- **WHEN** fifteen verified copies exist and the operator confirms the unchanged preview after verification
- **THEN** only the oldest eligible copy is removed and unrelated and incomplete entries remain untouched
- **AND** a changed preview or failed verification prevents deletion

### Requirement: Recover on replacement storage

The deployment SHALL provide a recovery procedure using a downloaded verified bundle and separately held credentials without relying on the original host, volume or local transfer history.

#### Scenario: Restore the matching release privately

- **WHEN** an operator recovers a verified bundle on fresh isolated PostgreSQL 16 storage
- **THEN** the saved application image, database migrations, bookings and operation receipts match the source
- **AND** replacement preserves dataset identity, rotates restore identity and keeps mobile writes blocked pending review

#### Scenario: Reject an unsafe recovery

- **WHEN** keys are wrong, contents are incomplete or damaged, or the required image identity cannot be verified
- **THEN** recovery stops before activation and leaves existing deployments untouched
