## 1. Read and compare catalogue identity

- [x] 1.1 Add an Android MyCatalogue read using the existing private transport, empty variables and shared decoder, with synthetic success, denial, invalid scope and unsupported-server tests.
- [x] 1.2 Map complete live records and ordered deletion markers without losing exact revisions, nullable values, alias order, ownership, generations or full ticket numbers.
- [x] 1.3 Implement a pure association comparison using shared continuity decisions, with tests for first association, incomplete identity, changed origin or owner, replacement, restoration, revision regression and reused keys.

## 2. Persist the association safely

- [x] 2.1 Add Room schema export and a non-destructive migration from version 15 for association evidence, record generations, deletion history and unresolved references.
- [x] 2.2 Test pending, legacy and installed upgrades with offline bookings, protected catalogue edits and mixed pending operations, preserving all local identities and queue payloads.
- [x] 2.3 Implement an atomic first-association commit that rechecks binding, installation and compared inputs, with rollback, cancellation, restart and duplicate confirmation tests.

## 3. Integrate setup and Local refresh

- [x] 3.1 Verify MyWeek policy and MyCatalogue identity during fresh setup and persist the reviewed catalogue and association together on Get started without another read.
- [x] 3.2 Add an accessible first-association review with verified origin and owner, historical uncertainty, matched counts, exceptions, acknowledgement and cancellation.
- [x] 3.3 Guard clean refreshes by dataset and record generation, preserve ambiguous dependencies and retain BA-M-ESTUIX locally across repeated downloads.
- [x] 3.4 Handle disconnect, rebind, stale responses, older servers and continuity failures with explicit retry or review while keeping connection checks and Server preview independent.

## 4. Verify the Android experience

- [x] 4.1 Update disposable fixtures and the Android guide for both reads and exercise setup, association, missing records and recovery with rotation, large text and accessibility checks on API 37.
- [x] 4.2 Verify the debug build, JVM and emulator suites, including zero mutations with either permission, restart safety, pending counts, Undo and Redo and idempotent repeat refresh.
- [x] 4.3 Rehearse the Pixel upgrade against the mini with the existing baseline, recording any missing or changed references and confirming offline relaunch without a reset or upload.
