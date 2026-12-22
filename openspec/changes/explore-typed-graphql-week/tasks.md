## 1. Restore the comparison

- [ ] 1.1 Register InvoicingPeriods in TrialConfiguration and reproduce the baseline on JDK 21 with `mvn -B -f backend/pom.xml -Pviewer-trial clean verify` from the worktree root.
- [ ] 1.2 Prepare synthetic Dan, Seb and Andi cases with server-side access lists, shared projects and expected values derived from the 24c.1 fixtures.

## 2. Expose and generate the week

- [ ] 2.1 Add a test-only SAFE action with owner and Monday scalars and a read-only nested projection of the authorised week.
- [ ] 2.2 Export the application test GraphQlSource schema and check the saved snapshot for drift.
- [ ] 2.3 Define a named weekly query and pin an isolated Apollo Kotlin build that regenerates offline from local files.
- [ ] 2.4 Exercise the generated document and variables over HTTP through EditorAccess and capture synthetic responses while asserting persisted state is unchanged.
- [ ] 2.5 Test excluded data, missing session, invalid origin, method, header and variables, extra selections and raw actions, plus ordinary Week and Save with the trial disabled.

## 3. Check Kotlin consumers

- [ ] 3.1 Compare JVM and WasmJS decoding of identical responses with all three fixture projections, including sparse dates, nullable values, exact seconds, ticket strings and revision 9007199254740993.
- [ ] 3.2 Exercise missing required data and partial GraphQL errors and test any scalar adapters or validation needed.
- [ ] 3.3 Compile an Android consumer accessing generated activity and link fields.

## 4. Test corrections independently

- [ ] 4.1 Inspect the exported input and receipt types and attempt a generated atomic multi-link correction through the protected test path.
- [ ] 4.2 Check omission, clearing, replacement, retained allocations and rollback of an invalid link, identifying any cases requiring a command control.
- [ ] 4.3 Test stale edits, a lost reply followed by an intervening change and replay, and altered content under the original operation UUID.

## 5. Record the decision

- [ ] 5.1 Publish commands, versions, schema, operations, target outcomes, domain gaps and reproducible failures, marking blocked checks explicitly.
- [ ] 5.2 Recommend read and write approaches separately and identify schema ownership, sequencing of 24c.2 and 24c.3 and remaining manual types or adapters.
