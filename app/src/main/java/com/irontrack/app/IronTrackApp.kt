package com.irontrack.app

import android.app.Application
import com.irontrack.app.data.GymDatabase
import com.irontrack.app.data.GymRepository

class IronTrackApp : Application() {
    val repository: GymRepository by lazy { GymRepository(GymDatabase.get(this)) }
}
