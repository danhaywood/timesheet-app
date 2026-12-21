# Download an Excel PivotChart for ECP

[Roadmap](../README.md) · Outline proposal

## Why

Produce the ECP timesheet chart without rebuilding it manually in Excel.

## Proposed scope

Let the user download an Excel workbook containing a PivotChart for ECP time in the selected [ECP invoicing period](../introduce-invoicing-periods/proposal.md).
Group Dan's and Andi's booked hours by ECP activity code, which is the project's code in the timesheet domain.
Sum exact durations within each reporting group before rounding to the nearest 0.01 h.
Tickets are optional and play no part in the chart.
Include duration-only bookings and count every activity once, regardless of its ticket count.
Keep this feature in the backend web app only and leave Android unchanged.
Confirm the chart layout and grouping with an example ECP report before implementation.

## Demonstration

Open the download in Excel, filter the PivotChart and reconcile the hours with the ECP timesheet.
Check that the workbook contains no other client's data.
