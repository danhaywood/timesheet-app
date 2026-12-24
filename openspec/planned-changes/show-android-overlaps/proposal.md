# Display and correct overlaps on Android

[Roadmap](../README.md#android-and-web-synchronisation) · 24c.7d · Outline proposal

## Scope

Adopt [owner policy and provenance](../define-activity-recording-rules/proposal.md) in Android storage, validation and both timelines.
Accept overlapping days on read and sync while retaining normal manual entry safeguards.
Share a deterministic lane calculation between Local and Server.
Keep each card in one lane for its full interval and reuse lanes for non-intersecting bookings.
Keep isolated bookings full width regardless of origin.

In Local, keep the project palette unchanged.
Give Android-originated bookings first choice of the main lane even when a web booking starts earlier.
Break ties by earlier start and then stable activity UUID.
Show secondary bookings as narrow project-coloured bars spanning their actual times.
Provide a generous touch area, accessible labels and a chooser for ambiguous selections, including at low zoom.
Let users open any affected activity in the existing editor.

In Server, share the available width evenly between concurrent lanes and show details where space permits.
Keep inspection read-only and preserve date, zoom and scroll position across source switches.
Indicate overlaps independently of colour and keep reporting issues distinct from pending edits.

## Demonstration

Exercise partial, contained, identical and three-way overlaps, including two Android bookings.
Verify an Android booking corrected on the web retains priority after a fresh download.
Select a secondary bar, reduce a clash in stages and confirm the warning clears on resolution.
Check that resizing, moving, creating or adjusting a shared boundary cannot introduce a new clash.
