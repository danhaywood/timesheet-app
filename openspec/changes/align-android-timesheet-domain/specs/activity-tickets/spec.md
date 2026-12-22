## ADDED Requirements

### Requirement: Preserve retained ticket allocations

Android SHALL keep the identity, server reference and nullable allocated seconds of each retained link through unrelated edits.
New tags SHALL start with an unspecified amount.

#### Scenario: Edit only notes

- **WHEN** a user edits notes and reopens an activity with one 3600-second allocation and one unspecified amount
- **THEN** both link IDs, ticket references, revisions and respective amounts survive unchanged

#### Scenario: Shorten a fully allocated activity

- **WHEN** an activity requiring a complete breakdown is shortened below its allocated total
- **THEN** the save succeeds with the original links and amounts and the activity is no longer ready for export
