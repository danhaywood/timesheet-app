# Introduce shared Kotlin DTOs

[Activity 24c.2 on the roadmap](../README.md) · [Mobile sync plan](../synchronise-timesheets/proposal.md) · Outline proposal

## Scope

Build a standalone shared Kotlin Multiplatform library for the 24c.1 week format, JSON codecs and common validation.
Include it from both Gradle builds and check Kotlin plugin compatibility before choosing versions.
Keep Room, Compose, authentication storage and JVM-only dependencies outside common code.

## Demonstration

Decode and round-trip the same fixtures on JVM and WasmJS and compile the Android consumer.
Check the web build still runs without the Android SDK.
