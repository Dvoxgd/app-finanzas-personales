# Proposal: Sprint 1 - Núcleo Financiero, Base de Datos Cifrada y Onboarding

## Why
Con los cimientos y spikes de la Fase 0 archivados, es necesario construir el núcleo bancario inmutable (`:core:model`, `:core:common`, `:core:database` con SQLDelight + SQLCipher) y entregar desde el primer sprint una aplicación funcional visible en Android e iOS con Onboarding inicial (`CycleFrequency` `MONTHLY` / `SEMIMONTHLY`) y pantalla de Diagnóstico Local.

## What Changes
- **In Scope:**
  - `:core:model`: Value Objects puros (`Money`, `BasisPoints`, `CurrencyCode`, `RoundingHalfEven`, `DateRange`, `EntityStatus`, `CycleState`, `TransactionType`, `CycleFrequency`, `BudgetTargetType`, `PaymentMethodType` e IDs tipados `@JvmInline`).
  - `:core:common`: `AppResult`, `DomainError`, `ClockProvider`, `TimeZoneProvider`, `IdGenerator` (UUIDv7), `TransactionRunner`, `AuditRecorder`, `CoroutineDispatchers`.
  - `:core:database`: Esquema completo `1.sq` con todas las tablas y triggers `ERR_*` materializados, `DriverFactory` con SQLCipher y PRAGMAs obligatorios, `SqlErrorMapper`, `TransactionRunnerImpl`, `AuditRecorderImpl`, `SeedDefaultsUseCase` idempotente.
  - `:core:designsystem` y `:shared`: Tema adaptativo Material3/Cupertino, `MoneyTextField`, `AlertBanner`, Koin DI y pantallas MVI de Onboarding + Diagnóstico Local.
- **Out of Scope:**
  - Gestión avanzada de ciclos, creación/edición de transacciones, presupuestos, exportadores `.sql`/`.xlsx` y sincronización cloud (corresponden a Sprints 2–6).

## Capabilities

### New Capabilities
- `core-model`: Value Objects financieros con aritmética entera verificada, redondeo bancario Half-Even y configuración `CycleFrequency`.
- `core-database`: Shared Kernel SQLDelight cifrado con SQLCipher, triggers `ERR_*`, `TransactionRunner` anidado, auditoría append-only y siembra inicial idempotente.
- `onboarding-diagnostics`: Flujo de Onboarding inicial (moneda y frecuencia/días de corte) y pantalla de Diagnóstico Local en Android e iOS.

### Modified Capabilities
<!-- Ninguna capacidad previa modificada -->

## Impact
- Implementa el núcleo compartido sobre el que operarán todos los Bounded Contexts (`cycle`, `accounting`, `budgeting`) en los Sprints 2–6.
- Aplica los ADRs `ADR-001`, `ADR-002`, `ADR-005`, `ADR-006`, `ADR-007`, `ADR-008` y `ADR-009`.
