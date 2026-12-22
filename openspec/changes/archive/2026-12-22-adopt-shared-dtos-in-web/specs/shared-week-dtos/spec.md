## ADDED Requirements

### Requirement: Explicit correction dependencies

The shared Save codec SHALL preserve original project and ticket dependencies, destination project data and transfer identities in commands and attempted conflict values on JVM and WasmJS.

#### Scenario: Restore a transfer

- **WHEN** a saved transfer command is restored and its conflict decoded
- **THEN** the operation, source and destination activities, link identity, allocation and original revisions survive unchanged

#### Scenario: Retain existing commands

- **WHEN** a previously encoded notes correction with null notes and omitted membership is restored
- **THEN** retry preserves the original input without adding project changes, transfers or membership changes
