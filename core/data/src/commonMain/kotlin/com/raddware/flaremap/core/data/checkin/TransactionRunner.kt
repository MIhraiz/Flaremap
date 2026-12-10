package com.raddware.flaremap.core.data.checkin

import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import com.raddware.flaremap.core.common.Outcome
import com.raddware.flaremap.core.data.AppDatabase
import org.koin.core.annotation.Single

/**
 * Runs a write and what follows it in one writer transaction, so both are kept or neither is. A [Outcome.Failure]
 * returned by the block rolls everything it wrote back; so does any exception. DAO functions marked as transactions
 * that the block calls join this one.
 */
internal interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> Outcome<T>): Outcome<T>
}

/** [TransactionRunner] over the database's writer connection. */
@Single
internal class RoomTransactionRunner(private val database: AppDatabase) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> Outcome<T>): Outcome<T> =
        database.useWriterConnection { connection ->
            connection.immediateTransaction {
                when (val result = block()) {
                    is Outcome.Failure -> rollback(result)
                    is Outcome.Success -> result
                }
            }
        }
}
