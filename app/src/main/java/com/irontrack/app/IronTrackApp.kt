package com.irontrack.app

import android.app.Application
import com.irontrack.app.data.AppSettings
import com.irontrack.app.data.GymDatabase
import com.irontrack.app.data.GymRepository
import com.irontrack.app.update.Updater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class IronTrackApp : Application() {
    val repository: GymRepository by lazy { GymRepository(GymDatabase.get(this)) }
    val settings: AppSettings by lazy { AppSettings(this) }
    val updater: Updater by lazy { Updater(this) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Routines from the weekday era keep rest days as gaps (days 1, 3, 5): close them once
        // and start with as many training days as the routine uses.
        if (!settings.routineDaysPrepared) {
            scope.launch { settings.finishRoutineDaysSetup(repository.compactRoutineDays()) }
        }
    }
}
