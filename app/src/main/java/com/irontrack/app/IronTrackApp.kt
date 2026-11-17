package com.irontrack.app

import android.app.Application
import com.irontrack.app.data.AppSettings
import com.irontrack.app.data.GymDatabase
import com.irontrack.app.data.GymRepository
import com.irontrack.app.update.Updater

class IronTrackApp : Application() {
    val repository: GymRepository by lazy { GymRepository(GymDatabase.get(this)) }
    val settings: AppSettings by lazy { AppSettings(this) }
    val updater: Updater by lazy { Updater(this) }
}
