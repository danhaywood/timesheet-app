# Independent review of show-web-overlaps

I compared baseline `e8931ca` with proposal `efc55ad`, the implementation reviewed as `e0b0a1b` plus local edits (now committed as `0a62420` and `22c3079`) and the checklist.

## Regressions introduced by this change

### P2 · Label short timeline markers for keyboard users — resolved

The first revision of `web/src/wasmJsMain/kotlin/Editor.kt:382–388` kept a clickable control for each activity but removed its text when the height is below 16 dp.
For two coincident one-minute bookings, each control contained only a spacer and had no accessible name.
The baseline at `web/src/wasmJsMain/kotlin/Editor.kt:321–327` composed project and time text even for short intervals.
The new Activities list supplies useful labels on separate controls.
I verified that the revised timeline and list share the explicit activity label at lines 64–69, 336 and 385.
Check two minute-long entries with matching project and notes and verify that each keyboard target has a distinct name and opens the intended UUID.

## Pre-existing defects

### P3 · Distinguish identical ticket destinations — resolved

The transfer menu and confirmation both used the label at `web/src/wasmJsMain/kotlin/Editor.kt:56–57` in the baseline.
Two eligible bookings sharing project, start and notes had identical labels, so someone moving a ticket could not tell which booking will receive it.
I verified that the revised label at lines 71–72 includes the day ordinal and both menu and confirmation use it at lines 556 and 473.

## Verification and open questions

I inspected the owner-day calculations, Android lane ordering, pairwise checks, backend boundary validation, Save paths, fixture and tests.
I ran `git diff --check e8931ca` and `openspec validate show-web-overlaps --strict` successfully.
I did not independently run builds, the browser or assistive technology.
The revised disposable fixture adds Andi’s two identical minute-long bookings and a spanning hour to Dan’s cross-client case.
The manual pack was still in progress when I reviewed the implementation.
No unresolved findings remain.
