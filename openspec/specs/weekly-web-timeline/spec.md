# Weekly web timeline

## Purpose

Let an authorised operator view and edit a week of activities, times and ticket links alongside Wicket.
Show a read-only sample week in a standalone desktop browser so users can compare daily activities and project totals without a backend.
## Requirements
### Requirement: Independent browser preview
The web project SHALL launch from Gradle and provide an IntelliJ run configuration for the same preview without an Android device or running backend.

#### Scenario: Start locally
- **WHEN** the developer starts the documented browser task with the backend stopped
- **THEN** the browser displays the sample timesheet without requesting credentials

### Requirement: Compare seven days
The preview SHALL show Monday through Sunday, a shared time axis, an identifiable project palette and in-memory activities with daily and weekly durations.

#### Scenario: Inspect the sample
- **WHEN** the preview opens
- **THEN** it displays the browser's current local week with today distinguished
- **AND** each activity shows its project and aligns with its start and end times
- **AND** the displayed durations count each interval once and empty days contribute zero

### Requirement: Navigate weeks
The preview SHALL provide previous week, next week and Today controls using calendar dates.

#### Scenario: Leave and return
- **WHEN** the user moves forward a week
- **THEN** all seven dates advance seven days and the sample activities disappear
- **WHEN** the user goes back one week
- **THEN** the original activities and totals return
- **WHEN** the user navigates to an earlier week and selects Today
- **THEN** the current local week is displayed again

### Requirement: Connected weekly view
The connected editor SHALL show an authorised owner's Monday–Sunday week with navigation, refresh, project colours and daily, weekly and project totals calculated from exact durations.
It SHALL distinguish unscheduled work from timed work and keep all intervals accessible.
The standalone preview SHALL remain independent.

#### Scenario: Browse the demo data
- **WHEN** the operator opens the week of 14 December 2026 and switches between Dan, Seb and Andi
- **THEN** Dan shows 09:00–09:45, Seb shows 1.50 h without an invented interval and Andi shows 05:55–09:30
- **AND** each owner sees only their own entries and each activity counts once regardless of ticket count

#### Scenario: Preserve exact totals and historical projects
- **WHEN** Andi has 88, 81, 52 and 28 minutes on the same day for a project later deactivated
- **THEN** the day, week and project show 249 minutes or 4.15 h when these are the only entries
- **AND** the project remains identifiable on the entries and unavailable for new bookings

#### Scenario: Navigate safely
- **WHEN** an earlier week's response arrives after the operator has changed week or owner
- **THEN** it cannot replace the current selection
- **AND** a failed load offers retry without displaying sample data or a misleading empty week

### Requirement: Edit a working day
The operator SHALL be able to create, correct and delete bookings, adjust adjacent timed entries and cancel drafts using keyboard-accessible controls.
The editor SHALL respect each owner's precision and preserve unsaved input on errors.

#### Scenario: Round trip through both views
- **WHEN** the operator creates a project and activity in Wicket and refreshes Compose
- **THEN** the project and activity are visible
- **AND** changing notes and saving in Compose updates the same activity on Wicket refresh without changing its exact duration

#### Scenario: Book an empty day
- **WHEN** the operator records Dan's 23:45–24:00 activity on an empty date
- **THEN** the quarter hour appears on that date and survives reload
- **AND** cancelling a correction leaves it intact while confirming deletion removes it from both views and totals

#### Scenario: Respect owner inputs
- **WHEN** the operator creates Seb's unscheduled 1.50 h booking and attempts to correct it to 1.25 h
- **THEN** the form shows the half-hour rule and retains the attempted input while the saved booking stays at 1.50 h
- **AND** Andi's 05:55–09:30 booking can be edited with both endpoints preserved to the minute

#### Scenario: Resolve overlapping edits
- **WHEN** another session saves 10:00–11:00 while the operator drafts 10:30–11:30 for the same owner
- **THEN** the editor shows both intervals and retains the draft for correction or explicit discard
- **AND** submitting 11:00–11:30 against refreshed data succeeds

### Requirement: Client ticket capture
The editor SHALL offer tickets from all projects of the activity's client, allow new globally unique ticket numbers, explicit removal and incomplete DSP capture, and show DSP readiness only for exactly one number.

#### Scenario: Share a ticket across projects
- **WHEN** the operator selects a DSP ticket used on TDA1 for a TDA2 booking and adds a new DSP number
- **THEN** both numbers persist after reload and ECP tickets are excluded
- **AND** the editor flags multiple tickets without blocking the save or duplicating time

#### Scenario: Remove the last ticket
- **WHEN** the operator explicitly clears all links from a DSP activity
- **THEN** its time remains and the editor shows the missing work item

### Requirement: Validated connected reads

The connected editor SHALL obtain owner choices independently and display only a complete shared Apollo week for the current request.
It SHALL preserve owner placement policy, creation origin and every distinct overlapping booking.

#### Scenario: Select a week

- **WHEN** the editor opens with an authorised preference or the operator switches owners
- **THEN** it loads the chosen owner's Monday through Sunday including duration-only work where permitted and empty dates
- **AND** an empty owner list clears private data and prevents a weekly request

