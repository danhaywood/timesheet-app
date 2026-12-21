# Owner booking rules

## Setup

Use JDK 21 and Maven in backend with a fresh in-memory H2 database.
Restart between scenarios to reset the demo data.
The preloaded 14 December examples use different dates and ticket numbers from these scenarios.

```sh
mvn clean verify
TIMESHEET_PASSWORD=local-demo java -jar webapp/target/webapp-*-exec.jar --spring.profiles.active=demo
```

Sign in as owner with password local-demo at [Wicket](http://127.0.0.1:8080/wicket/).
Use Timesheets → Open Day for the specified owner and date.
Use Tickets → Create Ticket when a scenario needs a ticket.
All manual expectations below are *unverified* in the browser.

## MT-1 Dan's grid and deferred checks

**Given** Dan on 21 December 2026 and DSP ticket D1.

**When** recording 0.75 h on TDA1 starting at 09:00, check the status before adding D1 with 0.75 h.
Try correcting the start to 09:05.
Then keep 09:00 and increase the duration to 1.00 h.

**Then** the first booking ends at 09:45 and needs a work item until linked.
The invalid start is rejected without altering the interval.
The final correction leaves 0.75 h on D1 and flags underallocation.

Result:

## MT-2 Seb's repeated rows

**Given** Seb on 7 December 2026 and DSP ticket 1389852.

**When** recording separate TDA1 activities of 2 and 6 hours without start times, link both to the ticket for their respective amounts.
Try entering 1.25 h as a correction and as a ticket amount.
Reopen the day.

**Then** both invalid changes fail and both rows remain ready with blank times and a combined 8.00 h.

Result:

## MT-3 Andi's original interval

**Given** Andi on 29 April 2026 and ECP ticket E1.

**When** using Record Minutes on BA-CM (maint) from 05:55 to 09:30, leave unscheduled minutes empty.
Check readiness and try adding E1 with zero minutes.
Then add E1 with 215 minutes, try adding it again, reopen and use Correct Minutes to change only the notes.

**Then** ECP is ready even before linking.
The form explains both the invalid amount and duplicate link before saving.
Both times persist, Allocate Minutes defaults to 215 and the total displays 3.58 h.

Result:

## MT-4 Shared boundary and overlap

**Given** Andi on 30 April 2026 with adjacent BA-CM (maint) entries 09:01–09:29 and 09:29–09:53.

**When** adjusting the first boundary to 09:30, then attempting to extend the first entry to 09:31 using Correct Minutes, reopen the day.

**Then** the overlap is rejected and the common endpoint remains 09:30.
The activities span 29 and 23 minutes and total 0.87 h.

Result:

## MT-5 Exact totals

**Given** Andi on 28 April 2026.

**When** recording BA-CM (maint) intervals 03:42–05:10, 05:27–06:48, 09:05–09:57 and 09:59–10:27, inspect Total Hours, Project Hours and Client Hours for ECP.

**Then** the last activity displays 0.47 h and each total displays 4.15 h for 249 minutes.

Result:

## MT-6 Demo startup and menus

**Given** the standalone IntelliJ run configuration with the demo profile.

**When** signing in, inspect Clients, Owners and Tickets and open Timesheets → List Days.

**Then** each catalogue menu offers its own list and creation actions.
The three days for 14 December 2026 show Dan with 0.75 h, Seb with 1.50 h and Andi with 3.58 h.
Each entry has a ticket covering its entire duration.

Result:

## Coverage

| Requirement | Scenarios |
| --- | --- |
| Persistent working days | MT-1 through MT-4 |
| Deferred work item checks | MT-1 through MT-3 |
| Owner booking precision | MT-1 through MT-4 |
| Exact totals before reporting | MT-5 |

MT-1 checks unchanged quarter-hour behaviour.
MT-1 and MT-3 check existing client policies.
MT-2 through MT-5 exercise both the exact storage change and the Wicket actions.
MT-3 also covers the minute ticket validation change.
MT-6 covers the menu and demo startup changes.
The automated conflicting insert test covers concurrent day updates.
