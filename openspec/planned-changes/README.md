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
- Keep Dan's timed activities on a non-overlapping 15-minute grid.
  Short breaks may remain blank.
  Longer chores can be recorded as Domestic.
- Keep Seb's DSP bookings in half-hour increments without inventing time slots.
- Preserve Andi's ECP start and end times to the minute and round only reporting totals to 0.01 h.
- Archive a project by marking it inactive in [Projects](../specs/project-management/spec.md).
  This hides it from the palette while retaining recorded time and ticket links.
  Individual activities have no archive status in the sync contract.
  Before enabling sync, remove the independent activity archive action and flag from Causeway and update the [backend requirements](../specs/timesheet-domain/spec.md).
- Scope tickets to clients and defer DSP work item completeness checks until export.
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
19. [Import Seb's DSP and Andi's ECP spreadsheets](import-subcontractor-timesheets/proposal.md)
20. [Reconcile activity tickets before export](reconcile-activity-tickets/proposal.md) for Dan's DSP work with numeric edits and a slider
21. [Move tickets between activities in a working day](move-activity-tickets/proposal.md) by dragging or choosing a destination

### Android and web synchronisation

- **22a** [Align Android catalogue rules with Causeway](../changes/archive/2026-12-21-align-android-catalogue/proposal.md) (completed 2026-12-21)
  - **Before 22b** [Refine Android project and ticket editing](../changes/archive/2026-12-21-refine-android-catalogue/proposal.md) (completed 2026-12-21) with descriptions, a colour wheel, client tickets, long-press editing and About
- **22b** [Track pending edits and show the count](track-pending-edits/proposal.md)
- **22c** [Connect Android and download a read-only week](connect-android-read-only/proposal.md)
- **22d** [Upload edits and synchronise incremental changes](sync-android-edits/proposal.md)
- **22e** [Resolve conflicts and synchronise in the background](resolve-sync-conflicts/proposal.md)

### Client reporting in the backend web app only

23. [Download an Excel PivotChart for ECP](export-ecp-pivot-chart/proposal.md)
24. [Generate a timesheet approval email cover note for DSP](draft-dsp-approval-note/proposal.md)

### Deployment work before opening the VPS to users

- **Choose production storage.**
  PostgreSQL is the likely choice.
  Test migrations from the initial database, backup and restore, and preservation of booking and receipt identities.
- **Decide how to protect the backend.**
  Compare the existing server session with OAuth 2.0 and OpenID Connect for browser and mobile access.
  Decide whether JWTs are needed or whether a simpler session or opaque token fits, including logout, expiry and owner restrictions.
- **Automate deployments with CI/CD.**
  Build and test the web and backend together, publish a versioned artifact and rehearse migration, secret injection, smoke checks and rollback on staging before promoting to the VPS.

## E. Test standalone voice

25. [Test live voice independently](explore-live-voice-session/proposal.md) (deferred)

## F. Reconstruct a day by voice

26. [Review estimates on the timeline](introduce-proposed-allocations/proposal.md)
27. [Share timesheet operations with voice](expose-timesheet-tools/proposal.md)
28. [Reconstruct yesterday in conversation](reconstruct-day-by-voice/proposal.md)

## G. Refine hands-free conversations and recovery

29. [Continue a conversation on a walk](support-hands-free-conversations/proposal.md)
30. [Recover interrupted reconstructions](refine-conversational-recovery/proposal.md)

## Previous activity numbers

Use this table to match archived proposals, discussions and commits to the current roadmap.
The first renumbering moved voice work to the end.
The second gave the inserted activities consecutive numbers without changing their order.
The earlier renumbering removed the former Activity 13 (previously 9b) because Activity 7 already covers project deactivation.
It also gave the lettered backend activities consecutive numbers.
Activity 22 now spans five Android changes, 22a–22e, leaving 23–30 unchanged.
A dash means the activity had not yet been added.

| Original | After voice deferral | Before this revision | Current | Activity |
| ---: | ---: | ---: | ---: | --- |
| 1 | 1 | 1 | 1 | Establish the emulator feedback loop |
| 2 | 2 | 2 | 2 | Display a sample working day |
| 3 | 3 | 3 | 3 | Edit allocations directly |
| 3a | 4 | 4 | 4 | Zoom the daily timeline |
| 4 | 5 | 5 | 5 | Speed up retrospective corrections |
| 6 | 6 | 6 | 6 | Save and navigate days offline |
| 7 | 7 | 7 | 7 | Manage the project palette |
| 8 | 8 | 8 | 8 | Review monthly totals by client and project |
| — | 8a | 9 | 9 | Maintain clients separately and require a client for every project |
| 14 | 9 | 10 | 10 | Refine touch and accessibility |
| — | 9.1 | 11 | 11 | Simplify the Android palette and activity editor |
| — | 9a | 12 | 12 | Tag activities with ticket numbers |
| 15 | 10 | 14 | 13 | Agree how mobile and web edits merge |
| 16 | 11 | 15 | 14 | Prepare the monorepo for Apache Causeway |
| — | — | 15a | 15 | Scaffold the Compose weekly preview |
| — | — | 15b | 16 | Establish the timesheet domain in Causeway |
| — | — | 15c | 17 | Refine owner booking rules |
| 17 | 12 | 16 | 18 | Edit the timesheet on the web |
| — | — | 16a | 19 | Import Seb's DSP and Andi's ECP spreadsheets |
| — | — | 16b | 20 | Reconcile activity tickets before export |
| — | — | 16c | 21 | Move tickets between activities in a working day |
| 18 | 13 | 17 | 22a–22e | Synchronize mobile and web edits |
| — | 13a | 17a | 23 | Download an Excel PivotChart for ECP |
| — | 13b | 17b | 24 | Generate a timesheet approval email cover note for DSP |
| 5 | 14 | 18 | 25 | Test live voice independently |
| 9 | 15 | 19 | 26 | Review estimates on the timeline |
| 10 | 16 | 20 | 27 | Share timesheet operations with voice |
| 11 | 17 | 21 | 28 | Reconstruct yesterday in conversation |
| 12 | 18 | 22 | 29 | Continue a conversation on a walk |
| 13 | 19 | 23 | 30 | Recover interrupted reconstructions |
