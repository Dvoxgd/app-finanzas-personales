# core-model Specification

## Purpose
TBD - created by archiving change sprint-01-nucleo-onboarding. Update Purpose after archive.

## Requirements

### Requirement: Checked Integer Money Arithmetic
The `:core:model` module MUST represent monetary amounts strictly as 64-bit integers (`Long`) in minor units via `Money(minor: Long, currency: CurrencyCode)` with `MAX_MINOR = 100_000_000_000_000L` and MUST NOT use `Double`, `Float`, or `BigDecimal`.

#### Scenario: Addition and Subtraction with Matching Currency
- **Given** two `Money` instances with the same `CurrencyCode` (`PEN`, exponent 2) and amounts `80050L` and `19950L`.
- **When** they are added using checked arithmetic.
- **Then** the result is `AppResult.Success(Money(100000L, CurrencyCode.PEN))`.

#### Scenario: Currency Mismatch Rejection
- **Given** a `Money` in `PEN` and a `Money` in `USD`.
- **When** an arithmetic or comparison operation is attempted.
- **Then** it fails with `DomainError.CurrencyMismatch`.

#### Scenario: Overflow Detection
- **Given** a `Money` near `Long.MAX_VALUE` or exceeding `Money.MAX_MINOR`.
- **When** an addition or multiplication overflows.
- **Then** the operation returns `AppResult.Failure(DomainError.MoneyOverflow)` without wrapping around.

### Requirement: Half-Even Banking Rounding
The `:core:model` module MUST implement `RoundingHalfEven.divide(n: Long, d: Long): Long` using exact integer comparison (`r` against `d - r`).

#### Scenario: Exact Half-Way Ties Round to Even
- **Given** a division with an exact `x.5` tie (e.g., `5 / 2` and `7 / 2` vs `3 / 2`).
- **When** `RoundingHalfEven.divide` is invoked.
- **Then** `5 / 2` returns `2L`, `7 / 2` returns `4L`, and `3 / 2` returns `2L`.

### Requirement: CycleFrequency Configuration Rules
The `:core:model` module MUST define `CycleFrequency` (`MONTHLY`, `SEMIMONTHLY`) enforcing `1 <= day1 <= 27` and `day1 < day2 <= 31` for `SEMIMONTHLY`.

#### Scenario: Valid Semimonthly Cutoff Days
- **Given** `CycleFrequency.SEMIMONTHLY` with `day1 = 13` and `day2 = 24`.
- **When** the configuration is validated.
- **Then** the validation succeeds.

#### Scenario: Invalid Semimonthly Cutoff Days
- **Given** `CycleFrequency.SEMIMONTHLY` with `day1 = 29` or `day1 >= day2`.
- **When** the configuration is validated.
- **Then** the validation fails with `DomainError.Validation`.
