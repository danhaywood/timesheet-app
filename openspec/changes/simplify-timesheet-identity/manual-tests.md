# 24c.5a manual checks

## Setup

Use Java 21 at the worktree root, with Android Studio pointed at `android/` and an API 36 or 37 disposable emulator for device checks.
The initial checks use local fixtures and require no device, credentials or live database.
Runtime migration and editing behaviour remains *unverified*.

## MT-1 Independent catalogue initialisation

Covers stable catalogue identity and matching independent starter records.

**Given** the four clients and thirteen projects in [starters.tsv](../../../contract/identity/starters.tsv), including ECP’s two abbreviated codes.

**When** running `mvn -f backend/pom.xml -Dtest=AdministrationTest,BusinessKeysTest -Dsurefire.failIfNoSpecifiedTests=false test` and then `./gradlew :app:testDebugUnitTest --tests '*BusinessKeysTest'` from `android/`.

**Then** both initialisations match every row and BA-CM (MAINT) and BA-CM (ADMIN) resolve to BA-CM (MNT) and BA_CM (ADM) respectively.

Result:

## MT-2 Ticket number parsing

Covers canonical activity membership, interactive ticket entry and global ticket identity.

**Given** [examples.tsv](../../../contract/identity/examples.tsv) with literal 001, prefixed WI#001, numeric entry and Unicode expansion.

**When** running `mvn -f backend/pom.xml -Dtest=BusinessKeysTest -Dsurefire.failIfNoSpecifiedTests=false test` and then `./gradlew :app:testDebugUnitTest --tests '*BusinessKeysTest'` from `android/`.

**Then** literal membership retains both distinct numbers, interactive entry expands 001 once and invalid examples fail validation on both platforms.
The two-client example exercises duplicate key detection only.
Enforcement during catalogue writes remains *unverified*.

Result:

## MT-3 Historical time and retry data

Covers the source examples for preserving historical time and recovering offline work and retries.

**Given** the [legacy fixture](../../../contract/identity/legacy.json) for 20 December 2026, including a retired project, December preview, two pending edits and a stored receipt.

**When** running `mvn -f contract/pom.xml -Dtest=LegacyIdentityTest test` and inspecting the fixture’s days, pending rows and receipt.

**Then** the timed hour retains 3600 seconds and the retired project’s unscheduled eight hours have a 7200 and 21600 second breakdown.
The pending rows remain ordered, the inverse snapshot matches the waiting edit’s original and the receipt refers to the accepted operation.

Result:
