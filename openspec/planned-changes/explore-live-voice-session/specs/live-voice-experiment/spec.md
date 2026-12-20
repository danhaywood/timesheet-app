## ADDED Requirements

### Requirement: Isolate the voice experiment

The experiment SHALL use a disposable synthetic day independent of manual entries, undo history and storage.
The ordinary Android build SHALL work offline without voice credentials, microphone access or provider setup.

#### Scenario: Run without provider configuration
- **WHEN** a clean checkout is built and the normal timeline is opened offline
- **THEN** manual editing works without any provider login or microphone prompt

#### Scenario: Separate manual data from the trial
- **WHEN** the user edits the manual day before starting a trial and then changes the trial day by voice
- **THEN** the experiment sees only its own synthetic fixture
- **AND** ending the trial leaves the manual entries and undo history unchanged

### Requirement: Control a screen-on conversation

The user SHALL explicitly start and stop a two-way audio session and see microphone and connection state.
The app SHALL release capture, playback and the connection on Stop, terminal failure or leaving the foreground.
Speech during a reply SHALL interrupt that reply and discard queued playback.

#### Scenario: Deny microphone permission
- **WHEN** permission is denied
- **THEN** the experiment explains the unavailable input and captures and sends no audio

#### Scenario: Interrupt and correct
- **WHEN** the tester speaks a correction during a spoken readback
- **THEN** the old reply stops playing and the correction can be processed without waiting for that reply to finish

#### Scenario: Leave the experiment
- **WHEN** the user stops, locks the phone or backgrounds the experiment during a conversation or recovery
- **THEN** audio and connection activity cease and pending callbacks cannot apply edits
- **AND** returning requires an explicit new start with a fresh fixture

### Requirement: Validate a disposable day tool

The experiment SHALL allow a tool to read the trial day and apply precise creations and corrections using the timeline rules.
It SHALL preserve blank time, require clarification for ambiguity and leave estimates uncommitted until explicitly confirmed.

#### Scenario: Resolve an alias and correct by identity
- **WHEN** the tester books A team at 07:00–07:30 and then changes its end to 07:45
- **THEN** a read returns one Alpha entry with the original identity at 07:00–07:45
- **AND** the existing 08:15 Gamma entry remains unchanged

#### Scenario: Protect the sample day
- **WHEN** a request overlaps Gamma, uses an unknown project or ends off the quarter-hour
- **THEN** the tool explains the issue and the committed day and revision stay unchanged

#### Scenario: Leave estimates pending
- **WHEN** the tester says that work probably began around seven
- **THEN** the assistant asks for confirmation of a specific interval and project before applying any change

### Requirement: Recover without duplicate edits

The trial SHALL retain its authoritative day and operation outcomes across connections in one process.
Recovery SHALL expose its state and any loss of conversational context.
The client SHALL reconcile uncertain writes against the committed day and prevent blind replay.

#### Scenario: Disconnect before acknowledgement
- **WHEN** the change to 08:00 commits and the connection fails before the tool result is delivered
- **THEN** a retry with the same mutation ID and arguments returns the recorded result without another revision
- **AND** readback shows exactly one Alpha ending at 08:00

#### Scenario: Reject conflicting replay
- **WHEN** an ID is reused with different arguments or a new write uses an obsolete revision
- **THEN** the tool rejects it and returns enough information to refresh the day without another edit

#### Scenario: Resume is unavailable
- **WHEN** a dropped session cannot resume its conversation
- **THEN** the tester is told what context was lost and can stop or continue from the verified sample day
- **AND** unsuccessful recovery ends in an actionable state without an endless retry loop

### Requirement: Evaluate the provider with limited data

The experiment SHALL keep unrestricted credentials off the device and exclude raw audio, transcripts, tool arguments and secrets from diagnostic logs.
The evaluation SHALL document provider terms, authentication, training use, retention, pricing and usage for the exact configuration before any recommendation.

#### Scenario: Check readiness
- **WHEN** the proposed route requires a privileged key on the phone or its data handling cannot be established
- **THEN** the live run is deferred and the report identifies the blocker without using real work data

#### Scenario: Evaluate the phone run
- **WHEN** the planned 20-minute trial completes or terminates early
- **THEN** the report records actual duration, timing samples, interruptions, reconnect outcomes, context loss, tool accuracy, final state and usage cost with its evidence
- **AND** it distinguishes measured results from estimates and missing data and recommends proceeding, comparing another option or deferring with reasons
