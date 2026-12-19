## Context

The current activity renders a greeting. The emulator workflow checks that greeting twice, through Compose and by inspecting a PNG. Retain both checks as the sample day replaces the greeting. The next two roadmap changes will add direct manipulation and range selection, so this prototype needs a reliable relationship between time, position and each visible allocation.

## Goals / Non-Goals

Make a meeting, a short entry and an equally short gap easy to distinguish. Compare two scales on the Medium Phone API 37 emulator. Keep data fixed and offline. No editing, project selection, pinch zoom, day picker, database or new architecture layer.

## Decisions

### Use a repeatable example

Display Friday 18 December 2026 as a sample day from 08:00 to 18:00. These are fixture boundaries, not restrictions on future working hours. Use immutable local data with a project key, display name and colour, and allocations with a key, project reference, start and end minutes and optional description.

| Time | Project | Description |
| --- | --- | --- |
| 08:15–09:00 | Gamma | Development |
| 09:00–10:00 | Alpha | Architecture meeting |
| 10:15–10:30 | Admin | Email |
| 10:30–12:15 | Beta | Development |
| 12:30–13:00 | Domestic | Errand |
| 13:00–14:00 | Delta | Review |
| 14:00–15:00 | Beta | Client meeting |
| 15:00–17:45 | Alpha | Development |

The coffee break at 10:00 occupies no allocation. The quarter-hour after it is occupied. This pairing reveals off-by-one layout errors and tests the distinction between an intentional blank and Domestic.

### Lay out one time axis in Compose

| Option | Fit for this prototype and subsequent editing |
| --- | --- |
| [Kizitonwose Calendar](https://github.com/kizitonwose/Calendar) or [Orrery](https://github.com/koza4e4ok/Orrery) | Useful date selection patterns. We would still need the timed lane, palette and shared boundaries. |
| [Android Week View](https://github.com/alamkanak/Android-Week-View) | Provides timed events but would introduce View interoperability and separate work for Compose semantics and specialised interactions. |
| Custom Compose layout | Direct control of time coordinates and individual allocation nodes. We own measurement, clipping and accessibility. |

Choose the custom layout for this small fixed day. [Rampelt's schedule layout](https://danielrampelt.com/blog/jetpack-compose-custom-schedule-layout-part-1/) illustrates the positioning technique. Use one scrolling surface for time labels, drawn grid lines and individually placed Compose cards. Keep the date and scale controls above it and the named project palette on the right, outside vertical scrolling.

For each boundary calculate its quarter-hour offset from 08:00, multiply by the scale in pixels and round once. Place each card between its two resulting coordinates. Use identical coordinates for grid lines. An end at 10:30 and the following start at 10:30 must coincide even at fractional screen densities. Draw separators inside the bounds. Allow room for the final hour label.

### Compare two scales

Start in Overview. Trial 20 dp per quarter-hour for a compact view and 48 dp for Detail. These values are hypotheses. Keep the top visible time stable when switching, clamping at either end. Show at least the project name in the shortest block, adding times and description when space permits. Provide full project, time range and description through one semantics node per allocation at both scales.

Capture the same morning in both modes. Record visible hours, clipping, contrast and the measured height of the Admin block. Recommend a scale for future interaction trials based on legibility and available target size. Actual gesture accuracy belongs to the editing change.

## Risks / Trade-offs

- Larger fonts can obscure short entries → let the minimum row height accommodate one line, preserve alignment and allow more scrolling.
- Six project names compete with the timeline for width → use concise names and consistent swatches. Check the smallest block and the longest name in both themes.
- A colour-only distinction fails for some users → label projects in the palette and cards, and leave gaps visibly empty.
- Changing the initial screen can invalidate diagnostic instructions → update the activity test, screenshot expectations and intentional failure example together. Keep past run evidence in the archived change.
