package com.pibardoslabs.circlerush

import android.app.Application
import com.pibardoslabs.circlerush.di.AppContainer

class CircleRushApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
