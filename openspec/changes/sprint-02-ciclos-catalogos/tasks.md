# Tasks: Sprint 2 - Ciclos Financieros y Catálogos

## 1. Esquema de Consultas en `:core:database`

- [x] 1.1 Crear `cycle/cycle.sq` con consultas operativas (`status = 'ACTIVE'`), actualización de fechas/estado/borrado lógico con optimistic locking (`version = version + 1`) y consulta de `app_settings`.
- [x] 1.2 Crear `accounting/category.sq` y `accounting/payment_method.sq` con consultas operativas, validación de hijas/transacciones, cascada de presupuestos en ciclos `OPEN` y optimistic locking.

## 2. Contexto `:features:cycle` (`domain`, `data`, `ui`)

- [x] 2.1 Crear módulos `:features:cycle:domain`, `:features:cycle:data` y `:features:cycle:ui` y registrarlos en `settings.gradle.kts`.
- [x] 2.2 Implementar `Cycle`, `CutoffCalculator` (`MONTHLY` y `SEMIMONTHLY` con *clamp* y bisiestos), `CycleContinuityService` (`verifyContinuity()`, ajuste de inicio/fin), `CycleSnapshotProvider` y UseCases (`EnsureCyclesUseCase`, `AdjustCycleDatesUseCase`, `CloseCycleUseCase`, `DeleteLastCycleUseCase`, `ChangeCutoffDayUseCase`).
- [x] 2.3 Implementar `CycleRepositoryImpl`, `CycleMapper` y `CycleSnapshotProviderImpl` en `:features:cycle:data`.
- [x] 2.4 Implementar `CycleContract`, `CycleViewModel` y `CycleScreen` en `:features:cycle:ui` (ver ciclos, ajustar fechas, cerrar ciclo, cambiar configuración de corte).
- [x] 2.5 Escribir tests deterministas (`FakeClockProvider`, 29 feb, 28/30/31, DST), property-based tests de `CutoffCalculator`/continuidad y tests de contrato Dominio-vs-Triggers.

## 3. Catálogos de `:features:accounting` (`domain`, `data`, `ui`)

- [x] 3.1 Crear módulos `:features:accounting:domain`, `:features:accounting:data` y `:features:accounting:ui` y registrarlos en `settings.gradle.kts`.
- [x] 3.2 Implementar `Category`, `PaymentMethod`, repositorios y UseCases auditados (crear, editar, activar/inactivar, eliminar lógicamente con cascada).
- [x] 3.3 Implementar `CategoryRepositoryImpl`, `PaymentMethodRepositoryImpl` y mappers en `:features:accounting:data`.
- [x] 3.4 Implementar pantallas MVI (`CategoryContract`/`CategoryViewModel`/`CategoryScreen` y `PaymentMethodContract`/`PaymentMethodViewModel`/`PaymentMethodScreen`) en `:features:accounting:ui`.
- [x] 3.5 Escribir tests unitarios y de contrato Dominio-vs-Triggers para profundidad de categorías, coherencia de tipo y transiciones terminales.

## 4. Cableado en `:shared` y Verificación Final

- [x] 4.1 Cablear Koin DI y navegación principal en `:shared` (Ciclos, Categorías, Medios de Pago, Diagnóstico Local) asegurando `EnsureCyclesUseCase` tras Onboarding/arranque.
- [x] 4.2 Ampliar `KonsistArchitectureTest` para validar R1, R2, R4, R5, R6, R8 y R12 en los nuevos módulos `:features:*`.
- [x] 4.3 Compilar y ejecutar pruebas: `./gradlew :androidApp:compileDebugSources compileKotlinIosSimulatorArm64 :features:cycle:domain:testAndroidHostTest :features:accounting:domain:testAndroidHostTest :core:database:testAndroidHostTest :shared:testAndroidHostTest`.
- [x] 4.4 Validar `openspec validate sprint-02-ciclos-catalogos`.
