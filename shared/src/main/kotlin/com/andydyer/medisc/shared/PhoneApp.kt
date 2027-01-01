package com.andydyer.medisc.shared

/** The holes that need a look when the player wants to finish the round. */
data class FinishCheck(
    val total: RoundTotal,
    val notEnded: List<HoleRef>,
    val notPlayed: List<HoleRef>,
    val conflicts: List<HoleRef>,
    /** "The watch possibly has marks that it did not send." */
    val watchNotConnected: Boolean,
)

sealed interface ImportCheck {
    /** [missingRounds] are the rounds on the phone that are not in the file. */
    data class Ready(
        val file: ExportFile,
        val roundsInFile: Int,
        val roundsOnPhone: Int,
        val missingRounds: List<Round>,
        val phoneIsEmpty: Boolean,
    ) : ImportCheck

    data object UpdateTheAppFirst : ImportCheck
    data object NotAnExport : ImportCheck
    data object NotDuringARound : ImportCheck
}

/** What the app shows about a live round after a new start of the app. */
enum class Resume { NONE, CONTINUES, CONTINUES_WITH_LOST_POSITION, ASK_ABOUT_OLD_ROUND }

/** All that the phone screens show. It does not change, thus the screens can read it at any time. */
class PhoneView(
    val data: AppData,
    val device: DeviceData,
    private val nowMs: Long,
    private val fix: GpsFix?,
    val watchConnected: Boolean,
    val updateBothApps: Boolean,
    val resume: Resume,
    private val watchStatus: WatchStatus?,
    private val laterForkIds: Set<String>,
    val showHeldQuestion: Boolean,
    val hasSafetyCopy: Boolean,
) {
    val live: RoundState? = data.live?.let(data::state)
    val hole: HoleView? = live?.let { state -> device.holeId?.let { state.holeView(it, nowMs, Device.PHONE, fix) } }

    /** The newest position of the phone, for the picture of the hole. */
    val position: GpsFix? = fix?.takeIf { it.isFrom(Device.PHONE, nowMs, GpsLimits.MAX_DISPLAY_AGE_MS) }

    /** The conflict question opens by itself. "Later" closes it, and the "check" sign stays. */
    val showConflict: Boolean get() = hole?.conflict?.let { it.forkId !in laterForkIds } ?: false

    /** For "Watch: hole 6 ›". */
    val watchHole: HoleRef?
        get() = watchStatus?.takeIf { watchConnected && it.roundId == live?.round?.id && it.holeId != device.holeId }
            ?.holeId?.let { id -> live?.takeIf { state -> state.round.holes.any { it.holeId == id } }?.holeRef(id) }

    val heldThrows: Int
        get() = device.held.count { item ->
            when (item.action?.act) {
                is Act.Mark, is Act.Penalty, Act.InBasket, Act.Plus -> true
                else -> false
            }
        }

    /** The course of the newest round, for the play button. */
    val lastCourse: Course?
        get() = data.rounds.maxByOrNull { it.startedAtMs }?.let { data.course(it.courseId) } ?: data.courses.firstOrNull()

    val roundsSinceExport: Int get() = data.roundsSince(device.lastExportMs)
    val showExportReminder: Boolean
        get() = live == null && roundsSinceExport >= ROUNDS_BEFORE_REMINDER && roundsSinceExport > device.reminderClosedAt

    /** A hole of any round. The live hole also has questions and the distance from the phone. */
    fun holeOf(roundId: String, holeId: String): HoleView? {
        if (roundId == live?.round?.id && holeId == hole?.holeId) return hole
        val state = data.state(roundId) ?: return null
        return state.holeView(holeId, nowMs, Device.PHONE, live = false)
    }

    fun holeStats(holeId: String, teeId: String, basketId: String): HoleStats? =
        holeStats(data.rounds, holeId, teeId, basketId)

    /** The statistics of all finished rounds on all courses. */
    val allStats: ThrowStats by lazy { throwStats(data.finished.flatMap { data.state(it).allFacts() }) }

    fun roundStats(roundId: String): ThrowStats? = data.state(roundId)?.let { throwStats(it.allFacts()) }

    fun finishCheck(): FinishCheck? {
        val state = live ?: return null
        fun refs(test: (HoleRecord) -> Boolean) = state.round.holes.filter(test).map { state.holeRef(it.holeId) }
        return FinishCheck(
            total = state.total(),
            notEnded = refs { record -> record.play.let { it.throws.isNotEmpty() && !it.ended } },
            notPlayed = refs { it.play.throws.isEmpty() },
            conflicts = refs { it.hasConflict },
            watchNotConnected = !watchConnected,
        )
    }

    companion object {
        const val ROUNDS_BEFORE_REMINDER = 5
    }
}

