## Context

Activity 3 uses a Boolean in DailyTimeline to select 20 or 48 dp per quarter-hour, subject to a minimum for text.
TimeAxis maps boundaries to rounded pixels and currently preserves the top slot when switching modes.
The same grid supports scrolling, taps, long presses, palette drops and resize handles.

## Goals / Non-Goals

Make a single slot easier to target while keeping nearby gaps and entries easy to review.
Keep one-handed controls available and preserve the current offline session.
Defer range selection, painting, undo, palette relocation, edge scrolling and saving preferences.

## Decisions

### Scale the vertical layout

Use a continuous factor with button stops at 50%, 100%, 150%, 200% and 300%.
Use the existing compact height including its text minimum as 50%, giving nominal heights of 20, 40, 60, 80 and 120 dp.
Start at 100% with 06:00 at the top.
The visible duration depends on screen size and font settings.
Keep the percentage control width stable and expose labelled zoom actions and a reset action on the percentage.
A graphics transform would also stretch labels and separate touch coordinates from the grid.
Instead, pass the same updated TimeAxis to layout, drawing, previews and hit testing.

### Anchor by time

At pinch start, take the midpoint of the two fingers relative to the grid viewport.
Convert scroll plus midpoint Y into a fractional slot using the surrounding rounded boundaries and accounting for the inset.
Keep that original fraction throughout the gesture to avoid cumulative rounding error.
For each update, multiply the starting scale by the ratio of current to starting finger separation and clamp to the zoom limits.
Map the fraction through the new axis, subtract the current midpoint Y and round the resulting scroll offset once.
Clamp to zero through the new content height less the viewport height, with a minimum upper bound of zero.
Apply scale and scroll together so intermediate frames cannot clamp against stale bounds.
Buttons use the viewport centre and axis reset uses the tapped height.
The initial 06:00 position applies only on launch.

### Give each gesture one outcome

Coordinate pointer ownership in the existing timeline gesture handler.
Two fingers on the grid, including cards, cancel pending taps, holds, scrolling and edit previews before zoom begins.
Consume remaining touches until all fingers lift to prevent a stray release from opening the editor or committing a drop.
Cancel a palette drag interrupted by another touch and require a fresh grid gesture to zoom.
Recognise double-tap reset only in the time gutter.
Keep single-finger editing and scrolling unchanged.

## Risks / Trade-offs

- A short card can lose its label at low zoom, so retain the text minimum and test Admin with larger fonts.
- A centred zoom near midnight can run out of content, so stop at the day boundary and test both ends.
- Repeated layout during a pinch may cause jitter, so check a slow pinch and reversal on the Pixel 6.
- The proposed range favours legibility over fitting a specified number of hours.
  Measure the visible span and targeting accuracy before revisiting these values in Activity 4.
