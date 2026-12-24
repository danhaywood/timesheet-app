# Startup reference data

The [owner definitions](../../../../backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/fixture/OwnerPersona.java), [client definitions](../../../../backend/module-timesheet/src/main/java/com/danhaywood/timesheetapp/fixture/ClientPersona.java) and [Android starters](../../../../android/app/src/main/java/com/danhaywood/timesheetapp/StarterCatalogue.kt) supply the defaults below.

## Owners

| Active owner | Booking increment | Wicket login | Tailscale login |
| --- | --- | --- | --- |
| Dan | 15 minutes | `owner` | `dan@haywood-associates.co.uk` |
| Seb | 30 minutes | Unassigned | Unassigned |
| Andi | Whole minutes | Unassigned | Unassigned |

Dan and Andi record times and Seb records durations only.
The Wicket preference for Dan uses the existing account.
Assign the Tailscale login only when the fixture first creates Dan.
This grants private mobile access to Dan’s week and the full catalogue.
Leave Seb and Andi unbound.

## Clients and projects

| Client code | Display name | Included in totals | Ticket policy | Default prefix | Active project codes |
| --- | --- | --- | --- | --- | --- |
| DSP | DSP | Yes | Itemised | `WI#` | `TDA1`, `TDA2` |
| ECP | ECP | Yes | Optional | None | `BA-CM (MNT)`, `BA_CM (ADM)`, `BA-CP-EINVFR`, `BA-CP-GRANIM`, `BA-CS (INCIDENTS)`, `BA-M-ESTUIX`, `DP-CM-PFMAIN`, `DP-CP-UPGDT` |
| HAL | HAL | Yes | Optional | None | `HAL ADMIN`, `CAUSEWAY` |
| HOME | Home | No | Optional | None | `DOMESTIC` |

Use the code as the display name except for `BA-CM (MNT)` displayed as **BA-CM (MAINT)** and `BA_CM (ADM)` displayed as **BA-CM (ADMIN)**.
Keep the underscore in the second code.
Use the current backend starter palette and ordering, with blank aliases and descriptions.
Create no tickets, working days, activities or receipts.

## Invoicing periods

Create each row separately for DSP and ECP, giving 14 periods with inclusive dates.
Keep December whole for both clients.
HAL and Home have no invoicing periods.

| Label | Start | End |
| --- | --- | --- |
| December 2026 | 2026-12-01 | 2026-12-31 |
| January 2027 | 2027-01-01 | 2027-01-31 |
| February 2027 | 2027-02-01 | 2027-02-28 |
| March 2027 | 2027-03-01 | 2027-03-31 |
| April 2027 | 2027-04-01 | 2027-04-30 |
| May 2027 | 2027-05-01 | 2027-05-31 |
| June 2027 | 2027-06-01 | 2027-06-30 |

## Repeated startup

Seed once per PostgreSQL database.
Check for completion on every startup.
Preserve operator edits, retirements, deletions and revoked access on all later starts, including after backup restoration.
