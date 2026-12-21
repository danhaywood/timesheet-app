## 1. Read the pasted timesheet

- [ ] 1.1 Parse A–P and A–D pastes with optional headers, empty column positions, blank lines, physical line numbers and bounded input.
- [ ] 1.2 Apply the selected period's inclusive dates first and test unreadable dates, excluded invalid times, both boundaries and an entirely excluded paste.
- [ ] 1.3 Parse whole-minute clock times and elapsed durations, warn on mismatches, use elapsed minutes and test invalid times, reversed rows, midnight, adjacency and overlaps.
- [ ] 1.4 Test the April examples, including 249 minutes on the 28th and 344 on the 29th, and sum exact minutes before converting totals.
- [ ] 1.5 Test automatic trimming against Sheet1 A1:P58, retaining 57 intervals on 23 dates and reducing 5,827 supplied minutes to 5,825 minutes (97.08 h).
- [ ] 1.6 Test non-blocking duration warnings before trimming, original line references, reversed order, duplicates, containment, larger overlaps and unchanged stored bookings.
- [ ] 1.7 Read Activity text from P and test the April labels, blank and omitted notes, ignored E–O values and the notes length limit.

## 2. Plan the import and resolve differences

- [ ] 2.1 Resolve Andi and the active BA-CM (MAINT) project for the ECP period and capture their identities and revisions.
- [ ] 2.2 Compare each represented day's intervals against Andi's timed, untagged BA-CM (MAINT) work and test unordered matches, partial pastes and other clients.
- [ ] 2.3 Calculate per-day Replace, Append and Skip effects, preserve matching entries, ticketed work and unrelated activities, and reject conflicts with the resulting schedule.
- [ ] 2.4 Show Activity notes, original and adjusted endpoints, affected lines, trimmed minutes, supplied, elapsed and adjusted totals, additions, removals, matches and ignored rows with a blocking reason when confirmation is unavailable.

## 3. Confirm a reviewed batch

- [ ] 3.1 Recheck access, review expiry, input, destination, period and affected days inside the confirmation transaction.
- [ ] 3.2 Apply the reviewed changes through minute bookings and verify adjusted times, notes, totals and absence of ticket links after reload and repeat paste.
- [ ] 3.3 Exercise rollback, period amendments, concurrent edits, duplicate confirmations and retries without duplicate writes.

## 4. Integrate the Causeway workflow

- [ ] 4.1 Add Import Andi to ECP periods, show the fixed owner and project without selectors and link back to the selected period.
- [ ] 4.2 Implement inline paste and review, per-day decisions, cancellation and confirmation using a private session and an opaque view model bookmark.
- [ ] 4.3 Test the signed-in flow, expired and cross-session bookmarks, revised input, disabled confirmation during edits and unchanged Seb import behaviour.
- [ ] 4.4 Document the paste range, destination, handling of corrections and reconciliation of the April example, then verify the result in Working Days and the weekly editor.
