---
name: openspec-apply-change
description: Implement tasks from an OpenSpec change. Use when the user wants to start implementing, continue implementation, or work through tasks.
license: MIT
compatibility: Requires openspec CLI.
metadata:
  author: openspec
  version: "1.0"
  generatedBy: "1.6.0"
---

Implement tasks from an OpenSpec change.

## Local Workflow Customizations

Write Markdown prose with one sentence per source line.

The steps labeled **Local Customization** are repository-specific additions layered on top of the upstream OpenSpec skill. Keep them grouped when merging future upstream updates so the local workflow policy stays easy to review and reapply.

**Store selection:** If the user names a store (a store is a standalone OpenSpec repo registered on this machine) or the work lives in one, run `openspec store list --json` to discover registered store ids, then pass `--store <id>` on the commands that read or write specs and changes (`new change`, `status`, `instructions`, `list`, `show`, `validate`, `archive`, `doctor`, `context`). Other commands do not take the flag. Hints printed by commands already carry the flag; keep it on follow-ups. Without a store, commands act on the nearest local `openspec/` root.

**Input**: Optionally specify a change name. If omitted, check if it can be inferred from conversation context. If vague or ambiguous you MUST prompt for available changes.

**Steps**

1. **Select the change**

   If a name is provided, use it. Otherwise:
   - Infer from conversation context if the user mentioned a change
   - Auto-select if only one active change exists
   - If ambiguous, run `openspec list --json` to get available changes and use the user input tool to let the user select

   Always announce: "Using change: <name>" and how to override (e.g., `$openspec-apply-change <other>`).

2. **Check status to understand the schema**
   ```bash
   openspec status --change "<name>" --json
   ```
   Parse the JSON to understand:
   - `schemaName`: The workflow being used (e.g., "spec-driven")
   - `planningHome`, `changeRoot`, and `actionContext`: planning scope and edit constraints
   - Which artifact contains the tasks (typically "tasks" for spec-driven, check status for others)

