package com.andydyer.medisc.platform

import android.content.Context
import android.net.Uri
import android.util.Log
import com.andydyer.medisc.shared.PhoneLink
import com.andydyer.medisc.shared.PhoneSync
import com.andydyer.medisc.shared.WatchItem
import com.andydyer.medisc.shared.WatchStatus
import com.andydyer.medisc.shared.Wire
import com.andydyer.medisc.shared.WirePath
import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class FromWatch<T>(val appVersion: Int, val value: T?)

/**
 * The Wearable Data Layer on the phone. The phone writes only its own item. The watch writes and
 * deletes its actions. The system sends an item later if there is no connection.
 */
class DataLayerLink(context: Context, private val appVersion: Int) : PhoneLink {
    private val data = Wearable.getDataClient(context)
    private val capabilities = Wearable.getCapabilityClient(context)

    override fun publish(sync: PhoneSync) {
        val bytes = Wire.encode(appVersion, sync)
        data.putDataItem(PutDataRequest.create(WirePath.PHONE).setData(bytes).setUrgent())
            .addOnFailureListener { Log.w(TAG, "The system did not accept ${bytes.size} bytes", it) }
    }

    fun listen(onChange: () -> Unit, onConnection: (Boolean) -> Unit) {
        data.addListener({ onChange() }, WATCH_URI, DataClient.FILTER_PREFIX)
        capabilities.addListener({ onConnection(it.nodes.isNotEmpty()) }, WirePath.WATCH_CAPABILITY)
        capabilities.getCapability(WirePath.WATCH_CAPABILITY, CapabilityClient.FILTER_REACHABLE)
            .addOnSuccessListener { onConnection(it.nodes.isNotEmpty()) }
        onChange()
    }

    /** All items that the watch did not delete yet. */
    suspend fun read(): Pair<FromWatch<WatchStatus>?, List<WatchItem>> {
        val buffer = data.getDataItems(WATCH_URI, DataClient.FILTER_PREFIX).orNull() ?: return null to emptyList()
        val contents = try {
            buffer.mapNotNull { item -> item.data?.let { item.uri.path.orEmpty() to it } }
        } finally {
            buffer.release()
        }
        val status = contents.firstOrNull { it.first == WirePath.WATCH_STATUS }?.second?.let { bytes ->
            Wire.appVersion(bytes)?.let { FromWatch(it, Wire.decode<WatchStatus>(bytes)) }
        }
        val items = contents.filter { it.first != WirePath.WATCH_STATUS }.mapNotNull { Wire.decode<WatchItem>(it.second) }
        return status to items
    }

    private suspend fun <T> Task<T>.orNull(): T? = suspendCancellableCoroutine { waiting ->
        addOnCompleteListener { waiting.resume(if (it.isSuccessful) it.result else null) }
    }

    private companion object {
        const val TAG = "DataLayerLink"
        val WATCH_URI: Uri = Uri.parse("wear://*${WirePath.WATCH}")
    }
}
