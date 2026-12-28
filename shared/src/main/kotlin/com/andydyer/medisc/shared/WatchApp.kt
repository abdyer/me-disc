package com.andydyer.medisc.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** All data that the watch saves. */
@Serializable
data class WatchData(
    val stream: Long,
    val nextNumber: Long = 1,
    /** The newest number of [stream] that the phone confirmed. */
    val confirmed: Long = 0,
    val waiting: List<WatchItem> = emptyList(),
    /** The newest official round from the phone, without the waiting items. */
    val state: RoundState? = null,
    /** The IDs that the phone holds, because their round is not in the app. */
    val held: Set<String> = emptySet(),
    val holeId: String? = null,
    val lastMoveId: String? = null,
    /** The format of this data. Data of format 1 has no number. */
    val format: Int = 1,
) {
    fun toText(): String = MeDiscJson.encodeToString(copy(format = Export.VERSION))

    companion object {
        /** Reads the data of this app version and of all older versions. */
        fun fromText(text: String): WatchData {
            var json = MeDiscJson.parseToJsonElement(text).jsonObject
            val format = json["format"]?.jsonPrimitive?.int ?: 1
            if (format < 2) json = UpgradeTo2.watch(json)
            return MeDiscJson.decodeFromJsonElement<WatchData>(json)
        }
    }
}

interface WatchStore {
    /** Null if the app has no data. */
    fun load(): WatchData?

    /** The data must be safe when this function returns. */
    fun save(data: WatchData)
}

enum class WatchGps { OFF, FINDING, READY }

enum class WatchPage { NO_ROUND, START_GPS, FINDING_GPS, BATTERY_SAVER, HOLE }

sealed interface Sign {
    data class NoPhone(val waiting: Int) : Sign
    data object Check : Sign
    data object FindingGps : Sign
    data object GpsOff : Sign
    data object BatterySaver : Sign
}

/** All that the watch screens show. */
class WatchView(
    val page: WatchPage,
    val hole: HoleView?,
    val signs: List<Sign>,
    /** The conflict question opens by itself one time. "Later" closes it. */
    val showConflict: Boolean,
    val updateBothApps: Boolean,
    val waiting: Int,
    val gps: WatchGps,
)

