package com.praharsh.matchcentre

import android.app.Application
import com.praharsh.matchcentre.data.AppContainer

class MatchCentreApplication : Application() {
    val container: AppContainer by lazy { AppContainer(applicationContext) }
}
