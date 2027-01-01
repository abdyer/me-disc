package com.andydyer.medisc.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class TestClock(var time: Long = 1_800_000_000_000) : Clock {
    override fun nowMs() = time
    override fun dayOf(timeMs: Long) = timeMs / DAY_MS

    companion object {
        const val DAY_MS = 86_400_000L
    }
}

class MemoryPhoneStore(var data: AppData = AppData(), var device: DeviceData = DeviceData()) : PhoneStore {
    private var copy: String? = null
    override fun load() = data to device

    override fun save(change: Change) {
        val courses = change.courses.associateBy { it.id }
        val rounds = change.rounds.associateBy { it.id }
        val known = data
        data = AppData(
            courses = known.courses.filter { it.id !in change.deletedCourseIds }.map { courses[it.id] ?: it } +
                change.courses.filter { new -> known.courses.none { it.id == new.id } },
            rounds = known.rounds.filter { it.id !in change.deletedRoundIds }.map { rounds[it.id] ?: it } +
                change.rounds.filter { new -> known.rounds.none { it.id == new.id } },
            watch = change.watch ?: known.watch,
        )
        device = change.device ?: device
    }

    override fun replaceAll(data: AppData, device: DeviceData, safetyCopy: String?) {
        this.data = data
        this.device = device
        if (safetyCopy != null) copy = safetyCopy
    }

    override fun safetyCopy() = copy
}

class MemoryWatchStore(var text: String? = null) : WatchStore {
    override fun load() = text?.let(WatchData::fromText)
    override fun save(data: WatchData) {
        text = data.toText()
    }
}

/**
 * A phone and a watch in memory, with a test GPS, a test connection and a test clock.
 * All messages go through the real byte format.
 */
class World(var phoneVersion: Int = 1, var watchVersion: Int = 1) {
    val clock = TestClock()
    val phoneStore = MemoryPhoneStore()
    val watchStore = MemoryWatchStore()
    val phoneFeedback = mutableListOf<Feedback>()
    val watchFeedback = mutableListOf<Feedback>()
    private var ids = 0
    private val newId = { "id${++ids}" }

    var connected = true
        private set

    /** Each value is one data item, as in the Data Layer. */
    val items = linkedMapOf<Pair<Long, Long>, ByteArray>()
    private val unsent = linkedSetOf<Pair<Long, Long>>()
    private var status: ByteArray? = null
    private var sync: ByteArray? = null
    private var statusIsNew = false
    private var syncIsNew = false
    private var delivering = false

    private val watchLink = object : WatchLink {
        override fun put(item: WatchItem) {
            val key = item.stream to item.number
            items[key] = Wire.encode(watchVersion, item)
            unsent += key
        }

        override fun delete(item: WatchItem) {
            items.remove(item.stream to item.number)
        }

        override fun publish(status: WatchStatus) {
            this@World.status = Wire.encode(watchVersion, status)
            statusIsNew = true
        }
    }
    private val phoneLink = object : PhoneLink {
        override fun publish(sync: PhoneSync) {
            this@World.sync = Wire.encode(phoneVersion, sync)
            syncIsNew = true
        }
    }

    private fun newPhone() = PhoneApp(phoneVersion, phoneStore, phoneLink, clock, newId, phoneFeedback::add)
    private fun newWatch() = WatchApp(watchVersion, watchStore, watchLink, clock, newId, watchFeedback::add)

    var phone = newPhone()
        private set
    var watch = newWatch()
        private set

    init {
        connect()
    }

    fun disconnect() {
        connected = false
        phone.onConnection(false)
        watch.onConnection(false)
    }

    fun connect() {
        connected = true
        phone.onConnection(true)
        watch.onConnection(true)
        deliver()
    }

