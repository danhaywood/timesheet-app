# Agree how mobile and web edits merge

[Roadmap](../README.md) · Outline proposal 15 of 17

## Why

Independently valid edits can overlap after synchronization even when they have different IDs.

## Proposed scope

Describe stable IDs, versions, incremental reads, retries, idempotency, deletions and reference data. Compare day-level revisions with entry-level conflict handling. Decide whether proposals stay local. Keep the contract independent of the Causeway UI.

## Demonstration

Walk through example exchanges for duplicate delivery, an offline deletion versus a web edit, and separately created Alpha 10:00–11:00 and Beta 10:30–11:30. Show how the conflict is surfaced without losing either edit.
