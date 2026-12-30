package com.jluqgon214.circlerush

import android.app.Application
import com.jluqgon214.circlerush.di.AppContainer

class CircleRushApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
