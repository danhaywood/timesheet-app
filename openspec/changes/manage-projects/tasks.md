## 1. Model and persist projects

- [ ] 1.1 Define project status, alias values, normalisation, unique name validation and search with unit tests for shared names, case, spacing and duplicate matches.
- [ ] 1.2 Add the Room version 2 schema, active flag, name key, alias table and migration while preserving the original schema export.
- [ ] 1.3 Verify fresh creation, upgrade of two populated days, failed migration recovery and reopening using isolated databases.
- [ ] 1.4 Implement ordered project observation and transactional creation, edits, deactivation and reactivation with stable IDs and positions.
- [ ] 1.5 Test rollback between project and alias writes, stale edits, competing writes and retry after an uncertain commit.

## 2. Integrate with saved days

- [ ] 2.1 Resolve saved entries from all projects and expose active choices separately for both palette layouts and the allocation editor.
- [ ] 2.2 Validate assignment changes at commit time while permitting corrections and genuine Undo involving inactive projects.
- [ ] 2.3 Refresh project metadata in current and previous snapshots by UUID and test allocation Undo across rename, recolour and deactivation.
- [ ] 2.4 Test changes across multiple dates and rejection of stale drops without overwriting newer work.

## 3. Build the project manager

- [ ] 3.1 Provide a labelled Projects action, searchable active and inactive lists and an empty palette with access to project management.
- [ ] 3.2 Add the project form with accessible colour choices, alias editing, validation, Save, Cancel and retry with the same draft.
- [ ] 3.3 Support deactivation and reactivation and explain how renaming affects previous days.
- [ ] 3.4 Preserve timeline view settings, guard unresolved edits and keep management out of the debug sample.
- [ ] 3.5 Show inactive assignments in the allocation editor and permit either keeping the assignment or selecting an active replacement.

## 4. Verify the offline workflow

- [ ] 4.1 Exercise both palette layouts with long names, large text, TalkBack, scrolling, drag and tap assignment, plus the zero-active-project case.
- [ ] 4.2 Run the Android build, unit and isolated emulator tests including migration, project form recovery and sample regression coverage.
- [ ] 4.3 In airplane mode run the Atlas and Borealis demonstration, restart and check yesterday’s allocation, today’s Domestic entry, the blank break and restored palette order.
