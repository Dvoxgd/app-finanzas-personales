# SPIKE-01: SQLCipher + SQLDelight en iOS Nativo

- **Fase:** Fase 0
- **ADR Relacionado:** ADR-002
- **Veredicto:** **CONDITIONAL GO** (Estrategia definida y verificable en Sprint 1 al integrar SQLDelight)

## 1. Problema a Mitigar
En Android, `sqlcipher-android` integra de forma estándar con `AndroidSqliteDriver` mediante `SupportSQLiteOpenHelper.Factory`. En iOS (`iosArm64` / `iosSimulatorArm64`), `NativeSqliteDriver` de SQLDelight enlaza por defecto contra `libsqlite3` del sistema operativo, la cual **no** soporta `PRAGMA key` de SQLCipher.

## 2. Análisis Técnico y Solución Definida
1. Enlazar el binario nativo de **SQLCipher** en el proyecto iOS (vía CocoaPods `SQLCipher` o XCFramework estático) y configurar el *linker* de Kotlin/Native para resolver símbolos contra SQLCipher antes que el `sqlite3` del sistema (o usar `co.touchlab:sqliter` configurado con SQLCipher).
2. En el `DatabaseDriverFactory` de `iosMain`, inyectar el callback `onConfiguration` / `lifecycle` para ejecutar `PRAGMA key = "x'...'";` como **primera instrucción absoluta** antes de `PRAGMA foreign_keys = ON;` y `PRAGMA journal_mode = WAL;`.

## 3. Criterio de Validación en Sprint 1
- Abrir la base de datos en simulador iOS con clave de 256 bits, escribir un registro, cerrar y comprobar que intentar leer el archivo `.db` con `sqlite3` estándar falla con `file is not a database`.