    /** Sends all messages until both devices agree. */
    fun deliver() {
        if (!connected || delivering) return
        delivering = true
        var turns = 0
        while (unsent.isNotEmpty() || statusIsNew || syncIsNew) {
            check(++turns < 1000) { "The devices never agree" }
            if (statusIsNew) {
                statusIsNew = false
                status!!.let { phone.onWatchStatus(Wire.appVersion(it)!!, Wire.decode(it)) }
            }
            unsent.toList().forEach { key ->
                unsent -= key
                items[key]?.let { phone.onWatchItem(Wire.decode<WatchItem>(it)!!) }
            }
            if (syncIsNew) {
                syncIsNew = false
                sync!!.let { watch.onSync(Wire.appVersion(it)!!, Wire.decode(it)) }
            }
        }
        delivering = false
    }

    fun restartPhone() {
        phone = newPhone()
        phone.onConnection(connected)
        unsent += items.keys
        statusIsNew = status != null
        deliver()
    }

    fun restartWatch() {
        watch = newWatch()
        watch.onConnection(connected)
        syncIsNew = sync != null
        deliver()
    }

    fun wait(seconds: Int) = repeat(seconds) {
        clock.time += 1000
        phone.tick()
        watch.tick()
        deliver()
    }

    // The place of a device on the hole: meters north of the basket.

    private val plane = LocalPlane(38.0, -97.0)

    fun fixAt(meters: Double, errorM: Double = 3.0, east: Double = 0.0, satellites: Int = 8): GpsFix {
        val offset = Offset(east, meters)
        return GpsFix(
            plane.lat(offset), plane.lng(offset), errorM, clock.time,
            satellitesInUse = satellites, satellitesTimeMs = clock.time,
        )
    }

    fun phoneAt(feet: Double, errorM: Double = 3.0, east: Double = 0.0) {
        phone.onFix(fixAt(feet * METERS_PER_FOOT, errorM, east * METERS_PER_FOOT))
        deliver()
    }

    fun watchAt(feet: Double, errorM: Double = 3.0) {
        watch.onFix(fixAt(feet * METERS_PER_FOOT, errorM))
        deliver()
    }

    // Short names for the tests. A tap waits first, thus no mark is a double mark.

    fun onPhone(tap: PhoneApp.() -> Unit) {
        wait(6)
        phone.tap()
        deliver()
        checkScores()
    }

    fun onWatch(tap: WatchApp.() -> Unit) {
        wait(6)
        watch.tap()
        deliver()
        checkScores()
    }

    val phoneHole get() = phone.view().hole!!
    val watchHole get() = watch.view().hole!!

    fun record(name: String): HoleRecord = phone.view().data.let { data ->
        val round = data.live ?: data.finished.first()
        round.hole(data.course(round.courseId).holes.first { it.name == name }.id)
    }

    fun score(name: String) = record(name).play.score

    /** Starts a round on a new course. */
    fun start(holes: Int = 1, tees: Int = 1, tee: String = "Main", first: Int = 1, baskets: Int = 1, basket: String = "Main"): String {
        val courseId = phone.addCourse("West Fork", holes, baskets, tees)
        startAgain(courseId, tee, first, basket)
        return courseId
    }

    fun startAgain(courseId: String, tee: String = "Main", first: Int = 1, basket: String = "Main") {
        phone.startRound(courseId, tee, basket, phone.view().data.course(courseId).visibleHoles[first - 1].id)
        deliver()
    }

    /** Marks the basket at 0 ft and the tee at [teeFeet] for the live hole. */
    fun mapHole(teeFeet: Double) {
        phoneAt(teeFeet)
        assertTrue(phone.markFirst(SiteKind.TEE))
        phoneAt(0.0)
        assertTrue(phone.markFirst(SiteKind.BASKET))
        deliver()
    }

    /** The most important rule: the hole score is the number of throws plus the penalty strokes. */
    fun checkScores() {
        phone.view().data.rounds.forEach { round ->
            round.holes.forEach { hole ->
                val play = hole.play
                assertEquals(play.throws.size + play.throws.count { it.penalty != null }, play.score)
                assertTrue(!play.ended || play.score >= 1)
            }
        }
    }
}
