# Daily timeline

## Purpose

Show a sample working day so users can distinguish work, breaks and short allocations at two scales.

## Requirements

### Requirement: Display a scrollable sample day
The app SHALL open offline on a labelled sample day with a vertical quarter-hour grid, distinct hour marks and a single lane of read-only allocations.

#### Scenario: Launch without connectivity
- **WHEN** the user opens the app in airplane mode
- **THEN** the screen identifies Friday 18 December 2026 as sample data and initially shows the morning from 08:00
- **AND** each hour contains four equally spaced quarter-hour intervals

#### Scenario: Inspect the end of the day
- **WHEN** the user scrolls to the bottom
- **THEN** the final Alpha entry ends at 17:45 and the 18:00 boundary is visible
- **AND** scrolling back reveals the same morning allocations without changes

### Requirement: Preserve time placement and gaps
The timeline SHALL align each allocation with its start and end boundaries and leave unallocated intervals empty at both scales.

#### Scenario: Compare a meeting, a break and a short entry
- **WHEN** the morning is visible
- **THEN** the Alpha architecture meeting occupies four intervals from 09:00 to 10:00
- **AND** the interval from 10:00 to 10:15 contains no allocation
- **AND** Admin occupies exactly 10:15 to 10:30 and meets Beta at 10:30 without a gap or overlap

#### Scenario: Distinguish an explicit domestic activity from a break
- **WHEN** the user views midday
- **THEN** the grid remains empty from 12:15 to 12:30 and shows Domestic from 12:30 to 13:00

### Requirement: Identify projects and allocations
The screen SHALL keep a right-hand palette of six named projects with distinct colours visible as the timeline scrolls. Each allocation SHALL show its project name and matching colour and expose a separate semantics node with the project, start, end and any description.

#### Scenario: Identify work while scrolling
- **WHEN** the user scrolls from the morning meeting to the afternoon
- **THEN** Alpha, Beta, Gamma, Delta, Admin and Domestic remain in the same palette positions
- **AND** both Alpha entries use the same project name and colour as the palette

#### Scenario: Inspect a short allocation without relying on colour
- **WHEN** the Admin allocation is visible in either scale
- **THEN** its project name is legible inside its own interval
- **AND** a Compose test can identify the entry independently of the palette by Admin, 10:15, 10:30 and Email

### Requirement: Compare timeline scales
The user SHALL be able to switch between an initial compact Overview and a taller Detail scale without modifying sample data.

#### Scenario: Compare the same morning
- **WHEN** the user switches from Overview to Detail at the start of the day
- **THEN** each quarter-hour occupies more vertical space and the timeline still begins at 08:00
- **AND** switching back restores the compact spacing and the same allocation boundaries

#### Scenario: Change scale after scrolling
- **WHEN** the user changes scale partway through the day
- **THEN** the same quarter-hour remains at the top of the viewport unless the end of the day limits scrolling
- **AND** in that case the view stops at the end of the day
