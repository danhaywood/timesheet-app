## Context

The Android app has a single Compose module and an in-memory timeline with quarter-hour validation.
A real device is needed to judge audio overlap, interruption and delay.
Use a deterministic fake for automated tests and a separate live run for provider evidence.

## Goals / Non-Goals

Test whether a continuous conversation can safely drive a small set of sample edits and survive a connection change.
Treat Gemini Live via Firebase AI Logic as the first candidate.
Defer a production provider decision, real data, historical dates, database access, background audio, headset handling and the full [timesheet tool set](../expose-timesheet-tools/proposal.md).

## Decisions

### Keep setup optional

Use a separate debug entry point and an explicit local build opt-in for the live adapter, its permissions and provider configuration.
Keep a clean checkout, ordinary debug tests and release builds independent of Firebase setup.
Use an isolated project with restricted client configuration and verify authentication, app attestation, quotas, retention, data use and pricing against the actual provider route before enabling live audio.
Keep unrestricted keys, service credentials, debug tokens and session handles out of source, APKs and logs.
A provider requiring a long-lived secret on the handset fails this trial.
If configuration is missing, show how to enable the experiment without opening the microphone.

### Separate conversation lifetime from connection lifetime

The [Firebase Live API limits](https://firebase.google.com/docs/ai-logic/live-api/limits-and-specs) describe connections of about ten minutes and roughly fifteen minutes of audio-only context without mitigation.
Check the selected Android SDK and model against the [session management guide](https://firebase.google.com/docs/ai-logic/live-api/sessions) at implementation time.
Plan for both connection renewal and context compression during the trial.
Handle a planned renewal separately from a forced failure.
Use supported resumption when available and keep the latest handle only in memory.
If resumption fails, open a fresh session with the authoritative sample snapshot and disclose missing conversational context.
A fresh session is a distinct outcome in the report.

Model idle, connecting, active, recovering, stopped and failed states.
Start only with explicit permission while visible, pause capture and playback during recovery and allow one bounded recovery attempt before offering Retry or Stop.
On interruption discard queued reply audio so stale output cannot talk over a correction.
Stop invalidates pending callbacks, releases audio resources and clears the disposable session.
Never reopen the microphone automatically after leaving the screen.

### Give the model a narrow tool

Use one provider-independent operation with read, create and correct variants.
Seed a new isolated day from the synthetic fixture and reuse timeline validation without passing the visible timeline instance to the tool.
Map “A team” to Alpha locally.
Reject unknown or ambiguous projects, estimates without confirmation, off-grid times, overlaps and corrections to unknown entries.
Return the committed revision, stable entry references and exact intervals on success, or an explanation of the rejection.
Read the actual snapshot for a spoken summary.

Keep a session-local record of mutation IDs, normalised arguments and results across connections.
Bind mutations to the revision read by the caller.
A retry with the same ID and arguments returns the original result before checking the revision.
Reject ID reuse with different arguments and stale writes under fresh IDs.
Serialise validation, commit and recording of the result before acknowledging the call.
On ambiguous delivery read back the day before accepting another correction.
This protects the trial in one running process and makes no durability guarantee.

### Run a reproducible phone trial

Use the Pixel with the screen on and synthetic speech only.
Log elapsed times and anonymised event types locally, excluding recordings, transcripts, raw tool payloads and credentials.

| Elapsed time | Exercise | Observable result |
| --- | --- | --- |
| 0–5 min | Ask about the morning, then book “A team” from 07:00 to 07:30 | One Alpha entry precedes Gamma at 08:15 |
| 5–10 min | Interrupt a spoken summary and correct Alpha to end at 07:45 | Playback stops and the same entry changes once |
| 10–15 min | Extend Alpha to 08:00 and drop the connection after commit but before acknowledgement | Recovery shows exactly one Alpha at 07:00–08:00 |
| 15–20 min | Ask about the alias and original meeting, request an overlap through 08:30, then stop | Conflict leaves Gamma and the 10:00 break intact and the microphone closes |

Measure at least ten turns from end of speech to first audible response and time interruption to playback silence and disconnect to usable recovery.
Record samples, median, worst case, retry count, lost facts, failed calls, duplicate writes and cost for the full run including reconnects.
Use observed usage with dated unit prices and currency, separating estimates from billed amounts and noting any free allowance.
Report unavailable figures explicitly.

## Risks / Trade-offs

A short successful conversation can hide reconnect failures.
Require a full trial, correct final state, no unintended edits, reliable stop and acceptable interruption, delay and cost before recommending adoption.
Record the tester’s judgement and unresolved evidence rather than inferring a pass from missing data.
If the first candidate fails, identify the specific blocker and propose a targeted comparison with OpenAI Realtime or a speech pipeline.
Keep manual development moving regardless of the outcome.
