# Android catalogue bootstrap

## Purpose

Set up a new Android installation from a verified server catalogue and preserve offline access after confirmation.

## Requirements

### Requirement: Require setup before real work on a fresh installation

Android SHALL check durable setup state before opening the working timeline.
A fresh installation SHALL present Tailscale guidance, a private Serve address field, **Check connection** and an isolated **Try sample data** action.
Only a confirmed catalogue installation SHALL enable real capture on a new store.

#### Scenario: First launch offline

- **WHEN** a new phone starts in airplane mode
- **THEN** it shows setup without a network request or a working starter catalogue
- **AND** trying the sample, editing it and returning leaves setup pending with no saved work or queue entries

#### Scenario: Fail to read installation state

- **WHEN** Room cannot open or read the installation record
- **THEN** Android offers local recovery or retry without allowing import, resetting data or opening an empty working timeline

### Requirement: Review one verified catalogue

Android SHALL offer **Get started** and **Change server** only for the current verified setup candidate.
One setup check SHALL verify owner and recording policy through MyWeek and obtain the complete MyCatalogue snapshot for the same origin and owner.
The review SHALL show the owner, recording mode, increment and actual client, project and ticket counts and explain the local-only status of new bookings.
Setup controls, progress and failures SHALL remain readable and accessible with TalkBack and enlarged text.

#### Scenario: Confirm exactly what was reviewed

- **WHEN** Dan checks a valid timed 15-minute week and receives a catalogue with four clients, thirteen projects and no tickets, then rotates and confirms offline
- **THEN** the summary reports Dan, timed recording, 15 minutes and counts of 4, 13 and 0 across rotation
- **AND** confirmation uses that exact snapshot without any further request or server write

#### Scenario: Review the authoritative counts

- **WHEN** the week contains twelve projects and the subsequent verified catalogue contains thirteen
- **THEN** the review and installation use the thirteen catalogue projects and their generations
- **AND** a different catalogue owner or incomplete snapshot prevents confirmation

#### Scenario: Abandon a server

- **WHEN** the user cancels, selects Change server or replaces a check while an earlier response is in flight
- **THEN** the abandoned response cannot repopulate review, establish a new binding or initialise Room
- **AND** Change server returns to an editable address with the provisional binding cleared

#### Scenario: Restart before confirmation

- **WHEN** the process dies after a successful check and before installation
- **THEN** the saved address is unchecked on restart and confirmation requires a fresh explicit check

### Requirement: Install a complete common baseline atomically

Android SHALL commit the verified owner and policy, all authorised clients, projects, ordered aliases, tickets, catalogue references and generations, origin, owner, dataset and restore identifiers, deletion evidence, common baseline and completion marker as one Room transaction on a pristine store.
The baseline SHALL preserve stable business keys, permanent ownership, exact server revisions and all agreed catalogue field values independently of later local edits.
The transaction SHALL exclude server days, activities, their references, raw payloads and pending edits.

#### Scenario: Preserve the full catalogue

- **WHEN** the response includes an unused client, an excluded client, a retired project with aliases, nullable fields, distinct 001 and WI#001 tickets and a revision of 9007199254740993
- **THEN** every record, relationship, setting and exact revision survives restart including the alias order and distinctions between null and empty values
- **AND** changing a project offline updates the working value and pending state while leaving its agreed value intact

#### Scenario: Separate catalogue from weekly activity

- **WHEN** setup completes with a week containing server bookings
- **THEN** Local opens on the current device date with no imported bookings, activity references, day revisions or pending work
- **AND** explicitly opening Server can inspect remote bookings through the existing isolated preview

#### Scenario: Roll back or resume after interruption

- **WHEN** a write fails partway through installation
- **THEN** no imported records, association metadata or completion marker survive and setup can be retried
- **WHEN** confirmation is repeated or the process exits after commit but before navigation
- **THEN** the committed catalogue is opened exactly once without reseeding or overwriting later edits

#### Scenario: Protect an unexpected nonempty destination

- **WHEN** a pending installation encounters existing local data or queued operations at confirmation
- **THEN** it refuses to replace or merge them and reports the problem without changing the database

### Requirement: Work offline after setup

A completed installation SHALL open Local today without a network check and allow offline catalogue maintenance and time entry regardless of connection status.
Disconnect, recheck and Server preview SHALL preserve the marker, baseline, existing records and pending work.

#### Scenario: Disconnect and restart

- **WHEN** Dan disconnects, restarts offline, creates a project and books time against it
- **THEN** both edits persist across another offline restart without first-launch setup
- **AND** a denied recheck or different owner cannot replace the existing baseline or block further offline work
