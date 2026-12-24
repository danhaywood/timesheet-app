## Why

A verified address and owner can survive a database replacement or restore, and a reused project code can refer to a different record.
24d.1d.1 lets Android establish which server catalogue its offline work belongs to before later changes introduce reconciliation and uploads.

## What Changes

- Use the complete MyCatalogue snapshot for Local catalogue refresh and the catalogue portion of fresh setup.
- Keep MyWeek for owner and policy checks and the independent Server timeline.
- Store the verified origin, owner, dataset and restore identifiers with generation-aware catalogue references.
- Upgrade an existing baseline in place through a read-only comparison and explicit first association.
- Explain missing or changed references and preserve unresolved local work, including the Pixel's BA-M-ESTUIX example.
- Stop automatic application when continuity fails and offer safe review, reconnection and retry.
- Keep this milestone read-only on the server regardless of write permission.

## Capabilities

### New Capabilities

- `android-catalogue-association` defines first association, durable identity, generation checks and recovery on Android.

### Modified Capabilities

- `android-catalogue-bootstrap` combines verified owner policy and catalogue identity in a single reviewed installation.
- `android-catalogue-refresh` uses MyCatalogue and checks continuity before applying clean changes.
- `android-backend-connection` distinguishes retained association evidence from the removable connection and invalidates outstanding reviews.

## Impact

Android Room, connection and setup state, catalogue projection, refresh UI, fixtures and the emulator guide change.
Reuse the merged 24d.1c shared Kotlin and GraphQL contract without backend changes or a device reset.
Fresh setup and catalogue refresh require a server supporting MyCatalogue.
Existing installations remain usable offline.
General three-way preview, command delivery, conflict resolution, deletion application and background sync remain later milestones.
