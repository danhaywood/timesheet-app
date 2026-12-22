## 1. Authorised reads

- [x] 1.1 Add a scoped owner selector and preference to WeeklyEditor and EditorAccess with restricted and empty grant tests.
- [x] 1.2 Send actual WeekRequest bodies for Dan, Seb and Andi through the real HTTP policy and verify changed selections, extra variables, denied owners and missing browser protections fail.
- [x] 1.3 Map validated generated weeks to ConnectedWeek and immutable Save bases, testing exact revisions, client joins, ticket numbers, nullable allocations and readiness against server records.

## 2. Compatible writes

- [x] 2.1 Extend shared command and conflict codecs and DayEdits parsing with optional target project, affected ticket revisions and explicit link transfers.
- [x] 2.2 Test legacy command restoration, omission, explicit null, empty membership and transfer conflicts on JVM and WasmJS.
- [x] 2.3 Enforce grants on Save and replay and compare original affected dependencies while allowing unrelated changes on a valid day.
- [x] 2.4 Implement atomic project correction and same-day link movement with tests for stale dependencies, incompatible clients, rollback, duplicate links, readiness and single revision advancement.
- [x] 2.5 Guard ticket deletion across all persisted dates and test out-of-week references and concurrent attachment.

## 3. Connected browser

- [x] 3.1 Wire owner discovery and authenticated byte delivery to WeekRequest and gate results on the active selection, covering stale, partial, mismatched and expired-session responses.
- [x] 3.2 Replace JSON access in the timeline and drafts and check each owner's precision, empty days, unscheduled work, historical projects and exact totals.
- [x] 3.3 Use DaySave for create, correct, boundary and delete and add project correction and link transfer controls with explicit clearing.
- [x] 3.4 Retain uncertain requests and handle invalid, conflicting and accepted outcomes separately, testing lost replies, restart replay and concurrent Wicket edits without allocation loss.

## 4. Retire the transitional read

- [x] 4.1 Remove Week from the browser, viewer and allowlist, prove rejection and update GraphiQL examples, deployment guidance and affected schema snapshots and checks.
- [x] 4.2 Exercise the deployed connected editor for all three owners and launch the standalone sample with Causeway stopped.
- [x] 4.3 Run backend and contract Maven checks, shared JVM and WasmJS tests, Web tests and bundle build, and Android debug assembly and unit tests for shared compatibility.
