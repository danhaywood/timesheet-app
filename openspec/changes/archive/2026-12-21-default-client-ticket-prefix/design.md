## Context

Android and Causeway own separate client catalogues before 24c.
The weekly editor receives a versioned client projection per project and sends ticket IDs for existing links.
Spreadsheet imports also use the backend ticket constructor.

## Goals / Non-Goals

Reduce typing without changing historical identities or spreadsheet parsing.
Prepare the client field for 24c without connecting Android.

## Decisions

- Use a nullable ticketPrefix on the client, trimmed and uppercased with blank meaning cleared.
  Seed DSP once so a later clear or rename survives.
- Expand only interactive ASCII digit strings that do not already have the configured prefix.
  Keep leading zeros and check the expanded length against the 255-character number limit.
  Apply this before lookup and duplicate detection, leaving persisted numbers and ID-based selections alone.
- Include the prefix with project client metadata and in Android pending client snapshots.
  Use an explicit null to clear the value and preserve omitted fields on older writes.

## Risks / Trade-offs

An imported bare number may coexist with its prefixed counterpart.
Keep historical tickets selectable by identity and let users see the default before creating new tickets.

## Migration Plan

Add a nullable column and seed DSP on Android upgrade and fresh installation.
Document the equivalent persistent backend upgrade alongside the existing manual schema steps.
Back up persistent data before upgrading and restore it with its previous build on rollback.

## Open Questions

Live exchange and reconciliation of different device defaults belong to 24c and 24d.
