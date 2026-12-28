package com.andydyer.medisc

import android.app.Application

class MeDiscApplication : Application() {
    /** The first use opens the database. The backup agent never uses it. */
    val controller by lazy { PhoneController(this) }
}
