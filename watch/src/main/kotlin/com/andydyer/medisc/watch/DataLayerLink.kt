package com.andydyer.medisc.watch

import android.content.Context
import android.net.Uri
import android.util.Log
import com.andydyer.medisc.shared.PhoneSync
import com.andydyer.medisc.shared.WatchItem
import com.andydyer.medisc.shared.WatchLink
import com.andydyer.medisc.shared.WatchStatus
import com.andydyer.medisc.shared.Wire
import com.andydyer.medisc.shared.WirePath
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable

/**
 * The Wearable Data Layer on the watch. Each action has its own path, because the system does not
 * promise to deliver each earlier value of one path. Only the watch writes and deletes the actions.
 */
class DataLayerLink(context: Context, private val appVersion: Int) : WatchLink {
    private val data = Wearable.getDataClient(context)
    private val capabilities = Wearable.getCapabilityClient(context)

    override fun put(item: WatchItem) = put(path(item), Wire.encode(appVersion, item))

    override fun publish(status: WatchStatus) = put(WirePath.WATCH_STATUS, Wire.encode(appVersion, status))

    private fun put(path: String, bytes: ByteArray) {
        data.putDataItem(PutDataRequest.create(path).setData(bytes).setUrgent())
            .addOnFailureListener { Log.w(TAG, "The system did not accept $path. The next start writes it again", it) }
    }

    override fun delete(item: WatchItem) {
        data.deleteDataItems(Uri.Builder().scheme("wear").path(path(item)).build())
    }

    private fun path(item: WatchItem) = "${WirePath.WATCH_ACTION}/${item.stream}/${item.number}"

    fun listen(onSync: (version: Int, PhoneSync?) -> Unit, onConnection: (Boolean) -> Unit) {
        fun receive(bytes: ByteArray?) {
            val version = bytes?.let(Wire::appVersion) ?: return
            onSync(version, Wire.decode(bytes))
        }
        data.addListener(
            { events -> events.filter { it.type == DataEvent.TYPE_CHANGED }.forEach { receive(it.dataItem.data) } },
            PHONE_URI, DataClient.FILTER_LITERAL,
        )
        data.getDataItems(PHONE_URI).addOnSuccessListener { items ->
            items.forEach { receive(it.data) }
            items.release()
        }
        capabilities.addListener({ onConnection(it.nodes.isNotEmpty()) }, WirePath.PHONE_CAPABILITY)
        capabilities.getCapability(WirePath.PHONE_CAPABILITY, CapabilityClient.FILTER_REACHABLE)
            .addOnSuccessListener { onConnection(it.nodes.isNotEmpty()) }
    }

    private companion object {
        const val TAG = "DataLayerLink"
        val PHONE_URI: Uri = Uri.parse("wear://*${WirePath.PHONE}")
    }
}