#### Scenario: Reject unusable results

- **WHEN** a reply contains GraphQL errors, omits a selected field or differs from the requested owner or Monday
- **THEN** the editor offers retry without publishing any part of that result
- **AND** a delayed discovery or week reply cannot override a later selection

#### Scenario: Preserve an exact revision

- **WHEN** a valid response contains day revision 9007199254740993
- **THEN** the draft and encoded Save retain that exact integer

#### Scenario: Read coincident activities

- **WHEN** an authorised week contains two valid activities with identical intervals and different UUIDs
- **THEN** the editor retains both identities and origins in its day model with the requested owner policy

### Requirement: Connected editing intent

The editor SHALL retain original comparison data and use explicit commands and results for corrections, transfers, retries and conflict resolution, identifying membership by number and activity revision.

#### Scenario: Correct a project or transfer a link

- **WHEN** the operator selects a replacement project or explicitly moves a link to another activity on the same day
- **THEN** the editor submits one command with affected original dependencies including both activity revisions for transfers and reloads both affected views after acceptance
- **AND** a rejected change retains the draft for correction

#### Scenario: Retry and resolve

- **WHEN** a save reply is lost or incomplete
- **THEN** retry resends the identical command and operation UUID
- **AND** a conflict shows base, attempted and current values and preserves the draft until discard or correction against refreshed data with a new UUID

### Requirement: Independently accessible overlapping bookings

The connected editor SHALL display intersecting timed bookings in separate lanes with stable positions for the same inputs, respecting half-open intervals and the owner’s placement policy.
It SHALL provide independent keyboard and pointer access to each booking, including its UUID, creation origin, exact timing, project and warnings.

#### Scenario: Select identical and short entries

- **WHEN** Andi has two different one-minute bookings with identical times, project and notes and a longer booking spanning both
- **THEN** each has its own visible position and distinguishable list item even at enlarged text sizes
- **AND** selecting each by keyboard or pointer opens the corresponding UUID and returning from the editor preserves keyboard access

#### Scenario: Reuse space without inventing time

- **WHEN** an entry ends exactly as another starts and no other interval intersects either
- **THEN** both can occupy the same lane without warnings
- **AND** switching to Seb shows duration-only entries without time placement, boundary actions or inherited warnings

### Requirement: Provisional web reporting feedback

The connected editor SHALL identify affected bookings and intervals across the complete saved owner day, including excluded work, before project selection.
It SHALL distinguish booked time, distinct timed coverage and excess time and keep ticket readiness separate from clash and save feedback.
It SHALL preserve exact daily, weekly and project totals and refresh warnings from confirmed data.

#### Scenario: Inspect a cross-client clash

- **WHEN** Dan has DSP 10:00–11:00 without a required ticket and ECP 10:30–11:30
- **THEN** both identify 10:30–11:00 as overlapping and the provisional day shows 120 booked, 90 distinct and 30 excess minutes
- **AND** the warning explains why affected work cannot be finalised and DSP also shows its ticket issue

#### Scenario: Avoid double-counting triple intersections

- **WHEN** three distinct entries occupy the same hour
- **THEN** the editor flags all three and shows 180 booked, 60 distinct and 120 excess minutes

#### Scenario: Keep independent reporting issues

- **WHEN** the operator saves the ECP move to 11:00–12:00 and reloads
- **THEN** both entries retain their UUIDs and origins, excess falls to zero and the DSP ticket warning remains
- **AND** two duration-only hours on another owner's day contribute two booked hours and zero timed coverage or excess

### Requirement: Safe corrections on overlapping days

The editor SHALL allow otherwise valid edits that preserve or reduce the intersection duration of every UUID pair.
It SHALL prevent new or increased pairwise clashes, retain invalid drafts with actionable feedback and preserve existing Save and conflict safeguards.
A boundary move SHALL require a unique ending and starting pair at the chosen instant and commit both sides together.

#### Scenario: Reduce an overlap in stages

- **WHEN** Dan corrects notes on the ANDROID booking and moves the WEB booking from 10:30–11:30 to 10:45–11:45 and then 11:00–12:00
- **THEN** each save succeeds with 30, 15 and zero excess minutes respectively and preserves identities, origins and ticket membership

#### Scenario: Prevent a transferred clash

- **WHEN** moving the second booking to 11:00–12:00 would remove a 30-minute clash but introduce 15 minutes against a third booking starting at 11:45
- **THEN** the editor identifies the new intersection and keeps the draft without modifying saved entries or totals

#### Scenario: Resolve a boundary safely

- **WHEN** two bookings end at the same instant a third begins
- **THEN** the ambiguous boundary action is unavailable and individual corrections remain accessible
- **AND** for a unique pair a valid move saves both sides in one revision while a rejected or stale conflicting move saves neither

#### Scenario: Delete one of two clashing bookings

- **WHEN** the operator confirms deletion of one booking and the server accepts
- **THEN** only that UUID disappears and the surviving activity and totals reflect the corrected day
