## ADDED Requirements

### Requirement: Extend catalogue delivery to activity parts

Android SHALL use the existing logical pending count, isolation and receipt rules for activity commands.
A recorded resolution SHALL retire only its superseded work and unresolved conflicts SHALL remain counted.

#### Scenario: Upgrade with a partly delivered save

- **WHEN** the 24d.1d.2 delivery tracker already holds a completed ticket command and an outstanding booking under one logical edit at upgrade
- **THEN** activity delivery reuses that tracker and logical identity and sends only the outstanding booking against the verified ticket generation
- **AND** the count falls from one to zero only after every part is acknowledged or explicitly resolved

#### Scenario: Mixed catalogue and activity save

- **WHEN** an offline save creates a ticket and assigns it to an activity and only the ticket delivery succeeds before restart
- **THEN** the logical edit remains counted once and resumes the outstanding activity delivery without creating another ticket

#### Scenario: Undo while waiting for a reply

- **WHEN** a dispatched activity edit is undone and its original receipt arrives twice
- **THEN** the dependent compensation remains pending once and the newer local values survive

#### Scenario: Isolate delivery channels

- **WHEN** a simulated acknowledgement or a matching download arrives for a real outstanding activity operation
- **THEN** neither event retires the operation
