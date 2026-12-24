package org.finanzaspersonales.core.database

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.finanzaspersonales.core.common.AppResult
import org.finanzaspersonales.core.common.CoroutineDispatchers
import org.finanzaspersonales.core.common.DomainErrorException
import org.finanzaspersonales.core.common.TransactionRunner
import org.finanzaspersonales.core.database.generated.AppDatabase
import kotlin.coroutines.CoroutineContext

private class ActiveTransactionElement : CoroutineContext.Element {
    override val key: CoroutineContext.Key<ActiveTransactionElement> = Key
    companion object Key : CoroutineContext.Key<ActiveTransactionElement>
}

class TransactionRunnerImpl(
    private val database: AppDatabase,
    private val dispatchers: CoroutineDispatchers,
    private val errorMapper: SqlErrorMapper,
) : TransactionRunner {

    private val mutex = Mutex()

    override suspend fun <T> run(block: suspend () -> T): T {
        val inOuterTx = kotlin.coroutines.coroutineContext[ActiveTransactionElement] != null
        if (inOuterTx) {
            return block()
        }

        return mutex.withLock {
            withContext(dispatchers.io + ActiveTransactionElement()) {
                var result: T? = null
                var caughtFailure: DomainErrorException? = null
                try {
                    database.transaction {
                        val value = kotlinx.coroutines.runBlocking(ActiveTransactionElement()) {
                            block()
                        }
                        if (value is AppResult.Failure<*>) {
                            result = value
                            rollback()
                        } else {
                            result = value
                        }
                    }
                } catch (t: Throwable) {
                    val mapped = errorMapper.map(t)
                    caughtFailure = DomainErrorException(mapped)
                }

                if (caughtFailure != null) {
                    throw caughtFailure
                }
                @Suppress("UNCHECKED_CAST")
                result as T
            }
        }
    }
}
