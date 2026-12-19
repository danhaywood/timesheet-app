# Recover interrupted reconstructions

[Roadmap](../README.md) · Outline proposal 13 of 18

## Why

Mobile connectivity can fail between applying a change and hearing its acknowledgement.

## Proposed scope

Recover from provider timeouts, network changes and session loss using persisted allocations and outstanding proposals. Reconcile pending calls before retry. Decide whether any unresolved recollections need durable storage. Minimise retained conversation data.

## Demonstration

Disconnect just after confirmation, switch networks and resume. Verify one copy of each edit, accurate readback and continued offline touch editing. Check that a manual correction made while disconnected survives.
