# Proposal: Sprint 2 - Ciclos Financieros y Catálogos

## Why
Con el núcleo bancario (`:core:model`, `:core:common`, `:core:database`) y el Onboarding operativos en Android e iOS, el siguiente paso es habilitar la estructura temporal y de clasificación del sistema: **Ciclos Financieros Personalizados** (mensuales y quincenales con continuidad sin huecos) y **Catálogos Contables** (Categorías/Subcategorías de máx. 2 niveles y Medios de Pago), con pantallas MVI funcionales en ambas plataformas.

## What Changes
- **In Scope:**
  - Queries `.sq` por contexto en `:core:database` (`cycle/cycle.sq`, `accounting/category.sq`, `accounting/payment_method.sq`).
  - `:features:cycle:{domain,data,ui}`: Agregado `Cycle`, `CutoffCalculator` (`MONTHLY` y `SEMIMONTHLY`), `CycleContinuityService`, `EnsureCyclesUseCase`, `AdjustCycleDatesUseCase`, `CloseCycleUseCase`, `DeleteLastCycleUseCase`, `ChangeCutoffDayUseCase`, `CycleSnapshotProvider`, `CycleRepositoryImpl`, `CycleContract`/`CycleViewModel`/`CycleScreen`.
  - `:features:accounting:{domain,data,ui}` (Catálogos): Agregados `Category` (máx. 2 niveles, cascada lógica que respeta ciclos `CLOSED`) y `PaymentMethod`, UseCases auditados, repositorios y pantallas MVI (`CategoryScreen`, `PaymentMethodScreen`).
  - `:shared`: Cableado Koin DI y navegación principal con pestañas/secciones entre **Ciclos**, **Categorías**, **Medios de Pago** y **Diagnóstico Local**.
- **Out of Scope:**
  - Registro/edición de transacciones y ajustes contables (Sprint 3).
  - Presupuestos y alertas reactivas (Sprint 4).
  - Exportación `.sql`/`.xlsx` y sincronización cloud (Sprints 5–6).

## Capabilities

### New Capabilities
- `cycles`: Gestión de ciclos financieros personalizados (`MONTHLY`/`SEMIMONTHLY`), continuidad sin huecos ni solapes, ajuste manual, cierre irreversible y eliminación del último ciclo.
- `catalogs`: Gestión de categorías/subcategorías (máx. 2 niveles con invariante de tipo y borrado en cascada) y medios de pago (`ACTIVE`/`INACTIVE`/`DELETED`).

### Modified Capabilities
<!-- Ninguna capacidad previa modificada -->

## Impact
- Crea los módulos `:features:cycle:{domain,data,ui}` y `:features:accounting:{domain,data,ui}` respetando estrictamente las reglas Konsist R1–R13.
- Aplica `ADR-005`, `ADR-007`, `ADR-008` y `ADR-009`.