private fun AppData.roundsSince(exportMs: Long?) = rounds.count { it.finishedAtMs != null && it.finishedAtMs > (exportMs ?: 0) }

/** The phone part of the app. It holds the only official copy of each round. */
class PhoneApp(
    private val appVersion: Int,
    private val store: PhoneStore,
    private val link: PhoneLink,
    clock: Clock,
    newId: () -> String,
    feedback: (Feedback) -> Unit,
) : Player(Device.PHONE, clock, newId, feedback) {

    private var data: AppData
    private var deviceData: DeviceData
    private var connected = false
    private var watchStatus: WatchStatus? = null
    private var lastMoveId: String? = null
    private var move: Move? = null
    private val inbox = sortedMapOf<Pair<Long, Long>, WatchItem>(compareBy({ it.first }, { it.second }))
    private var resume = Resume.NONE
    /** The day on which the player selected "Continue to play" for a round of an earlier day. */
    private var continuedOnDay: Long? = null
    private var laterForkIds = emptySet<String>()
    private var heldLater = false
    private var hasSafetyCopy: Boolean

    override val live: RoundState? get() = data.live?.let(data::state)
    override val shownHoleId get() = deviceData.holeId

    init {
        val saved = store.load()
        data = saved.first
        deviceData = saved.second
        hasSafetyCopy = store.safetyCopy() != null
        data.live?.let { round ->
            // The app stopped while it looked for a position. That throw becomes an unplaced throw.
            var lost = false
            eachSearch { holeId, mark, _ ->
                lost = true
                commit(holeId, action(Act.PositionNotFound(mark.id)))
            }
            if (deviceData.holeId == null || round.holes.none { it.holeId == deviceData.holeId }) {
                save(device = deviceData.copy(holeId = firstNotEndedHole(round)))
            }
            resume = when {
                isFromEarlierDay(round) -> Resume.ASK_ABOUT_OLD_ROUND
                lost -> Resume.CONTINUES_WITH_LOST_POSITION
                else -> Resume.CONTINUES
            }
        }
        publish()
    }

    private fun isFromEarlierDay(round: Round) = clock.dayOf(round.startedAtMs) != clock.dayOf(clock.nowMs())

    /** Call this each time that the player opens the app. The process possibly started on an earlier day. */
    fun onOpened() {
        val round = data.live ?: return
        if (isFromEarlierDay(round) && continuedOnDay != clock.dayOf(clock.nowMs())) resume = Resume.ASK_ABOUT_OLD_ROUND
    }

    private fun firstNotEndedHole(round: Round) =
        (round.holes.firstOrNull { !it.play.ended } ?: round.holes.first()).holeId

    fun view() = PhoneView(
        data = data,
        device = deviceData,
        nowMs = clock.nowMs(),
        fix = fix,
        watchConnected = connected,
        updateBothApps = watchStatus?.let { it.appVersion != appVersion } ?: false,
        resume = resume,
        watchStatus = watchStatus,
        laterForkIds = laterForkIds,
        showHeldQuestion = deviceData.held.isNotEmpty() && !heldLater,
        hasSafetyCopy = hasSafetyCopy,
    )

    private fun save(new: AppData = data, device: DeviceData = deviceData) {
        val oldCourses = data.courses.associateBy { it.id }
        val oldRounds = data.rounds.associateBy { it.id }
        val newRoundIds = new.rounds.mapTo(HashSet()) { it.id }
        val newCourseIds = new.courses.mapTo(HashSet()) { it.id }
        store.save(
            Change(
                courses = new.courses.filter { oldCourses[it.id] !== it },
                rounds = new.rounds.filter { oldRounds[it.id] !== it },
                deletedRoundIds = oldRounds.keys.filter { it !in newRoundIds },
                deletedCourseIds = oldCourses.keys.filter { it !in newCourseIds },
                watch = new.watch.takeIf { it != data.watch },
                device = device.takeIf { it != deviceData },
            ),
        )
        data = new
        deviceData = device
    }

    private fun publish() {
        val shown = data.live ?: data.finished.firstOrNull()
        link.publish(
            PhoneSync(
                appVersion = appVersion,
                stream = data.watch.stream,
                confirmed = data.watch.confirmed,
                held = deviceData.held.mapNotNullTo(HashSet()) { it.action?.id },
                state = shown?.let(data::state),
                holeId = deviceData.holeId,
                move = move,
            ),
        )
    }

    // Courses

    fun addCourse(name: String, holes: Int, basketsPerHole: Int, teesPerHole: Int): String {
        fun names(number: Int) = if (number <= 1) listOf("Main") else listOf("A", "B", "C").take(number)
        val course = Course(
            id = newId(),
            name = name.trim(),
            holes = (1..holes).map { number ->
                newHole(number.toString(), names(teesPerHole), names(basketsPerHole))
            },
        )
        save(data.copy(courses = data.courses + course))
        return course.id
    }

    /**
     * Adds all courses of a course file, or none. The rounds and the courses of the app do not change.
     * An ID must be new, because old rounds and statistics find their holes by ID.
     */
    fun addCourses(text: String): AddCoursesResult {
        if (data.live != null) return AddCoursesResult.NotDuringARound
        val file = runCatching { CourseFile.read(text) }
            .getOrElse { return AddCoursesResult.NotACourseFile(it.message ?: "The app cannot read the file") }
            ?: return AddCoursesResult.UpdateTheAppFirst
        val known = data.courses.flatMapTo(HashSet()) { it.allIds() }
        val repeated = file.courses.flatMap { it.allIds() }.filter { it in known }
        if (repeated.isNotEmpty()) return AddCoursesResult.AlreadyInTheApp(repeated)
        save(data.copy(courses = data.courses + file.courses))
        return AddCoursesResult.Added(file.courses.map { it.name })
    }

    /** Deletes a course that has no rounds, but not during a round. The player cannot reverse the deletion. */
    fun deleteCourse(courseId: String) {
        if (data.live != null || data.hasRounds(courseId)) return
        save(data.copy(courses = data.courses.filter { it.id != courseId }))
    }

    private fun newHole(name: String, teeNames: List<String>, basketNames: List<String>): Hole {
        val baskets = basketNames.map { Basket(newId(), it) }
        val pars = baskets.associate { it.id to NEW_PAR }
        return Hole(newId(), name, teeNames.map { Tee(newId(), it, pars) }, baskets)
    }

    private fun editCourse(courseId: String, change: (Course) -> Course) {
        if (data.live != null) return
        save(data.copy(courses = data.courses.map { if (it.id == courseId) change(it) else it }))
        publish()
    }

    private fun editHole(courseId: String, holeId: String, change: (Hole) -> Hole) =
        editCourse(courseId) { it.withHole(holeId, change) }

    fun renameCourse(courseId: String, name: String) = editCourse(courseId) { it.copy(name = name.trim()) }

    fun renameHole(courseId: String, holeId: String, name: String) =
        editHole(courseId, holeId) { it.copy(name = name.trim()) }

    fun renameTee(courseId: String, holeId: String, teeId: String, name: String) =
        editHole(courseId, holeId) { hole -> hole.withTee(teeId) { it.copy(name = name.trim()) } }

    fun renameBasket(courseId: String, holeId: String, basketId: String, name: String) =
        editHole(courseId, holeId) { hole -> hole.withBasket(basketId) { it.copy(name = name.trim()) } }

    fun changePar(courseId: String, holeId: String, teeId: String, basketId: String, par: Int) =
        editHole(courseId, holeId) { hole -> hole.withTee(teeId) { it.withPar(basketId, par.coerceAtLeast(1)) } }

    /** A new tee starts with the pars of the first tee. This is also possible from the hole menu. */
    fun addTee(courseId: String, holeId: String, name: String): String {
        val teeId = newId()
        extendHole(courseId, holeId) { it.copy(tees = it.tees + Tee(teeId, name.trim(), it.tees.first().pars)) }
        return teeId
    }

    /** A new basket starts with the pars of the first basket. This is also possible from the hole menu. */
    fun addBasket(courseId: String, holeId: String, name: String): String {
        val basket = Basket(newId(), name.trim())
        extendHole(courseId, holeId) { hole ->
            val first = hole.baskets.first().id
            hole.copy(
                baskets = hole.baskets + basket,
                tees = hole.tees.map { it.withPar(basket.id, it.par(first)) },
            )
        }
        return basket.id
    }

    /** A change that is also possible during a round. */
    private fun extendHole(courseId: String, holeId: String, change: (Hole) -> Hole) {
        save(data.copy(courses = data.courses.map { if (it.id == courseId) it.withHole(holeId, change) else it }))
        publish()
    }

    /** The new hole has the same names of tees and baskets as its neighbor. */
    fun addHole(courseId: String, besideHoleId: String, after: Boolean, name: String) = editCourse(courseId) { course ->
        val index = course.holes.indexOfFirst { it.id == besideHoleId }
        val neighbor = course.holes[index]
        val hole = newHole(name.trim(), neighbor.tees.map { it.name }, neighbor.baskets.map { it.name })
        course.copy(holes = course.holes.toMutableList().apply { add(if (after) index + 1 else index, hole) })
    }

    /** A hole in old rounds becomes hidden. The app deletes a hole that is in no round. The last visible hole stays. */
    fun removeHole(courseId: String, holeId: String) = editCourse(courseId) { course ->
        val used = data.rounds.any { round -> round.holes.any { it.holeId == holeId } }
        when {
            course.visibleHoles.size <= 1 -> course
            used -> course.withHole(holeId) { it.copy(hidden = true) }
            else -> course.copy(holes = course.holes.filter { it.id != holeId })
        }
    }

    fun showHole(courseId: String, holeId: String) = editHole(courseId, holeId) { it.copy(hidden = false) }

    // The round

    fun startRound(courseId: String, teeName: String, basketName: String, firstHoleId: String) {
        if (data.live != null) return
        val holes = data.course(courseId).visibleHoles
        val first = holes.indexOfFirst { it.id == firstHoleId }.coerceAtLeast(0)
        val round = Round(
            id = newId(),
            courseId = courseId,
            startedAtMs = clock.nowMs(),
            holes = (holes.drop(first) + holes.take(first)).map { hole ->
                val tee = hole.teeNamed(teeName)
                val basket = hole.basketNamed(basketName)
                val setup = HoleSetup(tee.id, basket.id, tee.par(basket.id), tee.site.currentId, basket.site.currentId)
                HoleRecord(hole.id, setup)
            },
        )
        resume = Resume.NONE
        move = null
        save(data.copy(rounds = data.rounds + round), deviceData.copy(holeId = round.holes.first().holeId))
        publish()
    }

    fun nextHole(lastThrowInBasket: Boolean = false) {
        if (lastThrowInBasket) inBasket(Feedback.SAVED)
        val holeId = shownHoleId ?: return
        val holes = live?.round?.holes ?: return
        val next = holes.getOrNull(holes.indexOfFirst { it.holeId == holeId } + 1) ?: return
        val watchHoleId = watchStatus?.takeIf { connected && it.roundId == data.live?.id }?.holeId
        move = nextMove(newId(), move, holeId, next.holeId, watchHoleId, clock.nowMs())
        show(next.holeId)
    }

    /** Moves only the phone. */
    fun goTo(holeId: String) {
        if (live?.round?.holes?.none { it.holeId == holeId } != false) return
        move = null
        show(holeId)
    }

    /** For a tap in an open sheet. The watch possibly moved the phone to a different hole after the sheet opened. */
    fun <T> onHole(holeId: String, tap: PhoneApp.() -> T): T {
        if (shownHoleId != holeId) goTo(holeId)
        return tap()
    }

    private fun show(holeId: String) {
        save(device = deviceData.copy(holeId = holeId))
        publish()
    }

    /** Closes the message about the round that continues, or selects "Continue to play". */
    fun continueRound() {
        if (resume == Resume.ASK_ABOUT_OLD_ROUND) continuedOnDay = clock.dayOf(clock.nowMs())
        resume = Resume.NONE
    }

    fun finishRound() {
        val round = data.live ?: return
        eachSearch { holeId, mark, _ -> stopSearch(holeId, mark) }
        // The watch possibly still sends its position. That position then goes to the unplaced throw.
        eachSearch(Device.WATCH) { holeId, mark, _ -> commit(holeId, action(Act.PositionNotFound(mark.id))) }
        resume = Resume.NONE
        move = null
        val finished = data.rounds.map { if (it.id == round.id) data.live!!.copy(finishedAtMs = clock.nowMs()) else it }
        save(data.copy(rounds = finished), deviceData.copy(holeId = null))
        publish()
    }

    /** The player cannot reverse this. */
    fun deleteRound(roundId: String) {
        val messages = deviceData.messages.filter { (it as? SavedMessage.LateThrows)?.roundId != roundId }
        save(data.copy(rounds = data.rounds.filter { it.id != roundId }), deviceData.copy(messages = messages))
        publish()
    }

    override fun commit(holeId: String, action: Action) {
        val state = live ?: return
        apply(state, holeId, action)
    }

    private fun apply(state: RoundState, holeId: String, action: Action) {
        save(data.with(state.applyOnPhone(holeId, action)))
        publish()
    }

    // Corrections, during or after a round

    private fun correct(roundId: String, holeId: String, act: Act) {
        val state = data.state(roundId) ?: return
        apply(state, holeId, action(act))
    }

    fun undo(roundId: String, holeId: String) {
        val state = data.state(roundId) ?: return
        val target = state.round.hole(holeId).actions.newestToUndo() ?: return
        apply(state, holeId, action(Act.Undo(target.id), change = target.change))
    }

    fun plus(roundId: String, holeId: String) = correct(roundId, holeId, Act.Plus)

    fun minus(roundId: String, holeId: String) {
        val record = data.state(roundId)?.round?.hole(holeId) ?: return
        val changed = (record.actions + action(Act.Minus)).play(record.setup)
        if (changed.throws != record.play.throws) correct(roundId, holeId, Act.Minus)
    }

    /** "In the basket" for a past hole that is not ended. */
    fun endHole(roundId: String, holeId: String) {
        if (data.state(roundId)?.round?.hole(holeId)?.play?.ended == false) correct(roundId, holeId, Act.InBasket)
    }

    fun moveLie(roundId: String, holeId: String, throwId: String, lat: Double, lng: Double) {
        val position = Position(newId(), lat, lng, Source.MOVED_BY_HAND, Device.PHONE, null, clock.nowMs())
        correct(roundId, holeId, Act.MoveLie(throwId, position))
    }

    /** "Use my position now". Returns false if there is no good position. */
    fun useMyPosition(roundId: String, holeId: String, throwId: String): Boolean {
        val good = fix?.takeIf { roundId == data.live?.id && it.isGood(device, clock.nowMs()) }
        if (good == null) {
            feel(Feedback.PROBLEM)
            return false
        }
        correct(roundId, holeId, Act.MoveLie(throwId, good.toPosition(newId(), device)))
        return true
    }

    fun setZone(roundId: String, holeId: String, throwId: String, zone: Zone?) =
        correct(roundId, holeId, Act.SetZone(throwId, zone))

    /** [previousLie] is for the reasons that ask for the lie. Lost and Re-throw always use the previous lie. */
    fun setPenalty(roundId: String, holeId: String, throwId: String, reason: PenaltyReason?, previousLie: Boolean) =
        correct(roundId, holeId, Act.SetPenalty(throwId, reason, reason != null && (previousLie || !reason.asksForLie)))

    fun setPutt(roundId: String, holeId: String, throwId: String, choice: PuttChoice) =
        correct(roundId, holeId, Act.SetPutt(throwId, choice))

    fun addThrow(roundId: String, holeId: String, afterThrowId: String?) =
        correct(roundId, holeId, Act.InsertThrow(afterThrowId))

    fun removeThrow(roundId: String, holeId: String, throwId: String) =
        correct(roundId, holeId, Act.RemoveThrow(throwId))

    /** The hole then uses the par and the current position of the new tee. */
    fun setTee(roundId: String, holeId: String, teeId: String) {
        val state = data.state(roundId) ?: return
        val facts = state.facts(holeId)
        if (facts.tee.id == teeId) return
        val tee = facts.hole.tee(teeId)
        correct(roundId, holeId, Act.SetTee(teeId, tee.par(facts.basket.id), tee.site.currentId))
    }

    /** The hole then uses the par and the current position of the new basket. */
    fun setBasket(roundId: String, holeId: String, basketId: String) {
        val state = data.state(roundId) ?: return
        val facts = state.facts(holeId)
        if (facts.basket.id == basketId) return
        val basket = facts.hole.basket(basketId)
        correct(roundId, holeId, Act.SetBasket(basketId, facts.tee.par(basketId), basket.site.currentId))
    }

    /** The par of the live hole, for its tee and its basket. The new par is also for later rounds. */
    fun setPar(par: Int) {
        val state = live ?: return
        val holeId = shownHoleId ?: return
        val facts = state.facts(holeId)
        if (par < 1 || par == facts.par) return
        correct(state.round.id, holeId, Act.SetPar(facts.tee.id, facts.basket.id, par, facts.par))
    }

    /** A second mark of a tee or a basket. Returns false if there is no good position. */
    fun markAgain(site: SiteKind, how: MarkedAgain, siteId: String? = null): Boolean = markSite(site, how, siteId)

    /** The distance from the old mark, for the question "Why do you mark it again?". */
    fun distanceFromMark(site: SiteKind, siteId: String? = null): Double? {
        val facts = live?.facts(shownHoleId ?: return null) ?: return null
        val old = facts.positionOf(site, siteId) ?: return null
        return fix?.takeIf { it.isGood(device, clock.nowMs()) }?.let { distanceM(it.lat, it.lng, old.lat, old.lng) }
    }

    /** The app looks for positions only while the live round is visible. */
    fun onGpsStopped() {
        fix = null
    }

    // The watch

    fun onConnection(isConnected: Boolean) {
        connected = isConnected
    }

    /** [version] is the version of the watch app. [status] is null if this app cannot read the message. */
    fun onWatchStatus(version: Int, status: WatchStatus?) {
        val wasDifferent = watchStatus?.appVersion != appVersion
        watchStatus = status?.copy(appVersion = version) ?: WatchStatus(version)
        val move = status?.move
        if (version == appVersion && move != null && move.id != lastMoveId) {
            lastMoveId = move.id
            if (status.roundId == data.live?.id && move.moves(shownHoleId, clock.nowMs())) goTo(move.toHoleId)
        }
        if (wasDifferent) receiveInOrder()
    }

    /** Receives an item one or more times, and in any order. */
    fun onWatchItem(item: WatchItem) {
        inbox[item.stream to item.number] = item
        receiveInOrder()
    }

    private fun receiveInOrder() {
        // Different versions possibly have different rules. The watch keeps its items until the update.
        if (watchStatus?.let { it.appVersion != appVersion } == true) return
        inbox.keys.lastOrNull { (stream, number) -> stream > data.watch.stream && number == 1L }?.let { (stream, _) ->
            save(data.copy(watch = WatchCursor(stream)))
        }
        val before = data.watch
        inbox.keys.removeAll { (stream, number) ->
            stream < before.stream || (stream == before.stream && number <= before.confirmed)
        }
        while (true) {
            val item = inbox.remove(data.watch.stream to data.watch.confirmed + 1) ?: break
            receive(item, data.watch.copy(confirmed = item.number))
        }
        // The watch possibly did not receive the last confirmation, thus the phone always answers.
        publish()
    }

    private fun receive(item: WatchItem, cursor: WatchCursor, device: DeviceData = deviceData) {
        val before = data.state(item.roundId)
        if (before == null) {
            val known = deviceData.held.any { it.action?.id == item.action?.id }
            val hold = item.action != null && !known
            if (hold) heldLater = false
            save(
                data.copy(watch = cursor),
                if (hold) deviceData.copy(held = deviceData.held + item) else deviceData,
            )
            return
        }
        val after = before.receive(item)
        save(data.with(after).copy(watch = cursor), device.copy(messages = messagesAfter(item, before, after)))
    }

    private fun messagesAfter(item: WatchItem, before: RoundState, after: RoundState): List<SavedMessage> {
        val messages = deviceData.messages
        val record = before.round.holes.firstOrNull { it.holeId == item.holeId } ?: return messages
        val action = item.action
        if (action != null && action.id !in record.watchActionIds && before.isSecondFirstMark(item.holeId, action.act)) {
            val site = (action.act as Act.MarkSite).site
            return messages + SavedMessage.BothMarked(site, before.course.hole(item.holeId).name)
        }
        if (!before.round.finished) return messages
        val play = after.round.hole(item.holeId).play
        val added = play.throws.size - record.play.throws.size
        if (added == 0 && play.score == record.play.score) return messages
        val old = messages.filterIsInstance<SavedMessage.LateThrows>().firstOrNull { it.roundId == item.roundId }
        val throws = maxOf(0, (old?.throws ?: 0) + added)
        val message = SavedMessage.LateThrows(item.roundId, throws, (old?.holeIds.orEmpty() + item.holeId).distinct())
        return messages.filter { it != old } + message
    }

    fun closeMessage(message: SavedMessage) =
        save(device = deviceData.copy(messages = deviceData.messages.filter { it != message }))

    /** Deletes the actions for a round that is not in the app. The watch then deletes them too. */
    fun deleteHeld() {
        save(device = deviceData.copy(held = emptyList()))
        publish()
    }

    /** The watch keeps its actions. The question shows again after the next start of the app. */
    fun heldLater() {
        heldLater = true
    }

    fun chooseVersion(roundId: String, holeId: String, version: Device) {
        val state = data.state(roundId) ?: return
        val fork = state.round.hole(holeId).fork ?: return
        save(data.with(state.chooseVersion(holeId, fork.id, version, Device.PHONE)))
        publish()
    }

    fun later(forkId: String) {
        laterForkIds = laterForkIds + forkId
    }

    // Export and import

    fun exportText(): String = Export.write(data, clock.nowMs())

    /** Call this when the share menu opens. The app cannot know if the copy arrived. */
    fun onExported() = save(device = deviceData.copy(lastExportMs = clock.nowMs(), reminderClosedAt = 0))

    fun closeExportReminder() =
        save(device = deviceData.copy(reminderClosedAt = data.roundsSince(deviceData.lastExportMs)))

    fun checkImport(text: String): ImportCheck {
        if (data.live != null) return ImportCheck.NotDuringARound
        val file = when (val result = Export.read(text)) {
            ReadResult.Newer -> return ImportCheck.UpdateTheAppFirst
            ReadResult.NotAnExport -> return ImportCheck.NotAnExport
            is ReadResult.Ok -> result.file
        }
        val inFile = file.data.rounds.mapTo(HashSet()) { it.id }
        return ImportCheck.Ready(
            file = file,
            roundsInFile = file.data.rounds.size,
            roundsOnPhone = data.rounds.size,
            missingRounds = data.rounds.filter { it.id !in inFile },
            phoneIsEmpty = data.isEmpty,
        )
    }

    /** Replaces all data. The old data becomes the safety copy. */
    fun import(file: ExportFile) {
        if (data.live != null) return
        // The player has this file, thus its date is the date of the last export.
        replaceAll(file.data, lastExportMs = file.exportedAtMs)
    }

    /** Exchanges the safety copy and the current data, thus the player can reverse it. */
    fun goBackToOldData(): Boolean {
        if (data.live != null) return false
        val copy = store.safetyCopy()?.let(Export::read) as? ReadResult.Ok ?: return false
        replaceAll(copy.file.data, deviceData.lastExportMs)
        return true
    }

    private fun replaceAll(new: AppData, lastExportMs: Long?) {
        val live = new.live
        val device = deviceData.copy(
            holeId = live?.let(::firstNotEndedHole),
            lastExportMs = lastExportMs,
            reminderClosedAt = 0,
            messages = emptyList(),
        )
        val safetyCopy = if (data.isEmpty) null else exportText()
        store.replaceAll(new, device, safetyCopy)
        if (safetyCopy != null) hasSafetyCopy = true
        data = new
        deviceData = device
        move = null
        resume = if (live == null) Resume.NONE else Resume.ASK_ABOUT_OLD_ROUND
        applyHeld()
        publish()
    }

    /** If the new data has the round of the held actions, the normal rules apply to them. */
    private fun applyHeld() {
        for (item in deviceData.held) {
            if (data.state(item.roundId) == null) continue
            // One transaction moves the action. A stop of the app cannot lose it.
            receive(item, data.watch, deviceData.copy(held = deviceData.held - item))
        }
    }
}
