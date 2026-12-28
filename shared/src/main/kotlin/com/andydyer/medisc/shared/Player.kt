package com.andydyer.medisc.shared

import java.time.Instant
import java.time.ZoneId

/** The time and the calendar. A test replaces it. */
interface Clock {
    fun nowMs(): Long

    /** A number for the calendar day of a time, in the time zone of the player. */
    fun dayOf(timeMs: Long): Long
}

/** The clock of the device. */
object SystemClock : Clock {
    override fun nowMs() = System.currentTimeMillis()
    override fun dayOf(timeMs: Long) =
        Instant.ofEpochMilli(timeMs).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
}

/** What the player feels after a tap. The watch vibrates for each value. */
enum class Feedback { SAVED, READY, PROBLEM }

/** The taps that are the same on the phone and on the watch. */
abstract class Player internal constructor(
    protected val device: Device,
    protected val clock: Clock,
    protected val newId: () -> String,
    private val feedback: (Feedback) -> Unit,
) {
    protected var fix: GpsFix? = null

    /** The live round, with all actions that this device knows. */
    abstract val live: RoundState?
    abstract val shownHoleId: String?

    /** Saves the action before it returns. */
    protected abstract fun commit(holeId: String, action: Action)

    protected fun feel(value: Feedback) = feedback(value)

    protected fun hole(): HoleRecord? = live?.round?.let { round -> shownHoleId?.let(round::hole) }

    protected fun action(act: Act, change: Boolean = act.changesThrows, id: String = newId()) =
        Action(id, device, clock.nowMs(), act, change)

    private fun goodPosition(id: String): Position? =
        fix?.takeIf { it.isGood(device, clock.nowMs()) }?.toPosition(id, device)

    fun mark() {
        val hole = hole() ?: return
        if (hole.play.ended || hole.ignoresMark(clock.nowMs())) return
        val id = newId()
        commit(hole.holeId, action(Act.Mark(goodPosition(id)), id = id))
        feel(Feedback.SAVED)
    }

    fun inBasket() = inBasket(Feedback.READY)

    protected fun inBasket(feedback: Feedback) {
        val hole = hole()?.takeIf { !it.play.ended } ?: return
        commit(hole.holeId, action(Act.InBasket))
        feel(feedback)
    }

    /** [here] is only for the reasons that ask for the lie. */
    fun penalty(reason: PenaltyReason, here: Boolean) {
        val hole = hole()?.takeIf { !it.play.ended } ?: return
        val atPosition = here && reason.asksForLie
        if (atPosition && hole.ignoresMark(clock.nowMs())) return
        val id = newId()
        val position = if (atPosition) goodPosition(id) else null
        commit(hole.holeId, action(Act.Penalty(reason, atPosition, position), id = id))
        feel(Feedback.SAVED)
    }

    fun plus() {
        val hole = hole() ?: return
        commit(hole.holeId, action(Act.Plus))
        feel(Feedback.SAVED)
    }

    fun minus() {
        val hole = hole() ?: return
        val minus = action(Act.Minus)
        if ((hole.actions + minus).play(hole.setup).throws == hole.play.throws) return
        commit(hole.holeId, minus)
        feel(Feedback.SAVED)
    }

    fun undo() {
        val hole = hole() ?: return
        val target = hole.actions.newestToUndo() ?: return
        commit(hole.holeId, action(Act.Undo(target.id), change = target.change))
        feel(Feedback.SAVED)
    }

    fun answerFairway(throwId: String, onFairway: Boolean) {
        val hole = hole() ?: return
        commit(hole.holeId, action(Act.AnswerFairway(throwId, onFairway)))
    }

    fun answerPutt(afterThrowId: String, choice: PuttChoice) {
        val hole = hole() ?: return
        commit(hole.holeId, action(Act.AnswerPutt(afterThrowId, choice)))
    }

    fun skipPrompt(site: SiteKind) {
        val hole = hole() ?: return
        commit(hole.holeId, action(Act.SkipPrompt(site)))
    }

    /**
     * Marks a tee or a basket that has no position. Returns false if there is no good position.
     * [siteId] is the ID of the tee or the basket. Null means the one that the player uses on this hole.
     */
    fun markFirst(site: SiteKind, siteId: String? = null): Boolean = markSite(site, MarkedAgain.FIRST_MARK, siteId)

    /** The position of a tee or a basket, also if the player does not use it on this hole. */
    protected fun HoleFacts.positionOf(site: SiteKind, siteId: String?): Position? {
        val used = if (site == SiteKind.TEE) tee.id else basket.id
        return if (siteId == null || siteId == used) position(site) else hole.site(site, siteId, siteId).current
    }

    protected fun markSite(site: SiteKind, how: MarkedAgain, siteId: String?): Boolean {
        val state = live ?: return false
        val holeId = shownHoleId ?: return false
        val facts = state.facts(holeId)
        val used = facts.positionOf(site, siteId)
        val replaced = used.takeIf { how == MarkedAgain.CORRECT_THE_POSITION }
        val position = goodPosition(replaced?.id ?: newId())
        if (position == null) {
            feel(Feedback.PROBLEM)
            return false
        }
        val act = Act.MarkSite(
            site = site,
            teeId = siteId.takeIf { site == SiteKind.TEE } ?: facts.tee.id,
            basketId = siteId.takeIf { site == SiteKind.BASKET } ?: facts.basket.id,
            position = position,
            how = how,
            replaced = replaced,
        )
        if (state.isSecondFirstMark(holeId, act)) return false
        commit(holeId, action(act))
        feel(Feedback.SAVED)
        return true
    }

    /** A new position from the GPS of this device. */
    open fun onFix(fix: GpsFix) {
        this.fix = fix
        if (!fix.isGood(device, clock.nowMs())) return
        eachSearch { holeId, mark, expired ->
            if (!expired) commit(holeId, action(Act.PositionFound(mark.id, fix.toPosition(mark.id, device))))
        }
    }

    /** Call this each second while a round is live. */
    open fun tick() = eachSearch { holeId, mark, expired -> if (expired) stopSearch(holeId, mark) }

    protected fun stopSearch(holeId: String, mark: Action) {
        commit(holeId, action(Act.PositionNotFound(mark.id)))
        feel(Feedback.PROBLEM)
    }

    /** All marks of a device that have no position yet. */
    protected fun eachSearch(of: Device = device, use: (holeId: String, mark: Action, expired: Boolean) -> Unit) {
        val state = live ?: return
        for (hole in state.round.holes) {
            // Most holes have no search. This check is fast.
            if (hole.actions.none { it.isSearch() }) continue
            val finding = hole.play.throws.filter { it.finding }.mapTo(HashSet()) { it.id }
            for (mark in hole.actions.filter { it.id in finding && it.device == of }) {
                use(hole.holeId, mark, clock.nowMs() - mark.timeMs >= GpsLimits.SEARCH_MS)
            }
        }
    }

    private fun Action.isSearch() = when (val act = act) {
        is Act.Mark -> act.position == null
        is Act.Penalty -> act.here && act.position == null
        else -> false
    }
}
