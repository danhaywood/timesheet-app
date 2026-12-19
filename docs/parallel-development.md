# Android and Causeway in parallel

Keep Android in the current checkout and use a sibling Git worktree for the [backend](../backend/).
Each checkout contains the whole repository with its own branch, working files and index.
Commits and branch names are shared.

## Start from a common revision

Use a clean revision that includes the archived monorepo move and no active OpenSpec proposal.
Run these checks from the original worktree root before starting either track.

```sh
git status -sb
git worktree list
openspec list --json
```

If the branch and sibling directory are unused, create the second checkout once.

```sh
git worktree add -b causeway-backend ../timesheet-backend HEAD
git worktree list
```

If Android work has already started, substitute the completed layout commit for `HEAD` to avoid inheriting an active proposal.
Reuse an existing backend worktree at its listed path instead of creating another.

## Choose the checkout

Start each agent session at the corresponding worktree root.
Check the path, branch and active proposal before editing.

```sh
git rev-parse --show-toplevel
git status -sb
openspec list --json
```

- In the original checkout, open `android/` in Android Studio and run the [Android checks](android-agent-workflow.md) there.
- In the sibling checkout, develop Apache Causeway under `backend/` with its own Maven build when introduced.
  Work on the web domain can proceed before agreeing on the synchronization API.

Keep one active OpenSpec change per worktree and use distinct change names.
Run OpenSpec at each checkout's root.
Agree who edits the [shared contract](../contract/) and coordinate changes to shared guidance, roadmap and specifications.
Archive each change on its own branch before integrating it.
Review overlapping edits together, validate the combined specifications and follow the [verification rules](../AGENTS.md#verification-by-scope) for affected applications.
