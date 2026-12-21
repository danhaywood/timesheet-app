# Set a default ticket prefix per client

[Before 24c on the roadmap](../README.md) · Outline proposal

## Scope

Allow an optional default ticket prefix on each client in Causeway and Android.
Set DSP’s default to `WI#` and let users change or clear it.
Include the setting in the shared client contract, Android pending edits and the 24c catalogue download.

In Causeway, the weekly web editor and Android, show a small hint beneath the ticket number field when the selected client has a prefix.
For DSP, show “Default prefix WI# · Enter 001 for WI#001”.
Use the expanded number for lookup and creation, preserving leading zeros and accepting a complete number without doubling the prefix.
Leave existing tickets and imported numbers unchanged.

## Demonstration

Enter `001` for DSP and check that it finds or creates `WI#001`.
Paste `WI#001` and verify it resolves to the same ticket.
Switch to a client without a prefix and check the hint disappears and `001` stays unchanged.
