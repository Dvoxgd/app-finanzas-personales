# Design: Sprint 2 - Ciclos Financieros y Catálogos

## Context
El Sprint 2 implementa los dos primeros Bounded Contexts del sistema (`cycle` y la parte de catálogos de `accounting`), cumpliendo estrictamente la separación por módulos (`:domain`, `:data`, `:ui`) definida en `docs/agents/architecture.md` y las reglas de `docs/agents/domain-rules.md`.

## Goals / Non-Goals

**Goals:**
- Implementar `CutoffCalculator` puro para `CycleFrequency.MONTHLY` (día `1..31` con *clamp* de fin de mes) y `CycleFrequency.SEMIMONTHLY` (dos días configurables `1 <= day1 <= 27`, `day1 < day2 <= 31`).
- Garantizar la invariante `Cycle[i].endDate + 1 día = Cycle[i+1].startDate` mediante `CycleContinuityService` como único punto autorizado para modificar fechas, ordenando los `UPDATE` en SQLite para no disparar `ERR_CYCLE_OVERLAP` durante ajustes atómicos.
- Implementar `Category` (profundidad máx. 2, `child.type == parent.type`, inmutabilidad de tipo si tiene hijas/transacciones, borrado lógico en cascada que marca `DELETED` a hijas y presupuestos de ciclos `OPEN`, preservando ciclos `CLOSED`) y `PaymentMethod`.
- Entregar pantallas MVI (`UiState` `@Immutable`, `Intent` sellado, `SideEffect` por `Channel`) en Compose Multiplatform para Ciclos, Categorías y Medios de Pago.

**Non-Goals:**
- No implementar `Transaction` ni `CycleLookupAdapter` en `:integration` (corresponde al Sprint 3).
- No implementar `Budget` ni `BudgetEvaluationEngine` (corresponde al Sprint 4).

## Decisions
1. **Orden de `UPDATE` en `CycleContinuityService`:** Para evitar que `trg_cycles_no_overlap_update` aborte durante un ajuste atómico:
   - Al acortar el fin de un ciclo (`newEnd < oldEnd`), primero se actualiza el ciclo propio y luego se adelanta el `start_date` del siguiente.
   - Al extender el fin de un ciclo (`newEnd > oldEnd`), primero se atrasa el `start_date` del siguiente y luego se actualiza el ciclo propio.
2. **Aislamiento de `:domain` (R1, R8):** Los módulos `:features:cycle:domain` y `:features:accounting:domain` solo dependen de `:core:common`, `:core:model`, `kotlin-stdlib`, `kotlinx-coroutines-core` y `kotlinx-datetime`.
3. **Modelos de UI (R12):** Las pantallas `@Composable` consumen exclusivamente `@Immutable UiModel` mapeados en el `ViewModel`.

## Risks / Trade-offs
- **Riesgo:** Violación temporal de unicidad/solapamiento al ajustar ciclos contiguos en SQLite.
  - *Mitigación:* Ordenamiento explícito de sentencias `UPDATE` dentro de `TransactionRunner.run` y verificación con `verifyContinuity()`.
