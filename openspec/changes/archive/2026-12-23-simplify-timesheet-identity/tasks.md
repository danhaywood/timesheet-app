## 1. Establish keys and migration examples

- [x] 1.1 Define one starter catalogue table with confirmed Android and Causeway codes, including both ECP spelling differences, and test independent initialisation.
- [x] 1.2 Add shared examples for code cleaning, Unicode expansion, leading zeros, shorthand, invalid delimiters, duplicate numbers and cross-client collisions.
- [x] 1.3 Build populated legacy fixtures with retired records, period references, timed and unscheduled bookings, old receipts, undo history and pending edits.
- [x] 1.4 Document the fresh test database boundary for both applications.

## 2. Update Causeway and imports

- [x] 2.1 Add immutable unique codes and permanent ownership constraints, reserve retired codes and update Wicket creation, display and validation.
- [x] 2.2 Enforce owner and local date identity and atomic invoicing period rekeying with stale preview rejection.
- [x] 2.3 Implement global ticket numbers and canonical activity membership with exact transactional deletion checks and race tests.
- [x] 2.4 Verify fresh schema creation without the association table.
- [x] 2.5 Replace allocation editing in Wicket with membership editing and implement single-ticket DSP readiness and optional tickets elsewhere.
- [x] 2.6 Update Seb and Andi imports and test repeated rows, global conflicts, renamed destinations, precise durations and transactional failures.

## 3. Change the weekly exchange

- [x] 3.1 Update contract examples and validators for codes, persistence flags, ticket number lists, activity revisions and exact owner-specific time.
- [x] 3.2 Update scoped TypedWeek projection and Save dependencies, including omission, clearing, replacement, stale edits and two-activity transfers.
- [x] 3.3 Test identical receipt replay, changed payload rejection and safe failure of incompatible commands.
- [x] 3.4 Export the schema, refresh query and fixtures for all three owners, regenerate Apollo models and verify selection and size constraints.
- [x] 3.5 Update shared Kotlin validation and command, conflict and receipt codecs with JVM and WasmJS parity tests including exact large revisions.

## 4. Update Web and Android

- [x] 4.1 Update Web mapping, drafts, ticket selection, readiness, transfers, conflict handling and retries against the revised exchange.
- [x] 4.2 Upgrade Room and sample storage to codes and canonical membership on AllocationRow, preserving settings, aliases, history, local edits and mapped references.
- [x] 4.3 Preserve pending UUIDs, payload bytes, dependencies and retry state across same-version restarts.
- [x] 4.4 Update offline editors, prefix handling, deletion protection, Undo and Redo and monthly totals to use the new keys.
- [x] 4.5 Map validated weekly fixtures in isolation without network calls or writes to Android’s working database.

## 5. Verify the coordinated upgrade

- [x] 5.1 Run backend Maven verification and contract tests, checking fresh disposable databases and retry.
- [x] 5.2 Run shared Kotlin JVM and WasmJS checks and clean and build Compose Web in separate invocations.
- [x] 5.3 Run Android assembly and unit tests and the device suite on the disposable API 37 emulator using targeted instrumentation because the paired Pixel is connected.
- [x] 5.4 Verify a two-ticket DSP hour survives save, reload and offline mapping, contributes 3600 seconds once and becomes ready upon retaining one number.
- [x] 5.5 Verify exact deletion protection, stale transfers, empty days, imported time and offline retry state after restart and document release and recovery steps.
