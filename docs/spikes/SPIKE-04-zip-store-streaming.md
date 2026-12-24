# SPIKE-04: Escritor ZIP `STORE` en Streaming en `commonMain`

- **Fase:** Fase 0
- **ADR Relacionado:** ADR-010
- **Veredicto:** **GO** (100% viable en Kotlin puro sobre `okio`)

## 1. Problema a Mitigar
La generación de archivos `.xlsx` (OpenXML) requiere empaquetar múltiples entradas XML dentro de un contenedor ZIP en `commonMain` sin Apache POI, con memoria $O(1)$ y sin librerías dependientes de JVM.

## 2. Análisis Técnico y Solución Definida
Un archivo ZIP válido con método **STORE (método 0, sin compresión)** y **Data Descriptor** (bit 3 de *general purpose bit flag* activado, `0x0008`) permite escribir cada entrada XML en streaming sin conocer su tamaño ni su CRC32 por adelantado:
1. Escribir *Local File Header* (`0x04034b50`) con `compression = 0`, `flags = 0x0008`, `crc32 = 0`, `sizes = 0`.
2. Hacer streaming de los bytes UTF-8 del XML directo al `okio.BufferedSink`, actualizando simultáneamente un `Crc32` (tabla estándar IEEE 802.3 en Kotlin puro) y un contador de bytes.
3. Escribir el *Data Descriptor* (`0x08074b50` + `crc32` + `compressedSize` + `uncompressedSize`).
4. Al cerrar el archivo, escribir el *Central Directory* y *End of Central Directory* (`0x06054b50`).

## 3. Ventaja
- Memoria constante $O(1)$ independientemente de si el reporte tiene 100 o 100,000 transacciones.
- Cero dependencias nativas ni de plataforma.
