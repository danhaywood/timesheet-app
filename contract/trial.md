# GraphQL and REST trial

See the [built-in Causeway comparison](causeway-trial.md) for the current recommendation.
The isolated custom adapter trial favoured REST with explicit projections and atomic commands.
Both approaches passed the same correctness checks and needed the same number of requests.
GraphQL made changing a selection easier, but the small set of reads in this trial gives limited benefit for adding schema wiring and GraphQL error handling.
Reconsider GraphQL if different editors need many independent combinations of fields.

## Reproduce

Run `mvn -B clean verify` in contract/ on JDK 21.
Compare target/REST.jsonl and target/GraphQL.jsonl for the actual messages.
Each line represents one caller request.
The [Kotlin caller](src/test/kotlin/TrialTest.kt) resets the [fixture](src/test/kotlin/Domain.kt) per adapter and compares the decoded results.
Both use HTTP/1.1 over loopback without compression or caching.
Numbers count UTF-8 JSON body bytes sent and received by the caller.
They exclude paths, query parameters, headers and connection setup, so a REST GET has zero request body bytes.
The deliberate lost reply has zero received bytes.

| One request per row per adapter | REST sent | REST received | GraphQL sent | GraphQL received |
| --- | ---: | ---: | ---: | ---: |
| Client catalogue including default prefixes | 0 | 186 | 52 | 207 |
| Cold day with project and ticket numbers | 0 | 270 | 81 | 287 |
| Open WI#001 details | 0 | 52 | 84 | 72 |
| Request the day with notes | 0 | 303 | 87 | 320 |
| Move 11:00 to 11:15 and lose the reply | 180 | 0 | 285 | 0 |
| Retry and receive revision 1 | 180 | 73 | 285 | 95 |
| Send a stale conflicting move | 180 | 78 | 285 | 100 |
| Move to 11:30 and simulate partial failure | 180 | 106 | 285 | 128 |
| Confirm revision 2 by replay | 180 | 73 | 285 | 95 |

Both trials used nine requests.
The server closed the connection after committing the first move and injected an errors array alongside the second receipt.
The caller kept both operations pending until an error-free retry returned the matching receipt.
The stale command left revision 1 unchanged.

## Integration judgement

The existing GraphQL Booking type already exposed notes, so adding notes required one selection change with no resolver or schema change.
REST required a caller query parameter and an explicit projection branch in the handler.
A genuinely new field would also require a GraphQL schema change and a value from the domain.
Both options require client decoding, permission checks, an operation journal and a transactional Causeway service.
The REST trial maps directly to read projections and a boundary command.
GraphQL adds schema and resolver maintenance and a second error channel alongside transport errors.
Its flexible selection could help Compose and Android evolve independently.
The fixture measures neither mobile latency nor database query cost and does not exercise a production Causeway endpoint.
