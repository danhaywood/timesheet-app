# Personal timesheet roadmap

Activity numbers show the current roadmap order and may change when work moves.
Use the descriptive OpenSpec change name, such as `persist-timesheet-locally`, for permanent references.
Keep one active change per worktree.
When promoting a draft, expand its proposal, resolve the relevant questions and update this index.

The completed monorepo reorganisation allows Android and Apache Causeway development to proceed in [separate worktrees](../../docs/parallel-development.md).

The timeline interaction trials test whether reconstructing a day feels fast on a phone.
Voice work follows offline editing, accessibility and mobile–web synchronisation.
The voice experiment can inform later conversational changes when it resumes.

## Agreed constraints

- Use Kotlin, Compose and Material 3 on Android. Keep manual entry available offline and save completed edits locally once persistence lands.
- Require start times for Dan and Andi and duration-only bookings for Seb.
  Keep Dan's activities on a 15-minute grid.
  Short breaks may remain blank.
  Longer chores can be recorded as Domestic.
- Keep Seb's DSP bookings in half-hour increments without inventing time slots.
- Preserve Andi's ECP start and end times to the minute and round only reporting totals to 0.01 h.
- Prevent new overlaps during manual entry but preserve overlapping activities received through sync.
  Warn in provisional reports and block final reporting until affected overlaps are resolved.
- Use Android for primary capture and the web for corrections.
  Require a server connection on first launch to initialise the working catalogue, then allow unrestricted offline work.
  Download the complete authorised catalogue on every sync and preserve each activity's creation origin.
  Merge compatible edits and prefer the web correction when the same data changes incompatibly.
- Archive a project by marking it inactive in [Projects](../specs/project-management/spec.md).
  This hides it from the palette while retaining recorded time and ticket links.
  Individual activities have no archive status in the sync contract.
  Before enabling sync, remove the independent activity archive action and flag from Causeway and update the [backend requirements](../specs/timesheet-domain/spec.md).
- Keep ticket numbers globally unique and restrict ticket selection to the project’s client.
  Require exactly one ticket per DSP activity at export.
  ECP activity codes are projects and tickets are optional.
- Record precise, unambiguous voice statements immediately. Count estimates only after confirmation. Never invent work to fill a gap.
- Touch and voice share application operations. The model has no direct database access. Screen-on voice is enough initially.
- Use real work data only under terms excluding model training. Keep unrestricted provider credentials off the device.
- Develop the Causeway web application independently of Android.
  Use GraphQL Simple and the [sync contract](../specs/timesheet-sync-contract/spec.md) for [web endpoints](../changes/archive/2026-12-21-introduce-causeway-backend/proposal.md) and [mobile synchronisation](synchronise-timesheets/proposal.md).

## Questions for exploration

- What does a representative day look like, and are descriptions, client hierarchies or billing categories needed?
- How should overnight work and time zone changes appear?
- Would suggested calendar anchors save enough time to justify calendar access?

Technology choices such as Room, WorkManager and Gemini Live remain candidates. Each demonstration describes a way to evaluate the proposal.

## A. Prove timeline interactions

1. [Establish the emulator feedback loop](../../docs/android-agent-workflow.md) (completed 2026-12-19)
2. [Display a sample working day](../changes/archive/2026-12-19-introduce-daily-timeline/proposal.md) (completed 2026-12-19)
3. [Edit allocations directly](../changes/archive/2026-12-19-enable-timeline-entry/proposal.md) (completed 2026-12-19)
4. [Zoom the daily timeline](../changes/archive/2026-12-20-zoom-daily-timeline/proposal.md) (completed 2026-12-20)
5. [Speed up retrospective corrections](../changes/archive/2026-12-20-streamline-timeline-editing/proposal.md) (completed 2026-12-20)

## B. Use the app offline day to day

