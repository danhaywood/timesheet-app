# Commit and Branch Naming Guidance

These guidelines define the preferred branch naming and commit message format.


## Feature Branch Naming

Use a short lowercase description with hyphens, for example `edit-timesheet-entry`.
For issue branches, use the issue number or key, optionally followed by the description, for example `42-edit-timesheet-entry` or `TIME-42`.

## Commit Summary Format

On issue branches, prefix the summary with the issue number or key (`42: ` or `TIME-42: `). Omit the prefix on other branches, including `main`.

- The description completes the sentence *"This patch, if applied, ..."*, so use the
  third-person present tense: **"makes"**, **"adds"**, **"fixes"**, **"removes"**, **"bumps"**.
- Do not use past tense ("made", "added") or imperative ("make", "add"); keep it lower-case after
  the colon and omit a trailing period.

When the current branch does **not** match that feature branch convention, omit the prefix and use only the summary text.


### Summary Writing Rules

1. Write the summary in **present tense** so it reads naturally as a completion of:
   `this patch, if applied, ...`
2. Keep the summary line within **72 characters**, including any `TIME-42: ` prefix.
3. Make the summary specific enough that future automation or reviewers can understand the change at a glance.

Examples:

```
42: makes timesheet entries editable
TIME-42: adds a weekly total
fixes rounding in the daily total
```

### Change-Kind Tag

When work is committed as single-kind commits (see *Reviewable implementation commits* in
`openspec-workflow.md`), the summary carries the kind straight after the work item prefix:

```
<issue>: (<kind>) <present-tense description>
```

| Tag          | Kind of commit                                                                                     |
|--------------|----------------------------------------------------------------------------------------------------|
| `(refactor)` | restructures existing code (extract, move, rename) with **no** change in behaviour                  |
| `(new)`      | adds new functionality (a composable, function or screen) without changing existing behaviour       |
| `(change)`   | changes existing behaviour, including UI layout, app-wide handlers and what an existing action does |

- The tag counts towards the 72 characters.
- Parentheses, not brackets, so the tag can't be mistaken for a CI tag such as `[skip]`.
- Workflow commits (planning artifacts, task ticks, spec sync, archive) carry no kind tag.
- Start the body with a line that restates the kind, and for `(new)` whether it is used yet, eg
  `Refactoring, no change in behaviour.`, `Addition, not yet used.` or `Behaviour change.`

Examples:

```
42: (refactor) extracts the entry editor
42: (new) adds a duration picker
42: (change) uses the duration picker in the entry editor
```

## CI Tags

This project has no configured CI skip tag. Omit CI tags on workflow and implementation commits.

## Commit Body

The commit body is optional, but if present, it should provide additional context or explanation for the change.

When a body is present:

1. Leave a **blank line** between the summary and the body.
2. Use the body to explain useful context, what changed, or why the change was needed.
3. Keep the body focused on information that does not fit cleanly in the summary.

Example:

```text
TIME-42: adds commit naming guidance

Documents the feature branch pattern and the commit summary prefix rule
for Timesheet App contributors.
```
