# Manual tests for 24d.2b

## Setup

Use the repository root, Java 21, Maven and Docker with the checkout’s Gradle wrappers.
For HTTP inspection on a disposable mini follow [the runbook](../../../backend/runbook-backend-deploy.md) through section 9.
Use only test bookings, a bound active Dan and a verified private origin.
Keep activity writes disabled outside disposable integration tests until 24c.7e is complete and both editors have passed MT-6.
These Android and cross-editor scenarios await implementation.

## MT-5 Mixed delivery across upgrade

**Given** a disposable phone on 24d.1d.5 with one offline TDA1 save whose new ticket has already been accepted and whose booking remains pending.
**When** upgrade without resetting, inspect the preview, refresh Server, then use Local **Sync** with only catalogue permission.
**Then** preview and Server refresh leave the queue untouched.
The single pending booking survives restart, the ticket stays associated with its original generation and independent catalogue work can complete.
A simulated acknowledgement cannot clear a real booking.
After authorised activity delivery the count falls to zero without creating a second ticket.

Result:

## MT-6 Overlap readiness and reporting

**Given** a shared preloaded fixture containing two distinct activities at 10:00–11:00 and 10:30–11:30 on one date with no pending edits.
**When** inspect each in both editors and separately move the second to 11:00–12:00 in fresh copies.
**Then** both editors expose each UUID and origin, show a reporting warning independent of the zero count and allow correction without losing either activity.
The correction clears the overlap warning and leaves unrelated ticket issues visible.

Result:

## MT-7 Recovery and history

**Given** a disposable approved installation with a common baseline, activity permission and a TDA1 booking.
**When** edit notes differently on both sides, interrupt delivery, restart and use **Sync** twice.
**Then** the winning web text and displaced phone text remain inspectable with one history decision and unchanged revisions on the second pass.
A later restore requires explicit recovery while retaining frozen requests, drafts and offline edits.

Result:

## Coverage

MT-5 and MT-7 cover manual exchange and pending feedback including simulated delivery isolation.
MT-6 and MT-7 cover upload readiness and visible outcomes.