6. [Save and navigate days offline](../changes/archive/2026-12-20-persist-timesheet-locally/proposal.md) (completed 2026-12-20)
7. [Manage the project palette](../changes/archive/2026-12-20-manage-projects/proposal.md) (completed 2026-12-20)
8. [Review monthly totals by client and project](../changes/archive/2026-12-20-navigate-and-summarise-days/proposal.md) (completed 2026-12-20)
9. [Maintain clients separately and require a client for every project](../changes/archive/2026-12-20-manage-clients/proposal.md) (completed 2026-12-20)

## C. Refine touch and accessibility

10. [Refine touch and accessibility](../changes/archive/2026-12-20-improve-timeline-ergonomics/proposal.md) (completed 2026-12-20), including multi-step Undo, immediate deletion, a start/end time slider, a wider activity editor that keeps ECP project names on one line and a single row for day navigation and 25%–150% zoom
11. [Simplify the Android palette and activity editor](../changes/archive/2026-12-20-refine-android-editor/proposal.md) (completed 2026-12-20) with a right-hand palette, Undo and Redo icons and a project drop-down
    - Tap a pending quarter-hour again to cancel it before choosing a project.
      Keep Cancel and Back available.
      For a longer range, tapping the last selected endpoint again cancels it while tapping inside still shortens it.
      Cancellation leaves saved activities and Undo and Redo history unchanged.
12. [Tag activities with ticket numbers](../changes/archive/2026-12-20-tag-activities-with-tickets/proposal.md) (completed 2026-12-20) using optional, one-tap labels scoped to the project’s client

## D. Connect to Apache Causeway

