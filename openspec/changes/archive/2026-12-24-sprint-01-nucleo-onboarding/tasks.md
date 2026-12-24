# Tasks: Sprint 1 - Núcleo Financiero, BD Cifrada y Onboarding

## 1. `:core:model` y `:core:common`

- [x] 1.1 Implementar Value Objects puros en `:core:model` (`CurrencyCode`, `Money` con aritmética verificada, `BasisPoints`, `RoundingHalfEven`, `DateRange`, `CycleFrequency`, enums de estado y `@JvmInline` IDs).
- [x] 1.2 Escribir *property-based tests* (Kotest Property) y tests unitarios para `Money` (desborde, moneda distinta), `RoundingHalfEven` (empates `x.5`, monotonicidad) y `CycleFrequency`.
- [x] 1.3 Implementar abstracciones en `:core:common` (`AppResult`, `DomainError`, `ClockProvider`, `TimeZoneProvider`, `IdGenerator` UUIDv7, `TransactionRunner`, `AuditRecorder`, `CoroutineDispatchers`) y sus Fakes de test.

## 2. `:core:database` (SQLDelight + SQLCipher)

- [x] 2.1 Configurar plugin SQLDelight en `:core:database` y escribir `1.sq` completo (§8.3 y §8.5) con `CycleFrequency` en `app_settings` y todos los triggers `ERR_*` materializados.
- [x] 2.2 Implementar `DriverFactory` (Android con `sqlcipher-android` + iOS nativo) aplicando `PRAGMA key` primero y luego los PRAGMAs obligatorios.
- [x] 2.3 Implementar `SqlErrorMapper`, `TransactionRunnerImpl`, `AuditRecorderImpl` y `SeedDefaultsUseCase` idempotente.
- [x] 2.4 Escribir tests para todos los códigos `ERR_*` de triggers, test de `TransactionRunner` (rollback y anidamiento) y test de idempotencia de `SeedDefaultsUseCase`.

## 3. `:core:designsystem`, DI y Pantallas MVI (Onboarding + Diagnóstico Local)

- [x] 3.1 Implementar tokens UI, tema adaptativo Material3/Cupertino, `MoneyTextField` (sin `Double`/`Float`) y `AlertBanner` en `:core:designsystem`.
- [x] 3.2 Configurar Koin DI en `:shared` y crear las pantallas MVI (`Contract`, `ViewModel`, `Screen`) de **Onboarding** y **Diagnóstico Local**.
- [x] 3.3 Escribir tests de `ViewModel` con Turbine para Onboarding y Diagnóstico Local.

## 4. Verificación y Cierre

- [x] 4.1 Compilar y verificar en Android e iOS (`./gradlew :androidApp:compileDebugSources compileKotlinIosSimulatorArm64`).
- [x] 4.2 Ejecutar todas las pruebas unitarias, property-based y Konsist (`./gradlew testDebugUnitTest :shared:testAndroidHostTest`).
- [x] 4.3 Validar `openspec validate sprint-01-nucleo-onboarding`.
