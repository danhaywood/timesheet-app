## Why

DSP ticket numbers routinely start with WI#.
A client default can save typing and make number entry consistent across editors.

## What Changes

- Configure and clear a client ticket prefix in Causeway and Android, initially WI# for DSP.
- Show a contextual reminder and expand numeric shorthand for interactive ticket lookup and creation on Android, in Causeway and in the weekly web editor.
- Carry the default in Android pending edits, the weekly catalogue and the shared contract for 24c.

## Capabilities

### New Capabilities

- `client-ticket-prefix` covers configuration, entry and catalogue exchange.

### Modified Capabilities

None.

## Impact

Android Room, Compose, Causeway persistence and actions, weekly editor and contract examples change.
Existing numbers, import paths and live mobile connectivity remain outside this change.
