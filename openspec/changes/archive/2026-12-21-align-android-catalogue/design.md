## Context

The Android project editor currently permits changing the client when saved work and Undo or Redo have no ticket dependencies.
Causeway fixes the client at creation.
Room v6 can also contain projects awaiting a first assignment, mixed-case codes and unlinked tickets.
The [proposal](proposal.md) aligns the rules that determine whether Android catalogue records can be identified safely.

## Goals / Non-Goals

Make local project ownership permanent and prevent new code collisions before tracking edits.
Preserve client names, aliases, identifiers, historical totals, ticket details and offline operation.
Leave server mapping, connection settings, upload, queueing and changes to the shared API to subsequent stages.
Keep the Android timeline scoped to Dan.
Seb’s half-hour bookings and Andi’s minute precision are backend concerns.

## Decisions

### Lock the first saved client UUID

Keep the picker, search and inline client creation for new projects and projects in Needs client.
Show the linked client name as read-only after assignment.
Explain that work for another client needs a distinct project and the old project can be deactivated.
An existing local assignment at upgrade is authoritative even if the user previously changed it.
Compare the submitted UUID with the current row in the transaction, including stale drafts, imports from earlier app state and inactive projects.
Allow a replay of the same completed save.
Retire the conditional project reassignment checks in the UI and store.
Keep activity-level project selection and incompatible ticket checks intact.
Client renames and inclusion preferences still apply across months.

### Use uppercase codes on Android

Store and display uppercase project codes and ticket numbers, preserving client names, aliases and free text.
Use the same validation functions in the picker, editor, sample store and Room.
Match [Causeway catalogue rules](../../../../backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/Project.java) using locale-independent case conversion and UTF-16 lengths.
Use Unicode whitespace trimming, collapsing internal whitespace for names and aliases only.

| Value | Validation |
| --- | --- |
| Client name | Nonblank, at most 100 characters after cleaning, unique ignoring case |
| Project code | Uppercase with Locale.ROOT, clean, limit to 100 and compare lowercase keys globally including inactive projects |
| Alias | Clean, limit to 100, compare lowercase keys within the project against aliases and the canonical code, reject embedded commas and limit the comma-space joined list to 1000 |
| Ticket number | Trim, uppercase with Locale.ROOT, limit to 255 and compare within the client, preserving punctuation, internal spaces and leading zeros |

Keep existing Android uniqueness checks as well as backend collision checks.
For example, Straße and STRASSE can produce the same backend code.
Do not make ticket suggestions from another client or silently pick between ambiguous legacy matches.
Keep names, codes and numbers separate from free-text fields.
The [ticket rules](../../../../backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/Ticket.java) take precedence for server compatibility over the original lowercase-only trial examples.
Reconcile the shared examples before exchanging identifiers in 22c.

### Give immediate editing feedback

Display uppercase codes during editing and retain the original ticket query for title matching.
Use the same field-specific validation results for the form and the store.
Scroll the relevant warning into view and keep save failures affecting the entire form separate.

### Upgrade Room from version 6 to 7

Convert all project codes and ticket numbers and rebuild their lookup keys in a single migration transaction.
Map the old BA-CM (maint) and BA-CM (admin) examples to BA-CM (MNT) and BA_CM (ADM) respectively on upgrade and fresh installs.
Keep all UUIDs, links, times, positions and settings.
Give later colliding records a numeric suffix in stable palette or ticket insertion order and apply the length limits without splitting surrogate pairs.
Allow unchanged legacy aliases or client names outside current limits when modifying unrelated fields.

## Risks / Trade-offs

- Explain that the initial client choice is permanent before the user saves.
- Existing Causeway fixtures may still use the previous ECP names.
  Map those explicitly in 22c before connecting the phone.
