# Capability Spec: Financial Cycles

## ADDED Requirements

### Requirement: Cutoff Calculation for Monthly and Semimonthly Frequencies
`CutoffCalculator` MUST compute deterministic cycle start and end dates for both `CycleFrequency.MONTHLY` (clamping days `29..31` to the last day of short/leap months) and `CycleFrequency.SEMIMONTHLY` (`1 <= day1 <= 27`, `day1 < day2 <= 31`) without gaps or overlaps.

#### Scenario: Monthly Cutoff 31 Clamped in Leap and Non-Leap February
- **Given** `CycleFrequency.MONTHLY` with `day1 = 31`.
- **When** calculating the cycle starting in February 2027 (non-leap) and February 2028 (leap).
- **Then** the 2027 cycle runs `2027-02-28` to `2027-03-30` and the 2028 cycle runs `2028-02-29` to `2028-03-30`.

#### Scenario: Semimonthly Cutoff 13 and 24
- **Given** `CycleFrequency.SEMIMONTHLY` with `day1 = 13` and `day2 = 24`.
- **When** calculating cycles for November 2026.
- **Then** the first cycle runs `2026-11-13` to `2026-11-23` and the second runs `2026-11-24` to `2026-12-12`.

### Requirement: Cycle Continuity Invariant
All active cycles (`status != 'DELETED'`) ordered by `startDate` MUST satisfy `Cycle[i].endDate + 1 day = Cycle[i+1].startDate`. Only `CycleContinuityService` MAY modify cycle dates inside `TransactionRunner.run`.

#### Scenario: Adjusting Cycle End Date Updates Adjacent Open Cycle Atomically
- **Given** two contiguous `OPEN` cycles (`C1: 2026-11-13..2026-11-23` and `C2: 2026-11-24..2026-12-12`).
- **When** `CycleContinuityService` adjusts `C1.endDate` to `2026-11-22` (or extends to `2026-11-25`).
- **Then** `C2.startDate` is atomically updated to `C1.endDate + 1 day`, both are marked `isManualOverride = true`, and `verifyContinuity()` returns empty.

#### Scenario: Adjusting Adjacent to a Closed Cycle is Rejected
- **Given** a cycle whose adjacent cycle is `CLOSED`.
- **When** `CycleContinuityService` attempts to move the shared boundary.
- **Then** it fails with `DomainError.AdjacentCycleClosed` and rolls back.

### Requirement: Irreversible Cycle Closure and Safe Last-Cycle Deletion
`CloseCycleUseCase` MUST transition `OPEN` to `CLOSED` irreversibly (when `today > endDate` or `force = true`), and `DeleteLastCycleUseCase` MUST only soft-delete the chronologically last `OPEN` cycle with no active transactions or budgets.

#### Scenario: Deleting an Intermediate Cycle is Rejected
- **Given** three active cycles `C1`, `C2`, `C3`.
- **When** deletion of `C2` is requested.
- **Then** the use case fails with `DomainError.InvalidTransition` preserving continuity.
