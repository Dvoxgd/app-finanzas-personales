# SPIKE-02: `VACUUM INTO` bajo Cifrado SQLCipher

- **Fase:** Fase 0
- **ADR Relacionado:** ADR-002
- **Veredicto:** **GO** (con fallback documentado `sqlcipher_export`)

## 1. Problema a Mitigar
En modo `WAL`, copiar el archivo `.db` en caliente produce copias inconsistentes o corruptas. `VACUUM INTO` genera una instantánea transaccionalmente consistente en un solo archivo, pero es crítico garantizar que la instantánea generada conserve el cifrado AES-256 de SQLCipher y nunca quede en texto claro en el almacenamiento temporal.

## 2. Análisis Técnico y Solución Definida
1. **Ruta Principal:** Ejecutar `VACUUM INTO :tempPath` sobre la conexión abierta con SQLCipher y validar inmediatamente en un test de contrato que:
   - El archivo resultante no tiene cabecera `"SQLite format 3"` en claro.
   - Puede abrirse proporcionando la misma `dbMasterKey` y pasa `PRAGMA integrity_check` y `PRAGMA foreign_key_check`.
2. **Fallback Documentado (Plan B):** Si en alguna versión de SQLCipher iOS/Android `VACUUM INTO` no heredara la clave, `VacuumBackupExecutor` ejecutará:
   ```sql
   ATTACH DATABASE :tempPath AS backup KEY "x'<hex_key>'";
   SELECT sqlcipher_export('backup');
   DETACH DATABASE backup;
   ```
3. **Limpieza:** El archivo temporal se sobrescribe con ceros antes de eliminarse en bloque `finally`.
