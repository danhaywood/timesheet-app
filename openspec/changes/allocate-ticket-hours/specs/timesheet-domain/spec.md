## ADDED Requirements

### Requirement: Assisted ticket allocation
The backend SHALL offer an authenticated Wicket action to replace the amounts on all linked tickets with equal shares of the booked hours in whole owner increments.
It SHALL distribute remaining increments one per ticket in ascending case-sensitive textual ticket-number order.
The action SHALL apply atomically with working-day version protection and preserve the booking, its placement, links and totals.

#### Scenario: Assign a sole ticket explicitly
- **WHEN** an operator links one DSP ticket without an amount to a 1.25 h activity
- **THEN** its amount remains blank until the operator requests allocation
- **AND** that request assigns 1.25 h and makes the activity ready for export

#### Scenario: Split a timed quarter-hour booking
- **WHEN** Dan's 09:00–10:00 activity is split across tickets linked in order 3, 2, 10
- **THEN** ticket 10 receives 0.50 h and tickets 2 and 3 receive 0.25 h each
- **AND** repeating the split after reload gives identical amounts and leaves the time range and day total unchanged

#### Scenario: Split a duration-only booking
- **WHEN** Seb's 1.00 h activity is split across A, B and C
- **THEN** A receives 0.34 h and B and C receive 0.33 h each without adding a start time

#### Scenario: Concurrent correction
- **WHEN** a split attempts to commit against a day whose version another transaction has advanced
- **THEN** the stale split fails without persisting any of its shares or overwriting the other edit

### Requirement: Allocation safeguards
The backend SHALL disable and reject assisted allocation without links or with fewer increments than links, explaining the reason and preserving the draft.
It SHALL permit manual entry of positive whole owner increments and clearing individual amounts without unlinking.
Booking corrections and link changes SHALL preserve amounts on surviving links and refresh DSP export readiness without automatic redistribution.

#### Scenario: No tickets
- **WHEN** an activity has no linked tickets
- **THEN** allocation is unavailable until a ticket is linked and an untagged ECP booking remains exportable

#### Scenario: Insufficient increments
- **WHEN** Dan books 0.50 h with three DSP tickets, one already allocated 0.25 h
- **THEN** allocation is disabled with a minimum of 0.75 h and a shortfall of 0.25 h
- **AND** a direct attempt leaves all three links and their amounts unchanged

#### Scenario: Adjust and clear
- **WHEN** an operator changes one of two equal shares of Dan's 1.00 h DSP booking to 0.25 h
- **THEN** the other remains 0.50 h and the booking shows underallocation
- **AND** clearing the first amount retains its link and flags a missing amount
- **AND** explicitly splitting again restores two 0.50 h shares and export readiness

#### Scenario: Preserve manual input
- **WHEN** an operator removes one of two 0.50 h shares from Dan's 1.00 h DSP booking by unlinking its ticket
- **THEN** the remaining ticket retains 0.50 h and the booking shows underallocation
- **AND** correcting the duration to 0.25 h preserves that share and shows overallocation
