# Maintain clients separately and require a client for every project

[Activity 8a](../../planned-changes/README.md)

## Why

[Activity 8](../archive/2026-12-20-navigate-and-summarise-days/proposal.md) groups time by optional text entered separately on each project.
A shared client record lets the user rename DSP once and keep TDA1 and TDA2 together across months.

## What Changes

- Add an offline Clients list to create, rename and remove unused clients.
- **BREAKING** Require one client when saving a project.
  Search and select an existing client or add one without losing the project draft.
- Convert existing client names and offer a resumable assignment list for projects with missing clients, including inactive projects.
- Group previous and current month totals by client identity.
  Use each project’s current assignment for all its recorded time.
- Add **Include in client totals** to each client, enabled by default.
  Turn it off when creating the starter Home client so Domestic remains visible only in By project.
- Install the starter catalogue once on new and existing installations.
  Remove unused original placeholders and retire those with history.
  Keep the existing timeline demonstration separate.

## Capabilities

### New Capabilities

- `client-management` covers offline client records, naming and protection against deleting referenced clients.

### Modified Capabilities

- `project-management` replaces optional text with a required selection and handles legacy assignments.
- `local-timesheet-storage` covers fresh installations, migration and durable client links.
- `monthly-totals` groups saved time by client ID and keeps all recorded time available by project.

## Impact

This affects Android project management, Room storage and monthly reports.
The backend, sync contract, billing and historical versions of client assignments remain out of scope.

## Representative sample data

Use these four clients and thirteen projects in the normal app and regression tests, without creating any time entries.
Preserve the spelling, case and punctuation shown here.

| Client | Projects |
| --- | --- |
| DSP | TDA1, TDA2 |
| ECP | BA-CM (maint), BA-CM (admin), BA-CP-EINVFR, BA-CP-GRANim, BA-CS (incidents), BA-M-ESTUIX, DP-CM-PFMAIN, DP-CP-UPGDT |
| Home | Domestic |
| HAL | HAL admin, Causeway |
