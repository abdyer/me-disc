package com.andydyer.medisc.shared

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * One numbered item from the watch. The phone applies the items in the order of [number].
 * A new [stream] starts again at number 1. The watch starts one after an import on the phone.
 */
@Serializable
data class WatchItem(
    val stream: Long,
    val number: Long,
    val roundId: String,
    val holeId: String,
    /** The newest change on the phone for this hole that the watch had received. */
    val seenPhoneChange: Int,
    val content: Content,
) {
    @Serializable
    sealed interface Content {
        @Serializable @SerialName("action")
        data class One(val action: Action) : Content

        @Serializable @SerialName("choose")
        data class Choose(val forkId: String, val version: Device) : Content

        @Serializable @SerialName("full")
        data class FullVersion(val id: String, val actions: List<Action>) : Content
    }

    /** The action of the player, if this item has one. */
    val action: Action? get() = (content as? Content.One)?.action

    /** True for a tap that changes the hole. A late position and an answer are not actions of the player. */
    val isPlayerAction: Boolean get() = action?.act.let { it != null && (it.canUndo || it is Act.Undo) }
}

/**
 * A tap for the next hole that moves both devices. It is valid only for a short time.
 * After fast taps, only the newest move arrives. Thus it has each hole that the taps left.
 */
@Serializable
data class Move(val id: String, val fromHoleIds: Set<String>, val toHoleId: String, val timeMs: Long) {
    fun isFresh(nowMs: Long) = kotlin.math.abs(nowMs - timeMs) < MOVE_VALID_MS

    /** True if a device that shows [holeId] must follow. */
    fun moves(holeId: String?, nowMs: Long) = holeId in fromHoleIds && isFresh(nowMs)
}

/** The move for a tap from [from] to [to]. Null if the other device shows a different hole. */
internal fun nextMove(id: String, last: Move?, from: String, to: String, otherHoleId: String?, nowMs: Long): Move? {
    val follows = last?.takeIf { it.toHoleId == from && it.moves(otherHoleId, nowMs) }
    if (otherHoleId != from && follows == null) return null
    return Move(id, follows?.fromHoleIds.orEmpty() + from, to, nowMs)
}

private const val MOVE_VALID_MS = 10_000L

/** The state of the watch that the phone needs. Only the newest value counts. */
@Serializable
data class WatchStatus(
    val appVersion: Int,
    val roundId: String? = null,
    val holeId: String? = null,
    val move: Move? = null,
)

/** The official round and the confirmations. Only the phone writes it, and only the newest value counts. */
@Serializable
data class PhoneSync(
    val appVersion: Int,
    val stream: Long,
    /** The phone saved all items of the stream up to this number. */
    val confirmed: Long,
    /** Actions for a round that is not in the app. The watch keeps them until the player decides. */
    val held: Set<String> = emptySet(),
    val state: RoundState? = null,
    val holeId: String? = null,
    val move: Move? = null,
)

/**
 * The names in the Wearable Data Layer. The manifests and wear.xml have the same names,
 * because Android cannot read them from here.
 */
object WirePath {
    const val PHONE = "/medisc/phone"
    const val WATCH = "/medisc/watch"
    const val WATCH_STATUS = "$WATCH/status"
    const val WATCH_ACTION = "$WATCH/action"
    const val PHONE_CAPABILITY = "medisc_phone"
    const val WATCH_CAPABILITY = "medisc_watch"
}

/** The connection between the devices. Each write must operate without a connection. */
interface PhoneLink {
    fun publish(sync: PhoneSync)
}

interface WatchLink {
    fun put(item: WatchItem)
    fun delete(item: WatchItem)
    fun publish(status: WatchStatus)
}

/** The JSON format of all saved data and messages. */
val MeDiscJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
}

/** The bytes of a message. The app version is outside of the content, thus each version can read it. */
object Wire {
    @Serializable
    private data class Envelope(val appVersion: Int, val content: String)

    inline fun <reified T> encode(appVersion: Int, value: T): ByteArray =
        pack(appVersion, MeDiscJson.encodeToString(value))

    /** Null if the message comes from an app version with a different format. */
    inline fun <reified T> decode(bytes: ByteArray): T? =
        runCatching { MeDiscJson.decodeFromString<T>(unpack(bytes).second) }.getOrNull()

    fun pack(appVersion: Int, content: String): ByteArray {
        val json = MeDiscJson.encodeToString(Envelope(appVersion, content))
        return ByteArrayOutputStream().also { out ->
            GZIPOutputStream(out).use { it.write(json.toByteArray()) }
        }.toByteArray()
    }

    fun unpack(bytes: ByteArray): Pair<Int, String> {
        val json = GZIPInputStream(ByteArrayInputStream(bytes)).use { it.readBytes().decodeToString() }
        val envelope = MeDiscJson.decodeFromString<Envelope>(json)
        return envelope.appVersion to envelope.content
    }

    fun appVersion(bytes: ByteArray): Int? = runCatching { unpack(bytes).first }.getOrNull()
}
