## MODIFIED Requirements

### Requirement: Preview and validate time edits
Drag creation, moves, independent resizes and shared boundary changes SHALL preview the candidate times before release and commit only valid placements on release.
Each allocation SHALL start and end on quarter-hour boundaries within 05:00–24:00 and last at least 15 minutes.
Allocations MAY share an endpoint and retain existing intersections.
Every manual change SHALL preserve or decrease the intersection duration of each unordered pair of UUIDs across the whole day, counting missing pairs as zero.
The same rule SHALL govern previews and saves for creation, selection, movement, independent resizing, shared boundaries and editor changes.
Free slots and bounded gaps SHALL account for the union of work in all lanes and protected early work.
An invalid candidate SHALL show a reason and leave all committed entries unchanged on release.

#### Scenario: Preview a snapped endpoint
- **WHEN** the user drags the end of the 09:00 meeting closer to 10:15 than to 10:00
- **THEN** the preview shows 09:00–10:15 while the committed end remains 10:00
- **AND** release commits 10:15 without changing Admin

#### Scenario: Reject an overlapping resize
- **WHEN** the user tries to extend a new Alpha entry from 12:15–12:30 to 12:45 while Domestic starts at 12:30
- **THEN** the conflict is identified and both entries retain their original times

#### Scenario: Reject occupied destinations
- **WHEN** the user drops a new project or moves Admin into the 09:00–10:00 meeting
- **THEN** the app reports the overlap and preserves the complete day including Admin

#### Scenario: Reject a collapsed or out-of-day interval
- **WHEN** a resize would reduce Admin to zero duration or a move would put an endpoint outside the displayed day
- **THEN** the app indicates the violated limit and retains the previous interval

#### Scenario: Abandon a drag
- **WHEN** a gesture is cancelled or released outside the timeline lane
- **THEN** the preview disappears without creating, deleting or changing any entry

#### Scenario: Correct in stages

- **WHEN** a user edits notes on an activity overlapping another by 30 minutes, then shortens the overlap to 15 minutes and finally removes it
- **THEN** each change can be saved and the warning clears only once the clash is gone
- **AND** deleting either affected booking also resolves that pair

#### Scenario: Reject a transferred clash

- **WHEN** moving an activity eliminates 30 minutes of overlap but creates 15 minutes with another UUID
- **THEN** preview explains the new conflict and release leaves the day unchanged

#### Scenario: Check both sides of a boundary

- **WHEN** A ends and B starts at 11:00 and C spans 11:00–11:15 alongside B
- **THEN** the shared control identifies the intended pair before applying any change
- **AND** moving the A and B boundary to 11:15 fails atomically because A would intersect C

#### Scenario: Find real empty space

- **WHEN** a 09:00–12:00 booking contains 10:00–11:00 and the next booking starts at 13:00
- **THEN** 11:15 is occupied for creation and range assignment
- **AND** Fill gap at 12:15 offers exactly 12:00–13:00

### Requirement: Adjust allocation endpoints in the editor

The editor SHALL provide a two-handle slider with live start, end and duration and independent labelled quarter-hour controls for both endpoints usable with TalkBack.
The lower limit SHALL be the latest end at or before the original start or, if absent, two hours before the original start.
The upper limit SHALL be the earliest start at or after the original end or, if absent, two hours after the original end.
Limits SHALL remain fixed during the edit and clamp to 05:00–24:00.
Each endpoint SHALL snap to 15 minutes, leave at least 15 minutes between endpoints and allow touching a neighbour without modifying it.
The editor SHALL retain the draft across activity recreation and recheck conflicts on save.

#### Scenario: Correct several fields together
- **WHEN** the user opens 10:00–11:00 between 09:30 and 12:00, adjusts it to 09:45–11:30 and changes the note and project
- **THEN** the slider still spans 09:30–12:00 and reports 1h 45m before saving
- **AND** saving changes only this entry and one Undo restores all four original fields

#### Scenario: Apply each fallback independently
- **WHEN** the user opens 10:00–11:00 without neighbours
- **THEN** the limits are 08:00 and 13:00
- **AND** with only a previous end at 09:30 they are 09:30 and 13:00
- **AND** with only a next start at 12:00 they are 08:00 and 12:00

#### Scenario: Respect day boundaries and prevent crossing
- **WHEN** an isolated 05:15–23:45 entry is opened
- **THEN** the outer limits are 05:00 and 24:00 and both endpoints can reach them
- **AND** moving either endpoint towards the other stops one quarter-hour away

#### Scenario: Keep fixed times accessible
- **WHEN** the user opens 10:15–10:30 between touching neighbours
- **THEN** both times and the 15-minute duration are announced, time adjustment is unavailable and the project and notes remain editable

#### Scenario: Use exact controls and preserve a draft
- **WHEN** the user moves the start earlier by one quarter-hour using TalkBack and recreates the activity
- **THEN** the original limits, adjusted start and unchanged end remain in the draft with the updated duration

#### Scenario: Detect a new conflict
- **WHEN** another committed edit occupies part of a proposed extension before Save
- **THEN** the app explains the conflict, preserves the newer work and offers a refreshed view without applying any draft field

#### Scenario: Edit inside an existing clash

- **WHEN** a 10:00–11:00 booking overlaps 09:00–10:30
- **THEN** the original 10:00 start remains available and a change to 10:15 can be saved
- **AND** changing the start to 09:45 cannot be committed

## ADDED Requirements

### Requirement: Place concurrent bookings in stable lanes

Both sources SHALL group timed activities by connected positive intersections on the complete date.
Each activity SHALL retain its lane and true time span throughout the group, independent of zoom, scrolling and input order.
The main lane SHALL take compatible ANDROID bookings first, then other origins, with earlier start and then ascending UUID breaking ties within each tier.
Remaining activities SHALL reuse the first free secondary lane in start and UUID order.
Isolated activities SHALL occupy full width.
Local SHALL retain the project palette and render secondary activities as narrow project-coloured bars alongside the main card.

#### Scenario: Prefer capture origin after correction

- **WHEN** WEB spans 09:00–10:30 and an ANDROID booking corrected on the web spans 10:00–11:00
- **THEN** the Android booking occupies the main lane and the WEB bar spans the entire 90 minutes
- **AND** reloading in reverse order or zooming into 09:30 preserves both lanes

#### Scenario: Reuse a secondary lane

- **WHEN** an ANDROID booking contains two touching shorter WEB bookings followed by an isolated IMPORT booking starting at the Android end
- **THEN** the shorter bookings share one secondary lane and the isolated booking is full width

#### Scenario: Distinguish three simultaneous bookings

- **WHEN** two ANDROID bookings and one WEB booking have identical times
- **THEN** the lower Android UUID takes the main lane and both other activities remain separately visible
- **AND** an earlier Android start takes priority over UUID when the starts differ

### Requirement: Reach each affected activity

Local SHALL mark overlaps with a non-colour visual and spoken indication distinct from pending work.
Selection SHALL provide at least 48 dp touch targets and offer an accessible chooser when several targets match.
An accessible list SHALL expose every affected booking even at minimum zoom.
The app SHALL open the chosen editable UUID in the existing editor and preserve all other bookings.

#### Scenario: Resolve an ambiguous touch

- **WHEN** a tap near a narrow bar could select two bookings with the same project and times
- **THEN** the chooser gives each a distinguishable label with full times, project code and origin
- **AND** TalkBack can select the secondary activity without starting a drag or opening the main activity
- **AND** dismissing the chooser changes neither work nor history