/** The watch part of a round. It operates alone, and sends each action to the phone. */
class WatchApp(
    private val appVersion: Int,
    private val store: WatchStore,
    private val link: WatchLink,
    clock: Clock,
    newId: () -> String,
    feedback: (Feedback) -> Unit,
) : Player(Device.WATCH, clock, newId, feedback) {

    private var data: WatchData = store.load() ?: WatchData(stream = clock.nowMs())
    private var connected = false
    private var phoneVersion: Int? = null
    private var gps = WatchGps.OFF
    private var batterySaver = false
    private var openedHole = false
    private var withoutGps = false
    private var laterForkId: String? = null
    private var feltForkId: String? = null
    private var phoneHoleId: String? = null
    private var move: Move? = null

    override var live: RoundState? = null
        private set
    override val shownHoleId get() = data.holeId

    init {
        live = localState()
        // The system can lose an item before it goes to the phone. A second write is safe.
        data.waiting.forEach(link::put)
        publishStatus()
    }

    // The connection

    fun onConnection(isConnected: Boolean) {
        connected = isConnected
    }

    /** [version] is the version of the phone app. [sync] is null if this app cannot read the message. */
    fun onSync(version: Int, sync: PhoneSync?) {
        phoneVersion = version
        // The watch keeps its items until both apps have the same version.
        if (version != appVersion || sync == null) return
        val lostActions = data.confirmed > 0 &&
            (sync.stream != data.stream || sync.confirmed < data.confirmed)
        if (lostActions) startNewStream(sync) else removeConfirmed(sync)
        showOfficialRound(sync)
        live = localState()
        publishStatus()
        feelNewConflict()
    }

    private fun removeConfirmed(sync: PhoneSync) {
        val confirmed = if (sync.stream == data.stream) sync.confirmed else 0
        val (done, waiting) = data.waiting.partition {
            it.number <= confirmed && it.action?.id !in sync.held
        }
        save(data.copy(waiting = waiting, confirmed = maxOf(data.confirmed, confirmed), held = sync.held))
        done.forEach(link::delete)
    }

    /**
     * An import or a restore removed actions that the phone already confirmed. The watch sends its
     * full version of each hole, and then its waiting items again.
     */
    private fun startNewStream(sync: PhoneSync) {
        val old = data
        val known = old.state
        val stream = maxOf(clock.nowMs(), old.stream + 1)
        var number = 1L
        val full = known?.round?.holes.orEmpty()
            .filter { hole -> hole.actions.any { it.device == Device.WATCH } }
            .map { hole ->
                val content = WatchItem.Content.FullVersion(newId(), hole.actions)
                WatchItem(stream, number++, known!!.round.id, hole.holeId, hole.phoneChanges, content)
            }
        val waiting = old.waiting.map { item ->
            val seen = seenAfterImport(known, sync.state, item)
            item.copy(stream = stream, number = number++, seenPhoneChange = seen)
        }
        save(
            old.copy(
                stream = stream,
                nextNumber = number,
                confirmed = 0,
                waiting = full + waiting,
                held = sync.held,
            ),
        )
        old.waiting.forEach(link::delete)
        data.waiting.forEach(link::put)
    }

    /** After an import, the phone counts its changes again. This finds the changes that are new to the watch. */
    private fun seenAfterImport(known: RoundState?, new: RoundState?, item: WatchItem): Int {
        if (known == null || new == null || known.round.id != item.roundId || new.round.id != item.roundId) {
            return item.seenPhoneChange
        }
        val old = known.round.hole(item.holeId)
        val ids = old.actions.mapTo(HashSet()) { it.id }
        val now = new.round.hole(item.holeId)
        val firstNew = now.actions.firstOrNull { it.device == Device.PHONE && it.change && it.id !in ids }
        return if (firstNew == null) maxOf(now.phoneChanges, old.phoneChanges) else firstNew.phoneChange - 1
    }

    private fun showOfficialRound(sync: PhoneSync) {
        val state = sync.state
        if (state == null || state.round.finished) {
            if (state != null && state.round.id == data.state?.round?.id) {
                // The round ends on the watch. The phone must know that no position comes for the last mark.
                live = localState(official = state)
                eachSearch { holeId, mark, _ -> commit(holeId, action(Act.PositionNotFound(mark.id))) }
            }
            move = null
            save(data.copy(state = null, holeId = null))
            return
        }
        val joins = data.state?.round?.id != state.round.id
        if (joins) {
            openedHole = false
            laterForkId = null
            withoutGps = false
        }
        var holeId = if (joins) sync.holeId ?: state.round.holes.first().holeId else data.holeId
        var lastMove = data.lastMoveId
        val phoneMove = sync.move
        if (phoneMove != null && phoneMove.id != lastMove) {
            lastMove = phoneMove.id
            if (phoneMove.moves(holeId, clock.nowMs())) holeId = phoneMove.toHoleId
        }
        if (holeId != data.holeId) move = null
        save(data.copy(state = state, holeId = holeId, lastMoveId = lastMove))
        phoneHoleId = sync.holeId
    }

    /** The official round with all actions that the phone did not confirm yet. */
    private fun localState(official: RoundState? = data.state): RoundState? {
        if (official == null) return null
        return data.waiting
            .filter { it.roundId == official.round.id && it.action?.id !in data.held }
            .fold(official) { state, item -> state.receive(item) }
    }

    override fun commit(holeId: String, action: Action) = send(holeId, WatchItem.Content.One(action))

    private fun send(holeId: String, content: WatchItem.Content) {
        val official = data.state ?: return
        val item = WatchItem(
            stream = data.stream,
            number = data.nextNumber,
            roundId = official.round.id,
            holeId = holeId,
            seenPhoneChange = official.round.hole(holeId).phoneChanges,
            content = content,
        )
        save(data.copy(nextNumber = item.number + 1, waiting = data.waiting + item))
        live = live?.receive(item)
        link.put(item)
    }

    private fun save(new: WatchData) {
        if (new == data) return
        store.save(new)
        data = new
    }

    /** The status keeps the last move, because a new status replaces a status that the phone did not read. */
    private fun publishStatus() =
        link.publish(WatchStatus(appVersion, data.state?.round?.id, data.holeId, move))

    // The hole on the watch

    fun nextHole(lastThrowInBasket: Boolean = false) {
        if (lastThrowInBasket) inBasket(Feedback.SAVED)
        val state = live ?: return
        val holeId = data.holeId ?: return
        val next = state.round.holes.getOrNull(state.round.holes.indexOfFirst { it.holeId == holeId } + 1) ?: return
        move = nextMove(newId(), move, holeId, next.holeId, phoneHoleId.takeIf { connected }, clock.nowMs())
        save(data.copy(holeId = next.holeId))
        publishStatus()
    }

    fun previousHole() {
        val holes = live?.round?.holes ?: return
        val previous = holes.getOrNull(holes.indexOfFirst { it.holeId == data.holeId } - 1) ?: return
        move = null
        save(data.copy(holeId = previous.holeId))
        publishStatus()
    }

    // The conflict question

    fun chooseVersion(version: Device) {
        val hole = hole() ?: return
        val fork = hole.fork ?: return
        send(hole.holeId, WatchItem.Content.Choose(fork.id, version))
    }

    fun later() {
        laterForkId = hole()?.fork?.id
    }

    private fun feelNewConflict() {
        val hole = hole()?.takeIf { it.hasConflict } ?: return
        if (hole.fork?.id == feltForkId) return
        feltForkId = hole.fork?.id
        feel(Feedback.READY)
    }

    // The GPS

    fun onGpsStarted() {
        gps = WatchGps.FINDING
    }

    fun onGpsStopped() {
        gps = WatchGps.OFF
        fix = null
    }

    fun onBatterySaver(on: Boolean) {
        if (on && !batterySaver && live != null) feel(Feedback.PROBLEM)
        batterySaver = on
        if (!on) withoutGps = false
    }

    /** "Go to the hole" before the GPS is ready, or "Play without GPS". */
    fun openHole(withoutGps: Boolean = false) {
        openedHole = true
        if (withoutGps) this.withoutGps = true
    }

    override fun onFix(fix: GpsFix) {
        super.onFix(fix)
        if (gps == WatchGps.FINDING && fix.isGood(device, clock.nowMs())) {
            gps = WatchGps.READY
            openedHole = true
            feel(Feedback.READY)
        }
    }

    override fun tick() {
        super.tick()
        val lost = fix?.isFrom(device, clock.nowMs(), GpsLimits.SEARCH_MS) != true
        if (gps == WatchGps.READY && lost) gps = WatchGps.FINDING
    }

    // The screens

    fun view(): WatchView {
        val state = live
        val hole = state?.let { it.holeView(data.holeId!!, clock.nowMs(), device, fix) }
        val waiting = data.waiting.count { it.isPlayerAction && it.action?.id !in data.held }
        val signs = buildList {
            if (!connected) add(Sign.NoPhone(waiting))
            if (hole?.conflict != null) add(Sign.Check)
            when {
                batterySaver -> add(Sign.BatterySaver)
                gps == WatchGps.OFF -> add(Sign.GpsOff)
                gps == WatchGps.FINDING -> add(Sign.FindingGps)
            }
        }
        return WatchView(
            page = when {
                state == null -> WatchPage.NO_ROUND
                batterySaver && !withoutGps -> WatchPage.BATTERY_SAVER
                gps == WatchGps.OFF && !withoutGps -> WatchPage.START_GPS
                gps == WatchGps.FINDING && !openedHole -> WatchPage.FINDING_GPS
                else -> WatchPage.HOLE
            },
            hole = hole,
            signs = signs,
            showConflict = hole?.conflict != null && hole.conflict.forkId != laterForkId,
            updateBothApps = phoneVersion != null && phoneVersion != appVersion,
            waiting = waiting,
            gps = gps,
        )
    }
}

/** Applies one item of the watch. The phone and the watch use the same rules. */
fun RoundState.receive(item: WatchItem): RoundState {
    if (round.holes.none { it.holeId == item.holeId }) return this
    return when (val content = item.content) {
        is WatchItem.Content.One -> applyFromWatch(item.holeId, content.action, item.seenPhoneChange)
        is WatchItem.Content.Choose -> chooseVersion(item.holeId, content.forkId, content.version, Device.WATCH)
        is WatchItem.Content.FullVersion ->
            applyFullWatchVersion(item.holeId, content.id, content.actions, item.seenPhoneChange)
    }
}
