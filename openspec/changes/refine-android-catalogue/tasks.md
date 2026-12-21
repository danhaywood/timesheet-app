## 1. Project descriptions

- [ ] 1.1 Add an optional description to the Android project model, drafts and Room schema with a transactional 7 to 8 migration and fresh-install support.
- [ ] 1.2 Replace alias fields and search with description editing and lookup, preserving hidden aliases without validating them against code changes.
- [ ] 1.3 Test populated upgrades, reopen, rollback, clearing a description, repeated descriptions, legacy aliases, inactive projects and stale writes.

## 2. Colour selection

- [ ] 2.1 Build an accessible hue and saturation wheel with brightness, editable RGB hex, inline validation and a contrasting palette preview.
- [ ] 2.2 Preserve the draft across picker cancellation, rotation and inline client creation and publish colours only on project Save.
- [ ] 2.3 Test RGB round trips, black and white, invalid input, keyboard operation and readable labels in both themes.

## 3. Client tickets from project details

- [ ] 3.1 Add a client-labelled ticket list for saved projects, with search, optional details and guidance for unassigned projects.
- [ ] 3.2 Reuse uppercase number input and title search for standalone creation with optional details and independent save, cancel and retry.
- [ ] 3.3 Protect references from every date, draft and Undo and Redo snapshot, explain deletion restrictions inline and serialize mutations with activity edits.
- [ ] 3.4 Recheck client, identity and references transactionally and refresh the list and picker without clearing history or the project draft.
- [ ] 3.5 Test cross-project reuse, client isolation, concurrent links, duplicate creation, failed saves, protected history and unused ticket deletion after restart.

## 4. Offline verification

- [ ] 4.1 Run the Android debug build, unit tests and emulator instrumentation, including upgrade and Compose regression coverage.
- [ ] 4.2 Exercise DSP and ECP on a phone-sized display with the keyboard open and enlarged text, checking restart, colour contrast, ticket visibility, Undo, Redo and unchanged totals.
