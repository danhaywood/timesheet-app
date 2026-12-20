# Activity 9 review — improve-timeline-ergonomics

Compared proposal baseline `0fb9301` with `3829f70` and local changes to timeline controls, tests, the Android guide, task list and manual pack.
The proposal starts at `ec3052b` and the first implementation commit is `363f8cd`.

## Regressions introduced by this change

No outstanding application regressions identified.
The original compressed chooser cutoff omitted 20 dp slots at 50% zoom.
The revised check at `android/app/src/main/java/com/danhaywood/timesheetapp/TimelineGestures.kt:267` uses the actual slot height and covers this case.

## Pre-existing defects

No independent pre-existing defects identified.

## Verification and open questions

### Resolved P2 — Explain a rejected editor save

The new conflict scenario at `openspec/changes/improve-timeline-ergonomics/specs/daily-timeline/spec.md:307–309` requires an explanation when another edit occupies part of a proposed extension.
The original refresh message omitted the loss of the draft.
The revised `WorkingTimeline.kt:206` records the conflict before replacing the day and `WorkingDayControls.kt:65` explains that the edit was not saved and asks the user to reopen it.
`WorkingTimelineTest.kt:149` checks the conflict flag.

### Checks

Strict validation of the change and `git diff --check 0fb9301` passed.
Traced the editor, catalogue rebinding, deletion, history publication, storage retry and compressed selection against the proposal and prior specifications.
The editor tests exercise endpoint buttons and ECP text measurement.
The revised editor tests also cover slider interaction and cancellation.
Device runs, spoken TalkBack feedback and physical Pixel measurements were outside this independent source review.

## Implementation follow-up

The final commits include the conflict explanation in `812f503` and the compressed chooser correction in `254672c`.
The latter also includes a subsequent header sizing adjustment verified on the emulator at twice the default font scale.
