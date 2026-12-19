# OpenSpec Workflow Guidance

## Markdown style

Write Markdown prose with one sentence per source line.
Use a single newline between sentences in a paragraph and a blank line between paragraphs.
Indent continuation lines within list items and keep Markdown table rows intact.

These guidelines apply **only when a repository chooses to use OpenSpec**. They do not require OpenSpec as the default workflow for all work in the repository.

## Workflow Rules

1. Keep **one active change per worktree**.
   Archive the current change before starting a new proposal.
2. Treat **phase boundaries as commit checkpoints**:
   - commit proposal/planning artifacts before moving into apply, consolidated into a single proposal commit (see *Proposal Commit* below)
   - commit before archive actions when the change has relevant uncommitted work
   - commit again after spec sync and archive actions complete
3. OpenSpec **implementation tasks must stay implementation-only**:
   - do not include workflow actions such as git commits, spec sync, archive, or running propose/apply/archive commands as tasks
4. During archive, **always sync delta specs into main specs**. Do not skip sync as part of the normal archive path.
5. Commit the synced specs in `openspec/specs/` and the completed change in `openspec/changes/archive/` together. Keep both directories under version control. Read the current specs and archived changes when planning later work. Leave unrelated drafts in `openspec/planned-changes/` intact. Omit CI tags on workflow commits.
6. During archive, if there is only one active change, **use it without prompting**.
7. During archive, if tasks remain incomplete, **ask for confirmation** before proceeding.
8. Before archive, run the checks for affected projects listed in `AGENTS.md` unless the user declines.
   Report any checks that could not run.
   If the build or tests fail, **ask for confirmation** before proceeding with the archive.
9. During apply, **commit the implementation as reviewable, single-kind commits** (see below).
10. During apply, **write a manual testing pack** in the change directory (see below).
11. Before starting a **new** proposal or a **fresh** oneshot run, prefer a **session compact** when the thread is long or has drifted topics. Keep this conditional (not mandatory): if there are unresolved decisions or blockers that are not yet captured in OpenSpec artifacts, capture those first, then compact.

## Reviewable Implementation Commits

So that a change can be reviewed commit by commit, apply commits the implementation as a series of commits, each of exactly one kind, tagged in its summary as described in `commit-messages.md`:

- `(refactor)`: restructures existing code (extract, move, rename) with no change in behaviour.
- `(new)`: adds new functionality without changing existing behaviour. It may be unused until a later commit wires it in.
- `(change)`: changes existing behaviour, including wiring a `(new)` piece into an existing path, UI layout, app-wide handlers, and anything that alters what existing code writes or publishes.

Rules:

1. **Order by dependency**: the refactorings a change needs first, then additions, then the behaviour changes that use them. Interleave where a later addition depends on an earlier behaviour change.
2. **Every commit compiles**, including test sources, and ships the tests for what it adds or changes.
3. **Split mixed edits to one file** into intermediate versions rather than mixing kinds in one commit (eg extract a method in a `(refactor)`, then change its pattern in a `(change)`).
4. **Planning artifacts and task ticks** go in a separate workflow commit (no kind tag), not in the code commits. Omit CI tags.
5. **Follow-up fixes**: while the branch is unpushed, fold a fix into the commit it belongs to; once pushed, add a new commit of the right kind. Rewrite pushed history only when the user asks.
6. **Check before finishing**: compile affected builds at every commit, for example on Android with `git rebase <base> --exec 'cd android && ./gradlew :app:assembleDebug :app:compileDebugUnitTestKotlin'` (the exec runs under `sh`, so use a script for anything shell-specific), and confirm the tip's tree is what was tested.

## Proposal Commit

So that a change reads as one proposal commit followed by its implementation commits, apply starts by consolidating
the planning work into **one commit**:

1. **What gets consolidated**: the run of commits at the branch tip that touch only OpenSpec planning files (the
   change's directory under `openspec/changes/`, and `openspec/planned-changes/`, eg promoting a draft or revising the
   roadmap during explore), plus any uncommitted planning edits. The run stops at the first commit below that:
   - touches anything outside `openspec/` (code, build, docs), or
   - belongs to an earlier change's archive (it touches `openspec/changes/archive/` or `openspec/specs/`), or
   - is a merge, or
   - is already pushed (`git branch -r --contains <sha>` lists a remote branch); never rewrite pushed history unless the
     user asks.
2. **How**: with a clean tree apart from planning files, `git reset --soft <commit below the run>` and commit once.
3. **Message**: `[<issue>: ]proposes <change-name>`, with a body listing the consolidated summaries if there was more
   than one. It is a workflow commit: no kind tag, and no CI tag per *CI Tags* in `commit-messages.md`.
4. If the run is a single commit and nothing is uncommitted, leave it as it is.
5. If the run would include unrelated work, eg roadmap edits for a different programme that the user wants kept
   separate, ask before consolidating.

## Manual Testing Pack

Apply also writes `manual-tests.md` in the change directory, next to `proposal.md`, `design.md` and `tasks.md`, so that someone other than the implementer can check the change by hand. It isn't an OpenSpec schema artifact; the CLI ignores it.

Contents:

1. **Setup**: the affected project, prerequisites, launch instructions and sample data.
   For Android include the Android Studio project directory and emulator or device API level.
   Shared tooling the scenarios use (how to run a query, a script or query that dumps the result for comparison) goes here once, rather than in every scenario.
2. **Scenarios**, numbered `MT-1`, `MT-2`, …, each self-contained so it can be checked on its own, in any order, without reading the others. Each has:
   - the spec requirement or scenario it covers;
   - **Given**: the data to use, with concrete examples (ids, references, URLs) and what makes them suitable. Where the data comes from a database, give a query that finds it (eg the top few matching records), because data drifts; say which database and date the examples came from. Include any setup the data needs.
   - **When**: the steps to run.
   - **Then**: what to check, and the expected result, as concretely as the data allows (eg the expected values for the examples). Where it helps, provide a tool to check the result, such as a query or script that dumps it, so that the check is quick and repeatable (eg diffing the output of two builds).
   - a blank `Result:` line for the tester.

   Split a scenario when its parts need different data or steps (eg `MT-2a`, `MT-2b`), rather than bundling them.
3. **Coverage**: every spec requirement, and every `(change)` commit, has at least one scenario; say which scenarios also check that existing behaviour is unchanged.

Rules:

- Write it as the tasks are implemented.
- **Review it with every later change** during apply, including follow-up fixes after a review. Update it only where a scenario's given, when or then no longer holds, or where a new requirement or `(change)` commit needs a scenario it doesn't have. If the existing scenarios still hold, leave the file alone and say so when reporting the change (eg "manual tests: reviewed, no change needed"). The review is required; an edit isn't.
- Mark expectations the implementer hasn't checked in the running app as *unverified*.
- Commit it, when it has changed, in the workflow commit with the task ticks.
- After archive, the manual testing pack remains available at `openspec/changes/archive/<date>-<name>/manual-tests.md`.

## Reusable Skill Customization Pattern

The OpenSpec-derived skills in this repository carry local workflow behavior in clearly labeled sections named `Local Workflow Customizations`.

That convention exists to make future merges against upstream OpenSpec skill updates easier:

- upstream/base behavior remains recognizable
- repository-specific workflow rules stay grouped together
- maintainers can review or reapply local policy without hunting through the whole file

## Local maintenance

The customised skills and standards are ordinary files under `.agents/`. Preserve the local workflow sections when updating them.
