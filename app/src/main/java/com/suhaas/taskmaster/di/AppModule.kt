package com.suhaas.taskmaster.di

import com.suhaas.taskmaster.audio.AndroidFeedbackManager
import com.suhaas.taskmaster.audio.FeedbackManager
import com.suhaas.taskmaster.domain.time.ClockProvider
import com.suhaas.taskmaster.domain.time.SystemClockProvider
import com.suhaas.taskmaster.notification.AlarmReminderScheduler
import com.suhaas.taskmaster.notification.AndroidFocusTimerController
import com.suhaas.taskmaster.notification.FocusTimerController
import com.suhaas.taskmaster.notification.ReminderScheduler
import com.suhaas.taskmaster.widget.AndroidWidgetUpdater
import com.suhaas.taskmaster.widget.WidgetUpdater
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindClockProvider(impl: SystemClockProvider): ClockProvider

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(impl: AlarmReminderScheduler): ReminderScheduler

    @Binds
    @Singleton
    abstract fun bindFocusTimerController(impl: AndroidFocusTimerController): FocusTimerController

    @Binds
    @Singleton
    abstract fun bindFeedbackManager(impl: AndroidFeedbackManager): FeedbackManager

    @Binds
    @Singleton
    abstract fun bindWidgetUpdater(impl: AndroidWidgetUpdater): WidgetUpdater
}
