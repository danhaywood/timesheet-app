# Refine Android project and ticket editing

[Roadmap](../README.md) · Pixel feedback after [Activity 22a](../../changes/archive/2026-12-21-align-android-catalogue/proposal.md)

## Project details

- Replace the alias controls with one optional free-text description that preserves case and punctuation.
  Preserve existing aliases during upgrade so a description edit cannot silently erase them.
- Offer a colour wheel with brightness adjustment and a preview of the palette label against the chosen colour.
  Keep an accessible way to choose a colour without dragging.
  Save an opaque RGB colour compatible with Causeway and restore the previous colour on cancellation.

## Tickets from project details

Let the user view, create and delete tickets without opening an activity.
Show which client owns the catalogue so it is clear that TDA1 and TDA2 share DSP tickets.
Allow creation without a booking, with optional title and details.
Reuse the uppercase input and inline validation from Activity 22a.
Preserve punctuation and leading zeros, keep free text in its original case and support title searches such as `Straße`.

Allow deletion only when no activity for the client uses the ticket and no draft or Undo or Redo step needs it.
Explain any restriction beside Delete and recheck references when saving.

## Before synchronisation

Include description, colour and ticket changes in [pending edits](../track-pending-edits/proposal.md).
Align Causeway and the shared contract on a separate description field and ticket deletion rules before exchanging records.
Keep identity mappings used for first sync independent of display aliases.

## Pixel trial

Choose a distinct project code, enter a mixed-case description, pick a colour and check all three after restarting.
Create `wi#0012` from TDA1 and find WI#0012 from TDA2 and the activity editor.
Check that another client cannot see it.
Delete an unused ticket, then try deleting a ticket used by another DSP project and verify that the link survives.
