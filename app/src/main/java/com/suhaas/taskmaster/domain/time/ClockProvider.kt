package com.suhaas.taskmaster.domain.time

import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

interface ClockProvider {
    fun nowMillis(): Long
    fun today(): LocalDate
    fun zoneId(): ZoneId
}

@Singleton
class SystemClockProvider @Inject constructor() : ClockProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()
    override fun today(): LocalDate = LocalDate.now(zoneId())
    override fun zoneId(): ZoneId = ZoneId.systemDefault()
}
