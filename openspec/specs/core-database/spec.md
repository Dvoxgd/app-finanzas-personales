# core-database Specification

## Purpose
TBD - created by archiving change sprint-01-nucleo-onboarding. Update Purpose after archive.

## Requirements

### Requirement: Complete Baseline Schema and Integrity Triggers
The `:core:database` module MUST define the complete SQLDelight baseline schema (`1.sq`) with all business tables, `audit_log` append-only table, sync outbox tables, and all materialized `ERR_*` triggers.

#### Scenario: Physical Delete is Rejected by Triggers
- **Given** any business table (`cycles`, `categories`, `payment_methods`, `budgets`, `transactions`).
- **When** a physical `DELETE FROM` statement is executed.
- **Then** the database trigger aborts with `ERR_PHYSICAL_DELETE_FORBIDDEN` and `SqlErrorMapper` maps it to `DomainError.PhysicalDeleteForbidden`.

#### Scenario: Audit Log Immutability
- **Given** an existing row in `audit_log`.
- **When** an `UPDATE` or `DELETE` is attempted on `audit_log`.
- **Then** the database trigger aborts with `ERR_AUDIT_IMMUTABLE`.

### Requirement: Transactional Atomicity and Nested Execution
`TransactionRunnerImpl` MUST execute blocks atomically and join an outer transaction when nested, rolling back all changes on exception or rollback-marked `AppResult.Failure`.

#### Scenario: Rollback on Failure Inside Transaction
- **Given** an operation that inserts a record and then throws or triggers a failure inside `TransactionRunner.run`.
- **When** the block exits with failure.
- **Then** all prior writes in that transaction are rolled back.

### Requirement: Idempotent Default Seeding
`SeedDefaultsUseCase` MUST seed `app_settings`, default payment methods (`Efectivo`, `Otro`), adjustment system categories, and base categories idempotently within a single transaction.

#### Scenario: Repeated Execution Does Not Duplicate Defaults
- **Given** an already seeded database.
- **When** `SeedDefaultsUseCase` is invoked a second time.
- **Then** no duplicate rows are created and existing user settings are preserved.
