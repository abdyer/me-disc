package com.andydyer.medisc.platform

import com.andydyer.medisc.MeDiscApplication
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.runBlocking

/** Saves and confirms the actions of the watch when the phone app is not open. */
class WatchListenerService : WearableListenerService() {
    override fun onDataChanged(events: DataEventBuffer) {
        // The process can stop after this function. Thus it waits until the data is saved.
        runBlocking { (application as MeDiscApplication).controller.receiveFromWatch() }
    }
}
