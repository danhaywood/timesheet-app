## Why

First launch establishes a common catalogue, but subsequent web changes currently reach only the read-only Server preview.
24d.1b lets Dan bring new projects and corrections into offline use without resetting the phone or risking unsent work.

## What Changes

- Add **Refresh catalogue** to the Local timeline overflow menu with progress, a concise result and a retry path.
- Read the complete authorised catalogue through the existing verified MyWeek operation on explicit request.
- Import new clients, projects and tickets and update clean records in place, including aliases, retirement and restoration.
- Preserve each locally edited record in full, including its original baseline and queued operations, even when different fields changed on the web.
- Report deferred changes and missing records without inferring deletion.
- Keep Server refresh, connection checks and weekly activities separate from catalogue refresh.

## Capabilities

### New Capabilities

- `android-catalogue-refresh` covers manual download, identity matching, conservative updates, failure recovery and result reporting.

### Modified Capabilities

- `android-week-preview` adds the catalogue action exclusively to Local overflow and keeps Server Refresh read-only.

## Impact

Android changes span the Compose timeline, connection handling, Room catalogue storage and tests.
The existing schema and mobile read contract supply the baseline and snapshot.
No backend deployment, reset or shared contract change is required.
Dataset identity and authenticated writes belong to 24d.1c.
Field reconciliation, web precedence and catalogue uploads wait for 24d.1d.
Activity sync remains in 24d.2.
