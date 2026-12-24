# Context Map — Puertos, Adaptadores ACL y Published Language

Este documento define las fronteras estratégicas entre los Bounded Contexts del sistema y los contratos oficiales de comunicación inter-contexto (§5.2 y §5.3 del Prompt Maestro v2.0).

---

## 1. Clasificación de Subdominios

| Contexto | Tipo | Rol en el Mapa |
|---|---|---|
| `accounting` | **Core** | Downstream de `cycle`; Cliente/Proveedor con `budgeting` |
| `budgeting` | **Core** | Cliente/Proveedor con `accounting`; Downstream de `cycle` |
| `cycle` | **Soporte** (Calendario financiero) | Upstream de `accounting` y `budgeting` |
| `reporting-local` | **Soporte** (Exportación `.sql` / `.xlsx`) | Conformista; consume Published Language (CQRS ligero) |
| `cloud-sync` & `security` | **Genérico** | Sin lógica de negocio propia; consume Published Language y protege el almacenamiento |

---

## 2. Diagrama de Integración Inter-Contextos

```mermaid
flowchart LR
    CYC["cycle:domain"] -- "CycleLookupPort / BudgetCycleLookupPort\n(via :integration)" --> ACC["accounting:domain"]
    CYC -- "CycleSnapshotProvider\n(Published Language)" --> REP["reporting-local & cloud-sync"]
    ACC -- "CategoryLookupPort\n(via :integration)" --> BUD["budgeting:domain"]
    BUD -- "TransactionSpendingPolicy\n(via :integration -> SpendingVerdict)" --> ACC
    ACC -- "TransactionExportQuery\n(Published Language)" --> REP
    BUD -- "BudgetExecutionQuery\n(Published Language)" --> REP
```

---

## 3. Matriz Oficial de Puertos y Adaptadores

| Puerto | Definido en | Implementado por | Propósito |
|---|---|---|---|
| `CycleLookupPort` | `accounting:domain` | `:integration` (`CycleLookupAdapter` sobre `CycleRepository`) | Inferir ciclo por `local_date` y validar que el ciclo destino esté `OPEN`. |
| `TransactionSpendingPolicy` | `accounting:domain` | `:integration` (`SpendingPolicyAdapter` sobre `BudgetEvaluationEngine`) | Emitir un `SpendingVerdict` no bloqueante en tiempo real al registrar o editar gastos. |
| `BudgetCycleLookupPort` | `budgeting:domain` | `:integration` (`BudgetCycleLookupAdapter` sobre `CycleRepository`) | Validar que el ciclo del presupuesto existe y se encuentra `OPEN`. |
| `CategoryLookupPort` | `budgeting:domain` | `:integration` (`CategoryLookupAdapter` sobre repositorio de categorías) | Validar categoría `EXPENSE` + `ACTIVE` y obtener ancestros (profundidad máx. 2). |
| `CategorySpendingReader` | `budgeting:domain` | `budgeting:data` (lectura SQL sobre Shared Kernel) | Calcular roll-up de gasto (excluyendo `replacingTransactionId`) e ingresos base del ciclo. |
| `CycleSnapshotProvider` | `cycle:domain` *(Published Language)* | `cycle:data` | Proveer instantáneas de lectura de ciclos a reportes y sincronización. |
| `TransactionExportQuery` | `accounting:domain` *(Published Language)* | `accounting:data` | Proveer transacciones y catálogos paginados por *keyset* a reportes y sincronización. |
| `BudgetExecutionQuery` | `budgeting:domain` *(Published Language)* | `budgeting:data` | Proveer el resumen «Presupuestos vs. Ejecución» a reportes locales. |

---

## 4. Reglas Inquebrantables del ACL (`:integration`)

1. **Prohibición de Dependencias Directas entre Features (R2):** Ningún módulo `:features:X` puede depender de `:features:Y` (ni `domain`, ni `data`, ni `ui`).
2. **Traducción Estricta en `:integration` (D-07):** El adaptador ACL traduce tipos entre contextos. Por ejemplo, `SpendingVerdict` pertenece exclusivamente a `accounting:domain`; `SpendingPolicyAdapter` lo construye a partir de los resultados de `BudgetEvaluationEngine` sin exponer tipos de `budgeting:domain` hacia `accounting`.
3. **CQRS Ligero para Lecturas Transversales (D-08):** `reporting-local` y `cloud-sync` consumen únicamente puertos de *Published Language* (`CycleSnapshotProvider`, `TransactionExportQuery`, `BudgetExecutionQuery`), nunca repositorios de escritura de otros contextos.
