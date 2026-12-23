## 1. Use the project code throughout Android

- [x] 1.1 Replace project name entry with a required canonical code, read-only after creation, retaining colour, description, availability and permanent ownership.
- [x] 1.2 Use code and description for search and code for project labels, palette, timeline, activity choices, accessibility and both totals views.
- [x] 1.3 Upgrade Room 12 to 13 in place, remove the unique name index, export the schema and preserve existing names while writing the code as the compatibility name for new projects.
- [x] 1.4 Test fresh and populated stores, duplicate codes including inactive projects, unrelated legacy name collisions, restart, historical totals, pending payloads and Undo and Redo.

## 2. Add projects from client details

- [x] 2.1 List active projects by code in palette order on saved clients and retain all-project counts and removal protections.
- [x] 2.2 Add client-scoped project creation with default colour, saved owner preselected and immediate refresh after a successful save.
- [x] 2.3 Preserve the navigation path, parent drafts and independent commits across Back, Cancel, rotation, failed writes and retry, including entry from the project picker.

## 3. Move ticket management to the client

- [x] 3.1 Compute the ten most recently used distinct tickets per client across all saved days and test ties, repeated use, inactive projects, unscheduled work and unused tickets.
- [x] 3.2 Show recent tickets and View all on saved clients, reuse searchable ticket management and remove ticket management from project details.
- [x] 3.3 Change standalone ticket actions to validate the saved client directly in both stores, preserving global uniqueness, prefix rules, deletion protection and pending operations.

## 4. Verify offline behaviour

- [x] 4.1 Update Compose and storage tests for nested navigation, creation before a first project, activity ticket selection, code labels and client isolation.
- [x] 4.2 Run `./gradlew :app:assembleDebug :app:testDebugUnitTest` from `android/` and the device suite on the intended emulator using the documented target selection procedure.
- [x] 4.3 Document manual checks for code-only creation, active projects, recent tickets, View all, draft preservation and restart in `manual-tests.md`.
