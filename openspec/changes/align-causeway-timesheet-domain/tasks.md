## 1. Consolidate the reference contract

- [x] 1.1 Replace versioned schemas, examples and conversion tests with a canonical week schema, unmarked fixtures and rejection tests for schema markers, duplicate dates and inconsistent references.
- [x] 1.2 Update the Maven reference tests, transport comparisons, trial fixture checks and documentation while retaining independent scope, edit, receipt and recovery coverage.

## 2. Align persisted records

- [x] 2.1 Persist and edit nullable project descriptions independently of ordered aliases and verify stable catalogue identity and positions.
- [x] 2.2 Retire activity archiving and update Wicket, Seb import comparison and preview, domain tests and affected viewer snapshots.
- [x] 2.3 Document and exercise upgrading an existing database including previously archived bookings, retired projects, allocations, revisions and receipts, with a tested recovery path.
- [x] 2.4 Verify both historical import workflows and repeat-import detection after the domain changes.

## 3. Implement the typed read

- [x] 3.1 Resolve owner and catalogue grants server-side and test shared projects, a denied owner and excluded catalogue rows independently of client inputs.
- [x] 3.2 Project persisted records into read-only Causeway view models with explicit optionality, exact seconds, revisions, readiness, stable ordering and complete catalogue references.
- [x] 3.3 Expose a SAFE owner and Monday action and verify sparse and empty weeks without creating rows.
- [x] 3.4 Register the named TypedWeek query in EditorAccess with document and variable checks and test the real HTTP path against unauthenticated, malformed, cross-origin and unapproved requests.
- [x] 3.5 Verify existing browser selection, Week, Save, stale conflicts and receipt replay and keep raw viewer access and fallback users isolated.

## 4. Publish the inputs for 24c.3

- [x] 4.1 Export the application schema without trial services and check the approved operation and schema for drift from a clean Maven build.
- [x] 4.2 Capture deterministic operation documents, variables and response bodies without session credentials for persisted Dan, Seb and Andi cases and compare their projected weeks with the canonical fixtures.
- [x] 4.3 Publish the schema, query and synthetic samples under `contract/graphql/` with refresh instructions and document the exact comparison expected of Apollo clients.
- [x] 4.4 Verify the independent contract and viewer suites, offline trial generation and consumers, and Android build and unit tests after the fixture and domain changes.
