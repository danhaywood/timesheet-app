# Maintain clients separately and require a client for every project

[Roadmap](../README.md) · Outline proposal

## Why

Activity 8 stores an optional client name on each project.
Maintaining clients separately lets the user rename a client once and consistently group all of its projects in monthly reports.

## Proposed scope

- Provide an offline Clients list where the user can create and rename clients independently of projects.
  Give each client a stable ID and a required name, reusing the existing rules for case and whitespace.
- Require exactly one client when creating or saving a project.
  Replace the free-text field with a searchable client picker and offer a way to add a missing client without losing the project draft.
  A client may have any number of projects, including none.
- Store the client reference on the project and derive the client for an allocation through its project.
  Prevent deleting a referenced client while any project, including an inactive one, still uses it.
- Group monthly totals by client ID and display the current client name.
  Renaming a client updates every linked project and report.
  Reassigning a project changes its grouping across all months while preserving its allocations and duration.

## Upgrade from Activity 8

Create one client per distinct nonblank client name using the current normalisation rules.
Preserve project IDs, aliases, colours, order, active status and saved allocations.
Offer an assignment step for projects with no client, including inactive projects.
Keep their history visible in By project until the user supplies the missing assignments.
Never guess the client from a project name or populate a working installation with sample records.

## Representative sample data

Use these four clients and thirteen projects for an isolated demonstration and regression tests.
Preserve the spelling, case and punctuation shown here.

| Client | Projects |
| --- | --- |
| DSP | TDA1, TDA2 |
| ECP | BA-CM (maint), BA-CM (admin), BA-CP-EINVFR, BA-CP-GRANim, BA-CS (incidents), BA-M-ESTUIX, DP-CM-PFMAIN, DP-CP-UPGDT |
| Home | Domestic |
| HAL | HAL admin, Causeway |

## Reporting question

With Domestic assigned to Home, leaving Client blank can no longer exclude it from client reports.
Should the user be able to filter out selected clients such as Home for a work report while retaining their time in By project?

## Demonstration

Create DSP before adding any projects and verify that TDA1 cannot be saved without a client.
Assign TDA1 and TDA2 to DSP and record 1h and 45m respectively in the same month.
Rename DSP once and verify that both projects appear under the new name with a single 1h 45m subtotal after restart.
Check that the two BA-CM projects remain distinct under ECP and that Domestic appears under Home.