3. **Local Customization: consolidate the planning work into one proposal commit before apply**

   Inspect git status and the commits at the branch tip before implementation begins, and follow *Proposal Commit* in `.agents/standards/openspec-workflow.md`:

   - Squash the run of unpushed, planning-only commits at the tip (the change's directory and `openspec/planned-changes/`: proposal drafts, promotion, roadmap and artifact revisions), together with any uncommitted planning edits, into one `[<issue>: ]proposes <change-name>` commit (`git reset --soft <commit below the run>`, then commit).
   - Stop the run at a commit that touches code, an earlier change's archive, a merge, or anything already pushed.
   - If the run is already a single commit and nothing is uncommitted, continue.
   - If unrelated uncommitted work would be swept into that commit, pause and ask the user how to proceed rather than bundling unrelated changes.
   - This is a phase-boundary checkpoint only: afterwards the change reads as the proposal commit followed by the implementation commits of the next steps.

4. **Get apply instructions**

   ```bash
   openspec instructions apply --change "<name>" --json
   ```

   This returns:
   - `contextFiles`: artifact ID -> array of concrete file paths (varies by schema - could be proposal/specs/design/tasks or spec/tests/implementation/docs)
   - Progress (total, complete, remaining)
   - Task list with status
   - Dynamic instruction based on current state

   **Handle states:**
   - If `state: "blocked"` (missing artifacts): show message, suggest resuming steps 7 and 8 of `$openspec-propose` for the existing change
   - If `state: "all_done"`: congratulate, suggest archive
   - Otherwise: proceed to implementation

5. **Read context files**

   Read every file path listed under `contextFiles` from the apply instructions output.
   The files depend on the schema being used:
   - **spec-driven**: proposal, specs, design, tasks
   - Other schemas: follow the contextFiles from CLI output

6. **Show current progress**

   Display:
   - Schema being used
   - Progress: "N/M tasks complete"
   - Remaining tasks overview
   - Dynamic instruction from CLI

7. **Implement tasks (loop until done or blocked)**

   For each pending task:
   - Show which task is being worked on
   - If a task is a workflow/meta action (for example commit, spec sync, or archive), treat it as invalid task content, call it out, and do not execute it as implementation work
   - Make the code changes required
   - Keep changes minimal and focused
   - Mark task complete in the tasks file: `- [ ]` → `- [x]`
   - Continue to next task

   **Pause if:**
   - Task is unclear → ask for clarification
   - Implementation reveals a design issue → suggest updating artifacts
   - Error or blocker encountered → report and wait for guidance
   - User interrupts

8. **Local Customization: commit the implementation as reviewable, single-kind commits**

   Follow *Reviewable Implementation Commits* in `.agents/standards/openspec-workflow.md` and the change-kind tag in `.agents/standards/commit-messages.md`. In short:

   - Each commit is exactly one of `(refactor)` (no behaviour change), `(new)` (new functionality, possibly not yet used) or `(change)` (changes existing behaviour), tagged straight after the optional issue prefix, e.g. `42: (new) adds a duration picker`. The body's first line restates the kind.
   - Order the commits by dependency, keep each one compiling with its tests, and split mixed edits to one file into intermediate versions.
   - Commit as each self-contained piece is finished, or plan the split once the tasks are done; either way, check every commit compiles (`git rebase <base> --exec <script>`) and the tip's tree is the one tested.
   - Tick tasks and update planning artifacts in a separate workflow commit, without a kind tag. Omit CI tags as described in `.agents/standards/commit-messages.md`.
   - While the branch is unpushed, fold follow-up fixes into the commit they belong to; never rewrite pushed history unless the user asks.

9. **Local Customization: write the manual testing pack**

   Write `manual-tests.md` in the change directory (next to `tasks.md`), as described in *Manual Testing Pack* in `.agents/standards/openspec-workflow.md`: setup, then numbered `MT-n` scenarios tied to spec requirements, each self-contained in a given/when/then form so it can be checked independently (given: concrete data, with a query that finds it where appropriate; when: the steps; then: what to check and the expected result, optionally with a query or script to check it; blank `Result:`), and coverage of every requirement and every `(change)` commit. Mark expectations not checked in the running app as *unverified*. With every later change (including follow-up fixes), review the pack: update it only where a scenario's given, when or then no longer holds, or coverage needs a new scenario; otherwise leave it alone and report "manual tests: reviewed, no change needed". Commit it, when changed, in the workflow commit with the task ticks.

10. **On completion or pause, show status**

   Display:
   - Tasks completed this session
   - Overall progress: "N/M tasks complete"
   - If all done: suggest archive
   - If paused: explain why and wait for guidance

**Output During Implementation**

```
## Implementing: <change-name> (schema: <schema-name>)

Working on task 3/7: <task description>
[...implementation happening...]
✓ Task complete

Working on task 4/7: <task description>
[...implementation happening...]
✓ Task complete
```

**Output On Completion**

```
## Implementation Complete

**Change:** <change-name>
**Schema:** <schema-name>
**Progress:** 7/7 tasks complete ✓

### Completed This Session
- [x] Task 1
- [x] Task 2
...

Manual testing pack: <changeRoot>/manual-tests.md (N scenarios)

All tasks complete! Ready to archive this change.
```

**Output On Pause (Issue Encountered)**

```
## Implementation Paused

**Change:** <change-name>
**Schema:** <schema-name>
**Progress:** 4/7 tasks complete

### Issue Encountered
<description of the issue>

**Options:**
1. <option 1>
2. <option 2>
3. Other approach

What would you like to do?
```

**Guardrails**
- Keep going through tasks until done or blocked
- Always read context files before starting (from the apply instructions output)
- Before entering apply, consolidate the change's unpushed planning commits and uncommitted planning edits into one proposal commit
- Commit the implementation as single-kind `(refactor)` / `(new)` / `(change)` commits, each compiling, with task ticks and artifact updates in a separate workflow commit, which is `[skip]` only if the code below it is already pushed
- Never rewrite pushed history (to split or retitle commits) unless the user asks
- Leave a current `manual-tests.md` in the change directory before reporting apply complete
- Do not treat commit/sync/archive workflow actions as implementation tasks
- If task is ambiguous, pause and ask before implementing
- If implementation reveals issues, pause and suggest artifact updates
- Keep code changes minimal and scoped to each task
- Update task checkbox immediately after completing each task
- Pause on errors, blockers, or unclear requirements - don't guess
- Use contextFiles from CLI output, don't assume specific file names

**Fluid Workflow Integration**

This skill supports the "actions on a change" model:

- **Can be invoked anytime**: Before all artifacts are done (if tasks exist), after partial implementation, interleaved with other actions
- **Allows artifact updates**: If implementation reveals design issues, suggest updating artifacts - not phase-locked, work fluidly
