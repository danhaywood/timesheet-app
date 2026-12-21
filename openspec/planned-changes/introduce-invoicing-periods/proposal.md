# Introduce client invoicing periods

[Roadmap](../README.md) · Outline proposal

## Why

DSP and ECP normally report a calendar month of work at a time.
DSP can split December into two invoices, with the second issued in January for work done in December.
The operator should be able to paste the same full timesheet into either period without importing time twice or resolving conflicts outside the selected dates.

## Proposed scope

Introduce a persistent `InvoicingPeriod` for one client with a name, inclusive start date and inclusive end date.
Offer a calendar month by default and allow the operator to set custom boundaries and labels such as December 2026 Part 1.
The cutoff can vary from year to year.
Use the dates worked to determine inclusion, independently of when the invoice is issued.
Share the client's period across owners and projects.
Select activities by working date and project client so manually entered work and imported work appear in the same reports.

### Import against a period

Offer [Seb's import](../../specs/seb-dsp-timesheet-import/spec.md) for DSP periods and [Andi's import](../import-andi-ecp-timesheets/proposal.md) for ECP periods.
Show the client, period label and dates in the preview.
Bind the preview and decisions to that period and require a fresh preview if the selection or boundaries change.

Read each date first.
For a valid date outside the period, list the original line number and date under **Ignored outside period** and continue without processing the other cells.
Show ignored counts and, where available, hours separately from the totals to import.
Excluded rows cannot create tickets, affect totals, trigger conflicts or change existing work.
An unreadable date remains a blocking error because the importer cannot tell which period it belongs to.
If every row is excluded, disable Confirm and explain that there is no work for the selected period.
Apply the existing owner-specific validation and conflict rules to included rows only.

### Report against the same period

Use the selected client and dates for the [DSP approval note](../draft-dsp-approval-note/proposal.md) and [ECP PivotChart](../export-ecp-pivot-chart/proposal.md).
Include every eligible owner's work, regardless of how it was entered.

## Demonstration

Use [Seb's December example](../../changes/archive/2026-12-21-import-seb-dsp-timesheets/seb-dec-2026-part-1.xlsx) including its header.
Choose 11 December as the illustrative cutoff.

| DSP period | Included | Ignored |
| --- | --- | --- |
| 1–11 December 2026 | 31 rows, 64.00 h | Lines 33–35 on 14 December, 4.00 h |
| 12–31 December 2026 | 3 rows, 4.00 h | Lines 2–32, 64.00 h |

The demo's existing DSP activity on 14 December requires a decision only for Part 2.
On a clean destination, confirming both periods records 34 activities totalling 68.00 hours.
An ECP period can still cover all of December.

## Question before implementation

Should the application prevent overlapping periods for the same client, or is a whole-month period also needed alongside the two parts?
