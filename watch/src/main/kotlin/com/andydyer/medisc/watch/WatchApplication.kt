package com.andydyer.medisc.watch

import android.app.Application

class WatchApplication : Application() {
    val controller by lazy { WatchController(this) }
}
