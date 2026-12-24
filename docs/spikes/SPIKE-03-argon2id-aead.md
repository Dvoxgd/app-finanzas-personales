# SPIKE-03: Criptografía Multiplataforma (Argon2id + AEAD)

- **Fase:** Fase 0
- **ADR Relacionado:** ADR-003
- **Veredicto:** **GO** (mediante `expect/actual` nativo sobre librerías auditadas)

## 1. Problema a Mitigar
El formato `.fpbk` exige **Argon2id** (`memoryKiB = 65536`, `iterations = 3`, `parallelism = 1`) y **AEAD** (`XChaCha20-Poly1305` o `AES-256-GCM`) operando en Android e iOS sin implementar primitivas criptográficas propias.

## 2. Análisis Técnico y Solución Definida
Se define una interfaz común `CryptoProvider` en `:core:security` (`commonMain`) con implementaciones `expect/actual`:
- **Android (`androidMain`):**
  - **AEAD:** `javax.crypto.Cipher` (`AES/GCM/NoPadding`, hardware-accelerated en Android 8+ / minSdk 26) o Tink (`com.google.crypto.tink:tink-android`).
  - **Argon2id:** Binding JNI auditado (ej. `lambdapioneer/argon2kt`).
- **iOS (`iosMain`):**
  - **AEAD:** `CryptoKit` (`AES.GCM` / `ChaChaPoly`) expuesto mediante un puente ligero Swift/ObjC o C-interop hacia Kotlin/Native.
  - **Argon2id:** Implementación C oficial (`phc-winner-argon2`) compilada como XCFramework/cinterop.
- **Gestión de Memoria en iOS:** La derivación de 64 MiB en iOS se ejecuta siempre en primer plano protegiendo la tarea con `beginBackgroundTask` si el usuario minimiza la app durante el proceso.

## 3. Criterio de Validación en Sprint 5
- Test de vector conocido (KAT) idéntico en Android e iOS para Argon2id y AEAD, más prueba de ida y vuelta A → B.