13. [Agree how mobile and web edits merge](../changes/archive/2026-12-21-define-timesheet-sync-contract/proposal.md) (completed 2026-12-21) with Causeway GraphQL Simple
14. [Prepare the monorepo for Apache Causeway](../changes/archive/2026-12-19-prepare-monorepo/proposal.md) (completed 2026-12-19)
15. [Scaffold the Compose weekly preview](../changes/archive/2026-12-20-scaffold-compose-web/proposal.md) (completed 2026-12-20)
16. [Establish the timesheet domain in Causeway](../changes/archive/2026-12-20-establish-timesheet-domain/proposal.md) (completed 2026-12-20) with owners, working days, projects and client-scoped tickets
17. [Refine owner booking rules](../changes/archive/2026-12-21-refine-owner-booking-rules/proposal.md) (completed 2026-12-21) for Dan, Seb and Andi
18. [Edit the timesheet on the web](../changes/archive/2026-12-21-introduce-causeway-backend/proposal.md) (completed 2026-12-21)
19. [Import Seb's DSP spreadsheets](../changes/archive/2026-12-21-import-seb-dsp-timesheets/proposal.md) (completed 2026-12-21)
20. [Introduce client invoicing periods](../changes/archive/2026-12-21-introduce-invoicing-periods/proposal.md) (completed 2026-12-21) for DSP and ECP imports and reporting
    - **Backlog** — Automatically create a monthly period when an activity is assigned to a month without a period for DSP or ECP.
      Respect existing custom or split periods and skip HAL and Home.
    - **Backlog** — Allow an operator to split a period at a chosen date and merge adjacent periods for the same client.
      For example, split DSP December into 1–11 and 12–31 December, then merge them again without changing ECP’s month or the underlying bookings.
21. [Import Andi's ECP timesheets](../changes/archive/2026-12-21-import-andi-ecp-timesheets/proposal.md) (completed 2026-12-21)
22. [Reconcile activity tickets before export](reconcile-activity-tickets/proposal.md) by splitting multi-ticket DSP activities
23. [Move tickets between activities in a working day](move-activity-tickets/proposal.md) by dragging or choosing a destination

### Causeway Wicket administration

- [Manage projects and tickets from a client in Wicket](../changes/archive/2026-12-26-manage-client-catalogue-in-wicket/proposal.md) on `backend` (completed 2026-12-26).
  - Move **Delete Ticket** from **Other** into the **Tickets** section of **Clients, Projects & Tickets**.
  - List, create and delete projects directly on the client page.
  - List, create and delete tickets directly on the client page.
  - Show **Code** in the **Identity** fieldset on both Client and Project.

### Android and web synchronisation

- **24a** [Align Android catalogue rules with Causeway](../changes/archive/2026-12-21-align-android-catalogue/proposal.md) (completed 2026-12-21)
  - **Before 24b** [Refine Android project and ticket editing](../changes/archive/2026-12-21-refine-android-catalogue/proposal.md) (completed 2026-12-21) with descriptions, a colour wheel, client tickets, long-press editing and About
- **24b** [Track pending edits and show the count](../changes/archive/2026-12-21-track-pending-edits/proposal.md) (completed 2026-12-21)
  - **Before 24c** [Set a default ticket prefix per client](../changes/archive/2026-12-21-default-client-ticket-prefix/proposal.md) (completed 2026-12-21) on Android and the web, with a hint beneath the ticket field
  - **Before 24c** [Double-tap a palette project to edit it](../changes/archive/2026-12-21-double-tap-project-edit/proposal.md) (completed 2026-12-21) on Android, replacing the long press
- **24c.1** [Align the four timesheet domain models](../changes/archive/2026-12-21-align-timesheet-domain-models/proposal.md) on `main` (completed 2026-12-21)
- **Before 24c.2** [Explore a typed GraphQL week and generated Kotlin models](../changes/archive/2026-12-22-explore-typed-graphql-week/proposal.md) on `backend` (completed 2026-12-22)
- **24c.2** [Expose the typed Causeway week and export its schema](../changes/archive/2026-12-22-align-causeway-timesheet-domain/proposal.md) on `backend` (completed 2026-12-22)
- **24c.3** [Generate shared Kotlin read models with Apollo](../changes/archive/2026-12-22-introduce-shared-kotlin-dtos/proposal.md) on `main` (completed 2026-12-22)
- **24c.4** [Adopt generated read models in Compose Web](../changes/archive/2026-12-22-adopt-shared-dtos-in-web/proposal.md) on `backend` (completed 2026-12-22)
- **24c.5** [Align Android storage and editing with the contract](../changes/archive/2026-12-22-align-android-timesheet-domain/proposal.md) on `main` (completed 2026-12-22)
- **24c.5a** [Simplify timesheet identity and ticket capture](../changes/archive/2026-12-23-simplify-timesheet-identity/proposal.md) on `backend` (completed 2026-12-23)
- **24c.5b** [Manage projects and tickets from the Android client page](../changes/archive/2026-12-23-manage-projects-and-tickets-from-client/proposal.md) on `main` (completed 2026-12-23)
  - Use project codes without separate names.
  - List active projects and provide **Add project** on the client page.
  - Move tickets from the project page to the client page, showing the ten most recently used with **View all**.
- **24c.6** [Introduce owner-scoped mobile authentication](../changes/archive/2026-12-23-introduce-mobile-authentication/proposal.md) on `backend` (completed 2026-12-23)
- **24c.6a** [Make all clients available to authenticated mobile reads by default](../changes/archive/2026-12-23-simplify-mobile-access/proposal.md) on `backend` (completed 2026-12-23)
- **24c.7a** [Check the Android connection to the backend](../changes/archive/2026-12-23-connect-android-to-backend/proposal.md) (completed 2026-12-23)
- **24c.7b** [Preview a read-only server week on Android](../changes/archive/2026-12-24-preview-android-server-week/proposal.md) (completed 2026-12-24)
- **24c.7c** [Define owner time rules, activity origin and overlap reporting](../changes/archive/2026-12-24-define-activity-recording-rules/proposal.md) (completed 2026-12-24)
- **24c.7d** [Display and correct overlaps on Android](../changes/archive/2026-12-24-show-android-overlaps/proposal.md) (completed 2026-12-24)
- **24c.7e** [Display and correct overlaps in the web editor](../changes/archive/2026-12-26-show-web-overlaps/proposal.md) (archived, both editors must pass the 24d.2b rehearsal before uploads)
- **24d.1** [Establish a clean baseline and replicate the full catalogue](sync-android-edits/proposal.md#24d1-baseline-and-catalogue)
  - **24d.1a** [Require first-launch setup and save the catalogue baseline](../changes/archive/2026-12-24-bootstrap-android-catalogue/proposal.md) (completed 2026-12-24)
  - **24d.1b** [Refresh the full catalogue manually while preserving offline edits](../changes/archive/2026-12-24-refresh-android-catalogue/proposal.md) (completed 2026-12-24)
  - **24d.1c** [Define authenticated catalogue writes and dataset identity](../changes/archive/2026-12-24-enable-mobile-catalogue-writes/proposal.md) (completed 2026-12-24)
  - **24d.1d** [Synchronise catalogue edits in both directions and verify convergence](sync-android-edits/proposal.md#24d1d-bidirectional-catalogue-sync) on `frontend` with shared reconciliation rules
    - **24d.1d.1** [Associate Android with the catalogue dataset](sync-android-edits/proposal.md#24d1d1-identity-and-association)
    - **24d.1d.2** [Preview three-way catalogue reconciliation](sync-android-edits/proposal.md#24d1d2-read-only-comparison)
    - **24d.1d.3** [Deliver catalogue commands and track receipts](sync-android-edits/proposal.md#24d1d3-durable-delivery)
    - **24d.1d.4** [Merge edits and resolve deletions and conflicts](sync-android-edits/proposal.md#24d1d4-bidirectional-reconciliation)
    - **24d.1d.5** [Complete manual sync and verify recovery and convergence](sync-android-edits/proposal.md#24d1d5-sync-experience-and-recovery)
- **24d.2a** [Activity replication and shared comparison](../changes/archive/2026-12-24-sync-timesheet-activities/proposal.md) (archived on backend)
- **24d.2b** [Android activity sync and end-to-end acceptance](sync-android-activities/proposal.md) on `frontend` after 24d.1d.5
- **24e** [Run background sync and recover interrupted work](resolve-sync-conflicts/proposal.md)

### Client reporting in the backend web app only

25. [Download an Excel PivotChart for ECP](export-ecp-pivot-chart/proposal.md)
26. [Generate a timesheet approval email cover note for DSP](draft-dsp-approval-note/proposal.md)

### Deployment on the Ubuntu Mac mini

- **Before the first real booking or import** [Introduce Flyway migrations](../changes/archive/2026-12-24-introduce-flyway-migrations/proposal.md) on `backend` (completed 2026-12-24).
- Use [private Tailscale access](../changes/archive/2026-12-23-introduce-mobile-authentication/proposal.md) and the [deployment runbook](../../backend/runbook-backend-deploy.md).
- [Replace H2 with PostgreSQL](../changes/archive/2026-12-24-migrate-backend-to-postgresql/proposal.md) for the mini (implementation completed 2026-12-24).
  Discard the H2 fixtures, seed reference data on startup and rehearse PostgreSQL backup and recovery before real use.
- [Schedule regular backups with crontab](schedule-timesheet-backups/proposal.md) and report missed or failed runs.
- [Copy verified backups to Google Drive with rclone](back-up-timesheets-to-google-drive/proposal.md) and test off-site recovery.
- **Automate deployments with CI/CD.**
  Build and test the web and backend together, publish a versioned artifact and rehearse migration, secret injection, smoke checks and rollback on staging before promoting to the mini.

## E. Test standalone voice

27. [Test live voice independently](explore-live-voice-session/proposal.md) (deferred)

## F. Reconstruct a day by voice

28. [Review estimates on the timeline](introduce-proposed-allocations/proposal.md)
29. [Share timesheet operations with voice](expose-timesheet-tools/proposal.md)
30. [Reconstruct yesterday in conversation](reconstruct-day-by-voice/proposal.md)

## G. Refine hands-free conversations and recovery

31. [Continue a conversation on a walk](support-hands-free-conversations/proposal.md)
32. [Recover interrupted reconstructions](refine-conversational-recovery/proposal.md)

## Previous activity numbers

After the typed GraphQL trial, the combined Causeway and Web stage split into schema export (24c.2) and Web adoption (24c.4).
Shared Kotlin generation moved from 24c.2 to 24c.3 so it can use the exported schema.
Android alignment, authentication and preview moved from 24c.4–24c.6 to 24c.5–24c.7 respectively.

Use this table to match archived proposals, discussions and commits to the current roadmap.
The first renumbering moved voice work to the end.
The second gave the inserted activities consecutive numbers without changing their order.
The third revision removed the former Activity 13 (previously 9b) because Activity 7 already covers project deactivation.
It also gave the lettered backend activities consecutive numbers.
The fourth revision split Activity 19 into separate imports for Seb and Andi and moved each later activity down one place.
The latest revision inserted client invoicing periods at Activity 20 and moved each subsequent activity down one place, including all five Android sync stages.
A dash means the activity had not yet been added.

| Original | After voice deferral | Before backend renumbering | Before import split | Before invoicing periods | Current | Activity |
| ---: | ---: | ---: | ---: | ---: | ---: | --- |
| 1 | 1 | 1 | 1 | 1 | 1 | Establish the emulator feedback loop |
| 2 | 2 | 2 | 2 | 2 | 2 | Display a sample working day |
| 3 | 3 | 3 | 3 | 3 | 3 | Edit allocations directly |
| 3a | 4 | 4 | 4 | 4 | 4 | Zoom the daily timeline |
| 4 | 5 | 5 | 5 | 5 | 5 | Speed up retrospective corrections |
| 6 | 6 | 6 | 6 | 6 | 6 | Save and navigate days offline |
| 7 | 7 | 7 | 7 | 7 | 7 | Manage the project palette |
| 8 | 8 | 8 | 8 | 8 | 8 | Review monthly totals by client and project |
| — | 8a | 9 | 9 | 9 | 9 | Maintain clients separately and require a client for every project |
| 14 | 9 | 10 | 10 | 10 | 10 | Refine touch and accessibility |
| — | 9.1 | 11 | 11 | 11 | 11 | Simplify the Android palette and activity editor |
| — | 9a | 12 | 12 | 12 | 12 | Tag activities with ticket numbers |
| 15 | 10 | 14 | 13 | 13 | 13 | Agree how mobile and web edits merge |
| 16 | 11 | 15 | 14 | 14 | 14 | Prepare the monorepo for Apache Causeway |
| — | — | 15a | 15 | 15 | 15 | Scaffold the Compose weekly preview |
| — | — | 15b | 16 | 16 | 16 | Establish the timesheet domain in Causeway |
| — | — | 15c | 17 | 17 | 17 | Refine owner booking rules |
| 17 | 12 | 16 | 18 | 18 | 18 | Edit the timesheet on the web |
| — | — | 16a | 19 | 19 | 19 | Import Seb's DSP spreadsheets |
| — | — | — | — | — | 20 | Introduce client invoicing periods |
| — | — | 16a | 19 | 20 | 21 | Import Andi's ECP timesheets |
| — | — | 16b | 20 | 21 | 22 | Reconcile activity tickets before export |
| — | — | 16c | 21 | 22 | 23 | Move tickets between activities in a working day |
| 18 | 13 | 17 | 22a–22e | 23a–23e | 24a–24e | Synchronize mobile and web edits |
| — | 13a | 17a | 23 | 24 | 25 | Download an Excel PivotChart for ECP |
| — | 13b | 17b | 24 | 25 | 26 | Generate a timesheet approval email cover note for DSP |
| 5 | 14 | 18 | 25 | 26 | 27 | Test live voice independently |
| 9 | 15 | 19 | 26 | 27 | 28 | Review estimates on the timeline |
| 10 | 16 | 20 | 27 | 28 | 29 | Share timesheet operations with voice |
| 11 | 17 | 21 | 28 | 29 | 30 | Reconstruct yesterday in conversation |
| 12 | 18 | 22 | 29 | 30 | 31 | Continue a conversation on a walk |
| 13 | 19 | 23 | 30 | 31 | 32 | Recover interrupted reconstructions |
