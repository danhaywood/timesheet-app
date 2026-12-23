## 1. Establish keys and migration examples

- [x] 1.1 Define one starter catalogue table with confirmed Android and Causeway codes, including both ECP spelling differences, and test independent initialisation.
- [x] 1.2 Add shared examples for code cleaning, Unicode expansion, leading zeros, shorthand, invalid delimiters, duplicate numbers and cross-client collisions.
- [x] 1.3 Build populated legacy fixtures with retired records, period references, timed and unscheduled bookings, old receipts, undo history and pending edits.
- [ ] 1.4 Implement read-only preflight and actionable collision and ambiguity reports for both stores, with tests proving sources remain intact.

## 2. Update Causeway and imports

- [ ] 2.1 Add immutable unique codes and permanent ownership constraints, reserve retired codes and update Wicket creation, display and validation.
- [ ] 2.2 Enforce owner and local date identity and atomic invoicing period rekeying with stale preview rejection.
- [ ] 2.3 Implement global ticket numbers and canonical activity membership with exact transactional deletion checks and race tests.
- [ ] 2.4 Migrate legacy associations and amounts, retaining activity UUIDs and converting exact unscheduled splits with verified totals and rollback on ambiguity.
- [ ] 2.5 Replace allocation editing in Wicket with membership editing and implement single-ticket DSP readiness and optional tickets elsewhere.
- [ ] 2.6 Update Seb and Andi imports and test repeated rows, global conflicts, renamed destinations, precise durations and transactional failures.

## 3. Change the weekly exchange

- [ ] 3.1 Update contract examples and validators for codes, persistence flags, ticket number lists, activity revisions and exact owner-specific time.
- [ ] 3.2 Update scoped TypedWeek projection and Save dependencies, including omission, clearing, replacement, stale edits and two-activity transfers.
- [ ] 3.3 Test identical legacy receipt replay, changed payload rejection and safe failure of incompatible commands.
- [ ] 3.4 Export the schema, refresh query and fixtures for all three owners, regenerate Apollo models and verify selection and size constraints.
- [ ] 3.5 Update shared Kotlin validation and command, conflict and receipt codecs with JVM and WasmJS parity tests including exact large revisions.

## 4. Update Web and Android

- [ ] 4.1 Update Web mapping, drafts, ticket selection, readiness, transfers, conflict handling and retries against the revised exchange.
- [ ] 4.2 Upgrade Room and sample storage to codes and canonical membership on AllocationRow, preserving settings, aliases, history, local edits and mapped references.
- [ ] 4.3 Preserve pending UUIDs, payload bytes, dependencies and retry state during upgrade and block unresolved legacy replay with a visible explanation.
- [ ] 4.4 Update offline editors, prefix handling, deletion protection, Undo and Redo and monthly totals to use the new keys.
- [ ] 4.5 Map validated weekly fixtures in isolation without network calls or writes to Android’s working database.

## 5. Verify the coordinated upgrade

- [ ] 5.1 Run backend Maven verification and contract tests, checking fresh and upgraded disposable databases including failed migration and retry.
- [ ] 5.2 Run shared Kotlin JVM and WasmJS checks and clean and build Compose Web in separate invocations.
- [ ] 5.3 Run `./gradlew :app:assembleDebug :app:testDebugUnitTest` from Android and `./gradlew :app:connectedDebugAndroidTest` with only the intended disposable emulator connected.
- [ ] 5.4 Verify a two-ticket DSP hour survives save, reload and offline mapping, contributes 3600 seconds once and becomes ready upon retaining one number.
- [ ] 5.5 Verify exact deletion protection, stale transfers, empty days, imported time and offline retry state after restart and document release and recovery steps.
