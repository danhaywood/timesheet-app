## Context

The scaffold exposes a name-only project through authenticated Wicket and stores it in ephemeral H2.
Android already has a client catalogue and a chronological editor, while subcontractors submit decimal hours.

## Goals / Non-Goals

Give Wicket a usable, tested domain with explicit actions and no public property setters.
Leave file imports, assisted splits, drag gestures, exports, deployment, remote endpoints and Android changes for later work.

## Decisions

Follow SimpleApp's four-module split with a thin executable assembly and an executable jar classifier so tests can depend on the regular jar.
Use Java 21 and keep EclipseLink and the existing development database.
Separate generated local keys from immutable public UUIDs.
Use normalised unique keys for client and project names and a client plus textual number for tickets.
Require project client in the constructor and prevent foreign key updates in JPA.
No operation changes an existing project's client.
Use opt-in development fixtures and the existing single authenticated principal, independent of timesheet owners.

Use exact decimal hours and validate the increment before rounding could occur.
Model optional placement as local start time and compute the end, retaining 24:00 for midnight.
Use half-open intervals and validate both replacement intervals before changing adjacent bookings.
Persist children by cascading from the day and remove orphans.
Touch a scalar on every aggregate mutation so EclipseLink advances the optimistic version even for inserts and child-only edits.
Reject a concurrent stale transaction instead of guessing a merge.

Derive export readiness from live work item amounts and policy.
An incomplete breakdown is a valid draft.
Changing booked time leaves explicit amounts untouched.
Move ticket associations within a day without changing activity durations and recompute both readiness states.

## Risks / Trade-offs

The local database resets on restart, so there is no migration of name-only development records.
The existing Android reassignment rule must be reconciled before integration.
Test actual persistence and simultaneous writers in addition to in-memory domain rules.
