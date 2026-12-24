# Hoja de Ruta de Sprints — Gestor de Finanzas Personales (KMP + CMP)

Este documento define el plan de ejecución por **Vertical Slices** para el proyecto. Cada sprint entrega funcionalidad **visible, compilable y verificable** tanto en **Android** como en **iOS**, manteniendo en todo momento los estándares bancarios del [Prompt Maestro v2.0](file:///Users/diegoapariciovela/Desktop/Diego/personal/proyectos/app-presupuesto/docs/Prompt%20Maestro%20v2.0%20-%20Finanzas%20Personales%20KMP%20CMP%20Local-First.md) y el flujo **OpenSpec**.

---

## Resumen Ejecutivo

| Iteración | Cambio OpenSpec sugerido | Enfoque Principal | Entregable Visible (Android & iOS) |
|---|---|---|---|
| **Fase 0** *(Arranque)* | `fase-00-cimientos-spikes` | Cimientos, `build-logic`, ADRs y 4 Spikes técnicos | App vacía compilando + veredictos *go/no-go* + Konsist base |
| **Sprint 1** | `sprint-01-nucleo-onboarding` | `:core:*`, BD SQLCipher + triggers y Design System | Onboarding (moneda + día de corte) + Diagnóstico Local |
| **Sprint 2** | `sprint-02-ciclos-catalogos` | Ciclos financieros, continuidad y catálogos | Gestión de Ciclos (ajustes/cierre), Categorías y Medios de Pago |
| **Sprint 3** | `sprint-03-transacciones-ajustes` | Movimientos contables, duplicación y ajustes | Dashboard de ciclo + listado paginado + formulario MVI completo |
| **Sprint 4** | `sprint-04-presupuestos-alertas` | Motor presupuestal, roll-up CTE y alertas reactivas | Pantalla de Presupuestos + `AlertBanner` reactivo no bloqueante |
| **Sprint 5** | `sprint-05-exportacion-backup-local` | Exportación `.sql`/`.xlsx` y backup `.fpbk` offline | Exportación local (SAF/`UIDocumentPicker`) + Backup/Restore `.fpbk` |
| **Sprint 6** | `sprint-06-cloud-hardening` | Google Drive/Sheets, biometría y endurecimiento | Sync Cloud (Drive + Sheets), biometría, Crypto-Erase y benchmarks |

---

## Arranque Técnico Previo — Fase 0 (`fase-00-cimientos-spikes`)

*Precondición obligatoria antes de iniciar el Sprint 1. Su objetivo es despejar riesgos técnicos de plataforma y dejar listos los guardarraíles.*

### Implementación Técnica
- **Build & Dependencias:** `build-logic/` con Convention Plugins KMP/CMP y `gradle/libs.versions.toml` con versiones fijas (R13).
- **Estructura Multimodular:** Módulos base (`:core:common`, `:core:model`, `:core:database`, `:core:designsystem`, `:shared-app`) aplicando la **Variante Pragmática de Build (ADR-009)** para `reporting-local` y `cloud-sync`.
- **Documentación Fundacional:** `docs/context-map.md` (§5.3) y borradores `docs/adr/ADR-001.md` a `ADR-011.md`.
- **Guardarraíles:** Esqueleto de pruebas **Konsist** en `:shared-app` (R1–R13) y pipeline base de CI.
- **4 Spikes Técnicos (*go/no-go* en `docs/spikes/`):**
  1. SQLCipher + SQLDelight en iOS nativo (XCFramework + driver).
  2. `VACUUM INTO` bajo cifrado SQLCipher (o fallback `sqlcipher_export`).
  3. Argon2id + AEAD (XChaCha20-Poly1305 / AES-256-GCM) en Android e iOS.
  4. Escritor ZIP `STORE` en streaming con `okio` en `commonMain`.

### Criterio de Aceptación
- `./gradlew compileKotlinIosSimulatorArm64 compileDebugSources` y pruebas base de Konsist en verde.
- Veredicto documentado para los 4 spikes.

---

## Sprint 1 — Núcleo Financiero, Base de Datos Cifrada y Onboarding (`sprint-01-nucleo-onboarding`)

### Implementación Técnica
- **`:core:model`:** `Money(Long, CurrencyCode)`, `BasisPoints(Int)`, `CurrencyCode` (exponente por moneda), `RoundingHalfEven`, `DateRange`, `EntityStatus`, `CycleState`, `TransactionType`, IDs tipados `@JvmInline`.
- **`:core:common`:** `AppResult`, `DomainError`, `ClockProvider`, `TimeZoneProvider`, `IdGenerator` (UUIDv7), `TransactionRunner`, `AuditRecorder`, `CoroutineDispatchers`.
- **`:core:database`:** DDL completo en `1.sq` (todas las tablas, índices, `audit_log` append-only, `sync_outbox` y todos los triggers `ERR_*` materializados por tabla), `DriverFactory` con SQLCipher y PRAGMAs obligatorios, `SqlErrorMapper`, `TransactionRunnerImpl`, `AuditRecorderImpl`, `SeedDefaultsUseCase` (idempotente).
- **`:core:designsystem` y `:shared-app`:** Tokens UI, tema adaptativo Material3/Cupertino, `MoneyTextField`, `AlertBanner` y grafo de navegación raíz con Koin DI.

### Entregable Visible (Android e iOS)
- **Onboarding Inicial:** Selección de moneda de instalación (`PEN`, `USD`, etc.), frecuencia de ciclo (`CycleFrequency`: `MONTHLY` o `SEMIMONTHLY`) y 1 o 2 días de corte configurables, ejecutando la siembra inicial.
- **Pantalla de Diagnóstico Local:** Muestra estado de cifrado SQLCipher, versión de esquema (`PRAGMA user_version`), tamaño de BD y resultado de `PRAGMA integrity_check`.

### Pruebas Obligatorias
- *Property-based tests* (Kotest Property) para `Money` (aritmética verificada, `CurrencyMismatch`, `MoneyOverflow`) y `RoundingHalfEven` (empates `x.5`, monotonicidad).
- Pruebas en SQLite/SQLCipher para **cada** código `ERR_*` de triggers.
- Test de `TransactionRunner` (rollback en fallo y soporte de bloques anidados).

---

## Sprint 2 — Ciclos Financieros y Catálogos (`sprint-02-ciclos-catalogos`)

### Implementación Técnica
- **`:features:cycle`:** `Cycle` (Agregado), `CutoffCalculator` (puro, con soporte `CycleFrequency` `MONTHLY`/`SEMIMONTHLY`, *clamp* de fin de mes y bisiestos), `CycleContinuityService` (`verifyContinuity()`, ajuste de inicio/fin atómico), `EnsureCyclesUseCase`, `AdjustCycleDatesUseCase`, `CloseCycleUseCase` (`OPEN → CLOSED` irreversible), `DeleteLastCycleUseCase` y `ChangeCutoffDayUseCase`.
- **`:features:accounting` (Catálogos):** `Category` (jerarquía máx. 2 niveles, `child.type == parent.type`, inmutabilidad de tipo si tiene hijas/movimientos, borrado lógico en cascada transaccional que respeta ciclos `CLOSED`), `PaymentMethod` (`CASH`, `DEBIT`, `CREDIT`, `TRANSFER`, `OTHER`), `ACTIVE`/`INACTIVE`/`DELETED`.

### Entregable Visible (Android e iOS)
- **Pantalla de Ciclos:** Visualizar ciclo vigente y futuros, modificar fechas de corte o aplicar override manual con continuidad automática, y cerrar un ciclo con confirmación.
- **Pantallas de Catálogos:** Crear, editar, activar/inactivar y eliminar lógicamente Categorías/Subcategorías (con ícono y color) y Medios de Pago.

### Pruebas Obligatorias
- Tests deterministas con `FakeClockProvider` y `FakeTimeZoneProvider`: 29 de febrero, cortes 28/29/30/31, cruce de año y cambios DST.
- *Property-based tests* de `CutoffCalculator` y continuidad (sin huecos ni solapes para cualquier día 1..31).
- Tests de contrato **Dominio vs. Triggers** para continuidad, ciclos cerrados y jerarquía/tipo de categorías.

---

## Sprint 3 — Transacciones, Movimientos y Ajustes (`sprint-03-transacciones-ajustes`)

### Implementación Técnica
- **`:integration` (ACL):** `CycleLookupAdapter` implementando `CycleLookupPort` de `accounting:domain` sobre `CycleRepository`.
- **`:features:accounting` (Transacciones):** Agregado `Transaction`, validación de moneda/ciclo `OPEN`/categoría y medio `ACTIVE`, optimistic locking (`version`), `AuditRecorder` en todas las mutaciones, `TransactionExportQuery` (Published Language).
- **Capacidades de Productividad y Contabilidad:**
  - Listado paginado por *keyset* con totales por ciclo (Ingresos, Gastos, Ahorro Neto).
  - **Acción rápida «Duplicar Transacción»** en el ciclo `OPEN` vigente (sin motor de recurrencias).
  - **Transacciones de Ajuste (`adjusts_transaction_id`):** Correcciones en ciclo `OPEN` referenciando movimientos de ciclos `CLOSED` (D-13).

### Entregable Visible (Android e iOS)
- **Dashboard / Listado de Movimientos por Ciclo:** Resumen financiero del ciclo seleccionado y lista fluida paginada con filtros por estado/categoría.
- **Formulario MVI de Transacción:** Crear, editar, eliminar lógicamente (`DELETED`), duplicar y registrar ajustes con `MoneyTextField` (cero punto flotante).

### Pruebas Obligatorias
- Tests de contrato **Dominio vs. Triggers** para inserción/edición en ciclo `CLOSED`, coherencia `transaction.type == category.type` y `CurrencyMismatch`.
- Test de concurrencia / *optimistic locking* (`ERR_VERSION_CONFLICT` → `DomainError.ConcurrentModification`).
- Tests de `ViewModel` MVI con Turbine.

---

## Sprint 4 — Presupuestos y Alertas Reactivas No Bloqueantes (`sprint-04-presupuestos-alertas`)

### Implementación Técnica
- **`:features:budgeting`:** Agregado `Budget` (solo categorías `EXPENSE`, único por `(cycle, category)` activo), estrategias `LimitCalculator` (`FIXED_AMOUNT` y `PERCENTAGE` excluyendo ingresos de ajuste `adjusts_transaction_id IS NULL`), `CategorySpendingReader` (CTE recursiva de roll-up excluyendo `replacingTransactionId`), `BudgetEvaluationEngine` (función pura con precedencia de peor estado padre/hija) y `BudgetExecutionQuery`.
- **`:integration` (ACL):** `SpendingPolicyAdapter`, `BudgetCycleLookupAdapter` y `CategoryLookupAdapter` traduciendo resultados hacia `SpendingVerdict` propio de `accounting:domain`.
- **UI Reactiva:** Conexión en `TransactionFormViewModel` con `debounce(150..300 ms)` + `flatMapLatest` sobre `TransactionSpendingPolicy`.

### Entregable Visible (Android e iOS)
- **Pantalla de Presupuestos:** Configurar metas fijas o porcentuales por ciclo, ver barras de consumo (roll-up padre + subcategorías) y advertencia informativa si la suma porcentual supera el 100%.
- **Alerta Reactiva en Formulario de Gasto:** `AlertBanner` con ícono, texto accesible y monto/porcentaje de sobregiro en tiempo real; **`isSaveEnabled` permanece habilitado** aunque el presupuesto esté excedido.

### Pruebas Obligatorias
- **100% cobertura de ramas** en `BudgetEvaluationEngine` (límite 0, empates `x.5`, umbral exacto, padre/hija, ingresos 0, desborde).
- Test de edición sin doble conteo (`replacingTransactionId`).
- Test de `TransactionFormViewModel` con Turbine verificando que `isSaveEnabled` nunca depende de `SpendingVerdict`.

---

## Sprint 5 — Exportación Local y Backup Offline `.fpbk` (`sprint-05-exportacion-backup-local`)

### Implementación Técnica
- **`:features:reporting-local`:**
  - `SqlDumpGenerator` + `SqlLiteral.of(...)` (streaming O(1) con `okio`, paginación *keyset*, orden seguro para restaurar ciclos `CLOSED` antes de crear triggers).
  - `OpenXmlExcelGenerator` + `ZipWriter` (`STORE` + CRC32 en `commonMain`, `inlineStr`, 4 pestañas, montos decimales generados por enteros).
  - `FileExporter` (`expect/actual` usando Storage Access Framework en Android y `UIDocumentPickerViewController` en iOS).
- **`:core:security`:** `Vault` (Android Keystore / iOS Keychain), `DatabaseKeyManager`, `VacuumBackupExecutor` (`VACUUM INTO` + `integrity_check` + limpieza con ceros), `Argon2id` + `AEAD`, `BackupEnvelope` (`.fpbk`) y protocolo de **restauración atómica** (`*.pre-restore` + rollback).
  - **Nota iOS:** Gestión de ciclo de vida en primer plano durante la derivación Argon2id (64 MiB).

### Entregable Visible (Android e iOS)
- **BottomSheet de Exportación Local:** Advertencia explícita de privacidad (datos en claro) con opción de cifrar y generación con barra de progreso para `.xlsx` (4 pestañas) y `.sql`.
- **Backup y Restauración Local Offline (`.fpbk`):** Exportar e importar archivo `.fpbk` cifrado con frase de recuperación directamente al almacenamiento local / iCloud Drive sin requerir cuenta de Google.

### Pruebas Obligatorias
- *Golden files* deterministas para `.sql` y `.xlsx`; prueba de ida y vuelta restaurando el `.sql` en una BD limpia; fuzzing de `SqlLiteral` y escapado XML.
- Pruebas de manipulación del envelope `.fpbk` (bit alterado, truncado, chunks reordenados, parámetros KDF maliciosos) y restauración simulada Dispositivo A → Dispositivo B.

---

## Sprint 6 — Nube (Drive/Sheets), Biometría y Endurecimiento (`sprint-06-cloud-hardening`)

### Implementación Técnica
- **`:features:cloud-sync`:**
  - `GoogleAuthProvider` (`expect/actual` con PKCE, tokens en Keystore/Keychain, sin secretos embebidos) priorizando el scope mínimo `drive.file` (ADR-011).
  - `GoogleDriveClient`: *resumable upload* en tramos de 256 KiB, retención de últimos 5 backups y descarga para `RestoreCloudBackupUseCase`.
  - `GoogleSheetsClient`: exportación unidireccional (D-10) usando `valueInputOption = RAW`, cursor monotónico `sync_outbox` / `sync_state`, `values:batchUpdate` y *backoff* exponencial con *jitter*.
- **Hardening y Pulido Final (Fase 6):**
  - Bloqueo biométrico opcional al abrir la app, `FLAG_SECURE` en Android y protección de *app switcher* en iOS.
  - Acción **«Borrado Total» (Crypto-Erase)**.
  - Localización `es-PE`, accesibilidad (lectores de pantalla y escalado de fuente), suite completa de **Konsist (R1–R13)** en CI y benchmarks de rendimiento (**50,000–100,000 transacciones < 50 ms** + estrés opcional de 1M).

### Entregable Visible (Android e iOS)
- **Pantalla de Sincronización Cloud:** Vincular cuenta Google, respaldar/restaurar `.fpbk` en Drive y sincronizar hacia Google Sheets (con advertencia previa de datos en claro).
- **Seguridad y Ajustes:** Activación de biometría, diagnóstico local completo y borrado total Crypto-Erase.

### Pruebas Obligatorias
- Sincronización idempotente a Sheets con cuotas y reintentos simulados (sin duplicar filas).
- Suite completa de Konsist en CI y validación de latencia en el presupuesto de rendimiento.
