package org.finanzaspersonales.core.common

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlin.random.Random

class SystemClockProvider : ClockProvider {
    override fun now(): Instant = Clock.System.now()
}

class SystemTimeZoneProvider : TimeZoneProvider {
    override fun current(): TimeZone = TimeZone.currentSystemDefault()
}

class DefaultCoroutineDispatchers : CoroutineDispatchers {
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
    override val main: CoroutineDispatcher = Dispatchers.Main
}

/**
 * Generador de identificadores UUIDv7 (RFC 9562) ordenables cronológicamente.
 */
class UuidV7Generator(
    private val clockProvider: ClockProvider,
) : IdGenerator {
    override fun newId(): String {
        val timestamp = clockProvider.now().toEpochMilliseconds()
        val randomBytes = Random.nextBytes(10)

        val msb = (timestamp shl 16) or
            (0x7000L) or
            (((randomBytes[0].toInt() and 0x0F).toLong() shl 8) or (randomBytes[1].toInt() and 0xFF).toLong())

        var lsb = 0L
        for (i in 2..9) {
            lsb = (lsb shl 8) or (randomBytes[i].toInt() and 0xFF).toLong()
        }
        lsb = (lsb and 0x3FFFFFFFFFFFFFFFL) or Long.MIN_VALUE // Variant 10xx

        val hex = msb.toULong().toString(16).padStart(16, '0') +
            lsb.toULong().toString(16).padStart(16, '0')
        return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20, 32)}"
    }
}
