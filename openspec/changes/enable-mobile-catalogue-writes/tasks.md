## 1. Define the catalogue exchange

- [ ] 1.1 Specify MyCatalogue and ApplyCatalogueChange documents, field mappings, action-specific preconditions, null handling and accepted, conflict and rejection examples in the shared contract.
- [ ] 1.2 Add executable contract cases for first association, replacement at the same origin, owner mismatch, restore, revision regression and preservation of pending edits.
- [ ] 1.3 Define full-scope validation, deletion generations and acknowledgement matching using examples from the 24d.1a baseline and an offline project creation.

## 2. Persist identity and protect recovery

- [ ] 2.1 Add ordered Flyway migrations for PostgreSQL and H2 covering singleton identity, write permission, deletion markers and unique owner-scoped catalogue receipts.
- [ ] 2.2 Verify fresh and populated databases, concurrent startup and restart preserve identifiers, existing fixtures and receipts without granting write access.
- [ ] 2.3 Extend backup and recovery to verify identity, rotate the restore UUID in the recovered copy before activation and keep the source unchanged.
- [ ] 2.4 Rehearse a pre-feature backup upgrade, a restored older baseline, failed identity verification and a subsequent backup using isolated PostgreSQL.

## 3. Authorise and read

- [ ] 3.1 Add Wicket grant and revoke actions for active bound owners, clearing permission on login changes and testing denial for existing readers.
- [ ] 3.2 Extend the exact mobile operation allowlist and transaction-level checks, preserving current MyWeek, browser and mixed-credential behaviour.
- [ ] 3.3 Capture deletion markers atomically across existing administration, indirect and mobile deletion paths and test reuse of a business key.
- [ ] 3.4 Project all catalogue fields, generation guards, markers and metadata consistently in MyCatalogue and test empty and concurrently edited catalogues.

## 4. Apply guarded changes

- [ ] 4.1 Implement the strict command decoder and generated Causeway mutation with grant and continuity checks before receipt access.
- [ ] 4.2 Implement conditional client, project and ticket creation and update with permanent ownership, independent revisions, parent dependencies and complete field validation.
- [ ] 4.3 Implement non-cascading deletion with cross-owner and off-week reference checks and protect against concurrent membership changes.
- [ ] 4.4 Commit receipts with changes and freeze deterministic rejections, rejecting UUID reuse with different content.
- [ ] 4.5 Exercise concurrent delivery, conflicting creates, stale generations, Wicket races, transaction rollback, lost replies, restart, revoked permission and replay after later edits.

## 5. Publish and verify

- [ ] 5.1 Export and review the application schema and HTTP fixtures, checking existing MyWeek and TypedWeek exchanges for compatibility.
- [ ] 5.2 Generate shared Kotlin read models and add strict command and receipt codecs with JVM and WasmJS tests for malformed, partial and delayed results.
- [ ] 5.3 Verify Maven contract and editor builds, Android compilation and unit tests, PostgreSQL integration and Compose recovery against the reviewed fixtures.
- [ ] 5.4 Document permission rollout, first association, manual restore precautions and recovery checks in the runbook and hand off the protocol to 24d.1d without enabling Android uploads.
