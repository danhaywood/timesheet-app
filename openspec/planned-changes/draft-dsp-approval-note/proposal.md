# Generate a timesheet approval email cover note for DSP

[Roadmap](../README.md) · Outline proposal

## Why

Save the user from rewriting the cover note each time they submit a DSP timesheet for approval.

## Proposed scope

Generate a draft cover note requesting approval of the DSP timesheet for the selected [DSP invoicing period](../introduce-invoicing-periods/proposal.md), including either part of a split December.
DSP requires hours by work item for both Dan and Seb.
Use the [reconciliation checks](../reconcile-activity-tickets/proposal.md) before exporting their timesheet data.
Keep this feature in the backend web app only and leave Android unchanged.
Confirm the wording and required details with an example DSP approval email before implementation.

## Demonstration

Generate the note for a period containing work for several clients.
Check that the draft refers only to DSP and the correct period and can be copied into an email for review.
