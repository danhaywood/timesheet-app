## 1. Define the weekly representation

- [ ] 1.1 Document the four-model mapping, field presence, identity rules and v1 compatibility in contract/.
- [ ] 1.2 Add a v2 JSON Schema for a single owner, complete catalogue, seven days, activities and ticket links.
- [ ] 1.3 Add separate synthetic weeks for Dan, Andi and Seb with sparse days, retired projects, unused clients and allocated and unallocated links.

## 2. Verify weekly exchanges

- [ ] 2.1 Validate fixtures against the schema and check scope, UUID references, revisions, date order and unsupported versions in the Maven contract suite.
- [ ] 2.2 Exercise exact v1 time round trips for Dan and reject overlap, midnight overflow and owner increment violations.
- [ ] 2.3 Test catalogue preservation, ambiguous starter matches, uppercase ticket identity, prefixes and complete wire numbers across clients.

## 3. Verify edit semantics

- [ ] 3.1 Model project corrections and verify atomic rollback for incompatible links and immutable project ownership.
- [ ] 3.2 Test omitted versus cleared fields, retained allocations, stable transfer identities and readiness after edits.
- [ ] 3.3 Exercise protected deletion against references outside the week and local draft and history protections.
