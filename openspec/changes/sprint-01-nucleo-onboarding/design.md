# Design: Sprint 1 - Núcleo Financiero, BD Cifrada y Onboarding

## Context
El Sprint 1 materializa las capas base definidas en `docs/agents/architecture.md`, `docs/agents/domain-rules.md` y `docs/agents/persistence-sqldelight.md`, manteniendo la app compilable y navegable en Android e iOS.

## Goals / Non-Goals

**Goals:**
- Garantizar cero punto flotante (`Double`/`Float`) en dinero y porcentajes con aritmética verificada hasta `Money.MAX_MINOR = 100_000_000_000_000L` ($10^{14}$) y `RoundingHalfEven`.
- Configurar `app_settings` con `cycle_frequency` (`MONTHLY` / `SEMIMONTHLY`), `billing_cutoff_day` y `billing_cutoff_day_2` opcional.
- Materializar `1.sq` con todas las tablas de negocio, `audit_log`, `sync_*` y todos los triggers `ERR_*` explícitos para las 5 tablas de negocio (sin plantillas `T`/`E`).
- Implementar `DriverFactory` con SQLCipher aplicando `PRAGMA key` primero y luego `foreign_keys=ON`, `journal_mode=WAL`, `synchronous=NORMAL`, `secure_delete=ON`, `busy_timeout=5000`.
- Ensamblar Koin DI y navegación Compose Multiplatform en `:shared` para Onboarding y Diagnóstico Local.

**Non-Goals:**
- No implementar `CycleContinuityService` completo ni pantallas de transacciones o presupuestos.
- No implementar `BackupEnvelope` `.fpbk` ni clientes de Google Drive/Sheets.

## Decisions
1. **Aritmética Verificada y Half-Even (`:core:model`):** Todas las operaciones sobre `Money` validan moneda idéntica y desbordamiento devolviendo `AppResult.Failure(DomainError.MoneyOverflow)` o `CurrencyMismatch`.
2. **Esquema `app_settings` extendido para `CycleFrequency`:** Se incluyen `cycle_frequency TEXT NOT NULL DEFAULT 'MONTHLY' CHECK(cycle_frequency IN ('MONTHLY', 'SEMIMONTHLY'))` y `billing_cutoff_day_2 INTEGER CHECK(billing_cutoff_day_2 IS NULL OR (billing_cutoff_day_2 > billing_cutoff_day AND billing_cutoff_day_2 <= 31))`, además de validar `billing_cutoff_day <= 27` cuando `cycle_frequency = 'SEMIMONTHLY'`.
3. **Triggers Materializados:** En `1.sq`, los triggers `trg_<tabla>_terminal_deleted`, `trg_<tabla>_version_guard`, `trg_<tabla>_outbox_insert` y `trg_<tabla>_outbox_update` se escriben explícitamente para `cycles`, `categories`, `payment_methods`, `budgets` y `transactions`.

## Risks / Trade-offs
- **Riesgo:** Enlace de SQLCipher en iOS (`SPIKE-01`).
  - *Mitigación:* Configurar `DriverFactory` en `iosMain` aplicando `PRAGMA key` antes de cualquier otro PRAGMA y verificar en test de integración en simulador/host.
- **Rendimiento:** Consultas de diagnóstico y lectura inicial deben ejecutarse en `Dispatchers.IO` sin bloquear el hilo principal de Compose.
