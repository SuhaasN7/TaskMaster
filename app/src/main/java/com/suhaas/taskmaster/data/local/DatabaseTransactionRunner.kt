package com.suhaas.taskmaster.data.local

import androidx.room.withTransaction

/**
 * Abstraction over Room's [withTransaction] so repositories can execute atomic
 * multi-DAO operations while remaining unit-testable without an Android runtime.
 */
interface DatabaseTransactionRunner {
    suspend fun <R> runInTransaction(block: suspend () -> R): R

    companion object {
        val NoOp: DatabaseTransactionRunner = object : DatabaseTransactionRunner {
            override suspend fun <R> runInTransaction(block: suspend () -> R): R = block()
        }
    }
}

class RoomTransactionRunner(
    private val database: TaskMasterDatabase
) : DatabaseTransactionRunner {
    override suspend fun <R> runInTransaction(block: suspend () -> R): R =
        database.withTransaction(block)
}
