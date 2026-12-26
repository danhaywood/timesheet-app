## ADDED Requirements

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
