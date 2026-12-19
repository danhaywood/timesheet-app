## Context

The root Gradle settings include only `:app`.
The terminal guide assumes that the wrapper, local SDK configuration and APK paths are relative to the repository root.
The [proposal](proposal.md) brings activity 16 forward so two agents can work from the same baseline with independent checkouts.

## Goals / Non-Goals

- Preserve Android behaviour and keep its build self-contained.
- Give the backend a place to start while Android development continues in the current worktree.
- Defer Maven scaffolding, shared wire formats, deployment, CI and synchronization.

## Decisions

### Keep a complete build in each application directory

Move the tracked contents of `app/` and `gradle/`, both Gradle wrapper launchers, `settings.gradle.kts`, `build.gradle.kts` and `gradle.properties` together into `android/`.
Preserve the executable wrapper, version catalog, JDK criteria and module paths.
A root wrapper or aggregate build would introduce a second entry point and couple otherwise independent toolchains.
Use short tracked READMEs to reserve `backend/` and `contract/` in fresh clones.
Backend code can start with the web domain before activity 15 settles the wire contract.
Contract-dependent parts of activities 17 and 18 still depend on that agreement.

### Keep OpenSpec and Git operations at the worktree root

Retain one versioned set of `openspec/`, `.agents/`, `.codex/`, `AGENTS.md`, `.gitignore` and `docs/` per checkout.
Document opening `android/` as the Gradle project and running agent and OpenSpec commands from its Git root.
Separate OpenSpec stores for each build would duplicate guidance and complicate changes spanning both applications.
Use one active change per checkout, distinct change names and a single owner for any shared contract edit.
Run checks for the projects a change affects, including both consumers when shared changes affect both.
Backend verification commands belong with its future build.

### Branch after the layout is shared

Start both tracks from a revision containing the archived reorganisation and no active change.
From the current checkout at that revision, a developer can use the following example with an unused branch and sibling path.

```sh
git worktree list
git worktree add -b causeway-backend ../timesheet-backend HEAD
```

Keep Android here and open the sibling checkout for backend work.
Each worktree contains the whole repository and its own index and working files.
Use the worktree root for each agent session and check the branch before editing.
Avoid branching from an active Android proposal because that would copy it into the backend checkout.
Integrate completed changes after archiving them on their respective branches and reconcile shared roadmap or specification edits before merging.
A permanent backend worktree is a developer choice and is outside this change.

## Risks / Trade-offs

- A root IDE project or old Gradle cache can mask broken paths → verify a fresh checkout and open `android/` in Android Studio.
- Local SDK paths differ by checkout → use `ANDROID_HOME` or an ignored `android/local.properties` and leave existing private files intact.
- Shared guidance can drift → check live instructions and root-relative build examples, keeping archived records historical.
- Parallel branches can edit the same shared file → coordinate ownership and review the combined diff before integrating.

## Migration Plan

Relocate tracked build inputs together, update live guidance and verify the Android baseline before splitting development.
Use a disposable worktree to check isolation without touching existing worktrees or creating a permanent branch.
If relocation fails, revert the layout and corresponding guidance together and reopen the original project root.
