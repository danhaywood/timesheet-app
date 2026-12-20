# Personal timesheet roadmap

Activity numbers are stable references.
Sections show the planned order of work.
Keep one active change per worktree.
When promoting a draft, expand its proposal, resolve the relevant questions and update this index.

Activity 16 follows activity 3 so Android development can continue here while activity 17 starts in a separate backend worktree.
Branch from the completed reorganisation before starting the next Android change.

Activities 1 through 4, including 3a, test whether reconstructing a day feels fast on a phone.
Voice work follows offline editing, accessibility and mobile–web synchronisation.
The voice experiment can inform later conversational changes when it resumes.

## Agreed constraints

- Use Kotlin, Compose and Material 3 on Android. Keep manual entry available offline and save completed edits locally once persistence lands.
- Preserve chronological placement in non-overlapping 15-minute increments. Short breaks may remain blank. Longer chores can be recorded as Domestic.
- Record precise, unambiguous voice statements immediately. Count estimates only after confirmation. Never invent work to fill a gap.
- Touch and voice share application operations. The model has no direct database access. Screen-on voice is enough initially.
- Use real work data only under terms excluding model training. Keep unrestricted provider credentials off the device.
- Develop the Causeway web application independently of Android.
  Agree the contract in activity 15 before implementing the synchronization endpoints in activity 17 and mobile synchronization in activity 18.

## Questions for exploration

- What does a representative day look like, and are descriptions, client hierarchies or billing categories needed?
- Should Domestic appear in working totals, a separate total or both?
- How should overnight work and time zone changes appear?
- Would suggested calendar anchors save enough time to justify calendar access?

Technology choices such as Room, WorkManager and Gemini Live remain candidates. Each demonstration describes a way to evaluate the proposal.

## A. Prove timeline interactions

1. [Establish the emulator feedback loop](../../docs/android-agent-workflow.md) (completed 2026-12-19)
2. [Display a sample working day](../changes/archive/2026-12-19-introduce-daily-timeline/proposal.md) (completed 2026-12-19)
3. [Edit allocations directly](../changes/archive/2026-12-19-enable-timeline-entry/proposal.md) (completed 2026-12-19)

**3a. [Zoom the daily timeline](../changes/archive/2026-12-20-zoom-daily-timeline/proposal.md)** (completed 2026-12-20)

4. [Speed up retrospective corrections](../changes/archive/2026-12-20-streamline-timeline-editing/proposal.md) (completed 2026-12-20)

## B. Use the app offline day to day

6. [Save the day offline](persist-timesheet-locally/proposal.md)
7. [Manage the project palette](manage-projects/proposal.md)
8. [Review previous days and totals](navigate-and-summarise-days/proposal.md)

## C. Refine touch and accessibility

14. [Refine touch and accessibility](improve-timeline-ergonomics/proposal.md)

## D. Connect to Apache Causeway

15. [Agree how mobile and web edits merge](define-timesheet-sync-contract/proposal.md)
16. [Prepare the monorepo for Apache Causeway](../changes/archive/2026-12-19-prepare-monorepo/proposal.md) (completed 2026-12-19)
17. [Edit the timesheet on the web](introduce-causeway-backend/proposal.md)
18. [Synchronize mobile and web edits](synchronise-timesheets/proposal.md)

## E. Test standalone voice

5. [Test live voice independently](explore-live-voice-session/proposal.md) (deferred)

## F. Reconstruct a day by voice

9. [Review estimates on the timeline](introduce-proposed-allocations/proposal.md)
10. [Share timesheet operations with voice](expose-timesheet-tools/proposal.md)
11. [Reconstruct yesterday in conversation](reconstruct-day-by-voice/proposal.md)

## G. Refine hands-free conversations and recovery

12. [Continue a conversation on a walk](support-hands-free-conversations/proposal.md)
13. [Recover interrupted reconstructions](refine-conversational-recovery/proposal.md)
