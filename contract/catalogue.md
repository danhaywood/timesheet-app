# Mobile catalogue protocol

Use the private MyWeek transport and headers with exactly one of [MyCatalogue](graphql/MyCatalogue.graphql) (empty variables) or [ApplyCatalogueChange](graphql/ApplyCatalogueChange.graphql) (one JSON string named input).
The server derives the owner from the active Serve binding.
Writes additionally require the Wicket catalogue permission.

## Snapshot

Accept only complete ALL_CATALOGUE results without errors.
Match live records by kind and immutable code or full ticket number.
Preserve the independent revision, generation UUID and all MyWeek fields including explicit nulls and ordered aliases.
Markers are oldest first and identify removed generations with their original parent code (null for clients).
A key can occur in history and live data with different generations.
An absence alone cannot authorise deletion.
A project code retired by the domain stays reserved.
Its client cannot be deleted while it holds retired codes.

Save the private origin, ownerId, datasetId and restoreId together.
A 24d.1a phone first compares the complete agreed values and revisions with the same origin and owner and asks for explicit association.
A changed origin, owner or dataset requires reconnection and review.
A new restoreId or regressed revision requires a fresh baseline comparison even if the address and owner match.
Never discard pending operations or infer acceptance from a download.
Do not upload against an older server or unresolved generation.

## Command and receipt

Each command contains exactly operation (fresh UUID), datasetId, restoreId, ownerId, kind, key, action, generation, revision, parent and values.
Use CLIENT, PROJECT or TICKET and CREATE, UPDATE or DELETE.
CREATE asserts absence with null revision and the most recent deleted generation or null for a new key.
UPDATE and DELETE require the current generation UUID and exact nonnegative revision, including zero.
Parent is null for CLIENT and otherwise contains exactly clientCode, generation and revision of the permanent client.
Use full wire numbers even for numeric tickets on DSP.
DELETE requires null values.
For saves include every field below and use explicit null to clear an optional field.

| Kind | Values |
| --- | --- |
| CLIENT | name, included, ticketPolicy (OPTIONAL or ITEMISED), nullable ticketPrefix |
| PROJECT | name, nullable description, aliases (ordered array of strings), colour, palettePosition, active |
| TICKET | nullable summary and description |

For example create TDA3 against the agreed DSP generation with revision 1.

```json
{"operation":"00000000-0000-0000-0000-000000000010","datasetId":"00000000-0000-0000-0000-000000000001","restoreId":"00000000-0000-0000-0000-000000000002","ownerId":"00000000-0000-0000-0000-000000000003","kind":"PROJECT","key":"TDA3","action":"CREATE","generation":null,"revision":null,"parent":{"clientCode":"DSP","generation":"00000000-0000-0000-0000-000000000004","revision":1},"values":{"name":"TDA3","description":null,"aliases":[],"colour":"#4772E8","palettePosition":3,"active":true}}
```

Decode the mutation scalar as JSON.
Match all three identity guards, operation, kind, key and action before processing status.
ACCEPTED includes the resulting generation and revision (removed generation and last revision for DELETE) and null reason.
CONFLICT (for example STALE) and REJECTED (for example IN_USE) carry a reason and null generation and revision.
Both require review and a fresh operation UUID for corrections.
Retry an uncertain delivery with the exact frozen command only while continuity holds.
A complete matching acceptance retires just that operation and cannot roll back a newer baseline.
