package com.irontrack.app

import android.app.Application
import com.irontrack.app.data.GymDatabase
import com.irontrack.app.data.GymRepository
import com.irontrack.app.update.Updater

class IronTrackApp : Application() {
    val repository: GymRepository by lazy { GymRepository(GymDatabase.get(this)) }
    val updater: Updater by lazy { Updater(this) }
}
