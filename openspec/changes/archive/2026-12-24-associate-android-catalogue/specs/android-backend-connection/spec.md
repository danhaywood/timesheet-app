## MODIFIED Requirements

### Requirement: Disconnect locally and preserve offline work

Android SHALL discard weekly payloads after checking and leave local days, catalogue, totals, history, server references and pending operations untouched by the check itself.
First-launch setup and explicit catalogue association MAY retain a verified review candidate in memory for confirmation.
Ordinary connection checks SHALL never establish or change a catalogue association.
Disconnect SHALL invalidate any uncommitted candidate while preserving the installed baseline and its durable association evidence.
Disconnect SHALL clear the local connection settings and displayed identity, invalidate outstanding results and leave Tailscale membership unchanged.

#### Scenario: Disconnect during a recheck

- **WHEN** Dan disconnects with pending offline edits and a successful response arrives late
- **THEN** the screen stays disconnected and the next launch has no saved address
- **AND** the edits remain available and no upload occurs

#### Scenario: Connect again with stored references

- **WHEN** Dan configures a new origin after disconnecting and Room still references his owner ID
- **THEN** the connection check still requires that ID before reporting success
- **AND** a successful check cannot replace the associated origin or authorise refresh against another dataset
