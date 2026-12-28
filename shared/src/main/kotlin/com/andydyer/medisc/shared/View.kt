package com.andydyer.medisc.shared

import kotlin.math.abs

/** The buttons in the center of the hole screen. */
enum class Band { MARK, MARK_AND_BASKET, MISSED_AND_BASKET }

enum class MarkState { READY, FINDING, MARKED }

sealed interface Question {
    data class Fairway(val throwId: String) : Question
    data class PuttRange(val afterThrowId: String, val suggested: PuttChoice) : Question
}

/** The distance from the device to the basket. */
data class BasketDistance(val meters: Double, val errorM: Double) {
    val approximate get() = errorM > GpsLimits.MAX_GOOD_ERROR_M
}

data class VersionSummary(val score: Int, val throws: Int)

data class ConflictView(val forkId: String, val watch: VersionSummary, val phone: VersionSummary)

/** All that a device shows for one hole. The screens contain no rules. */
class HoleView(
    val roundId: String,
    val holeId: String,
    val facts: HoleFacts,
    val live: Boolean,
    val canUndo: Boolean,
    val markState: MarkState,
    val distance: BasketDistance?,
    val question: Question?,
    val prompt: SiteKind?,
    val conflict: ConflictView?,
    val previousHole: HoleRef?,
    /** Null after the last hole of the round. */
    val nextHole: HoleRef?,
) {
    val name get() = facts.hole.name
    val teeName get() = facts.tee.name
    val basketName get() = facts.basket.name
    val par get() = facts.par
    val score get() = facts.score
    val throws get() = facts.throws
    val ended get() = facts.ended
    val started get() = throws.isNotEmpty()

    val band: Band = when {
        !started -> Band.MARK
        distance == null || distance.approximate -> Band.MARK_AND_BASKET
        distance.meters <= CIRCLE_2_M -> Band.MISSED_AND_BASKET
        else -> Band.MARK
    }

    /**
     * The throw before the putt that "Putt range" changes. This is the next throw, or the last throw
     * of an ended hole. Null if that throw starts from the tee.
     */
    val puttAfterThrowId: String? = if (ended) {
        if (throws.last().fromTee) null else throws[throws.size - 2].id
    } else {
        if (facts.nextIsFromTee) null else throws.last().id
    }

    /** The present choice for "Putt range", if there is one. */
    val puttChoice: Putt? = if (ended) {
        throws.last().putt
    } else {
        facts.play.nextPutt?.let { Putt(it, confirmed = true) }
            ?: facts.suggestedNextPutt?.let { Putt(it, confirmed = false) }
    }
}

data class HoleRef(val id: String, val name: String)

/** Only ended holes count in the total and in the comparison with par. */
data class RoundTotal(val score: Int, val par: Int, val endedHoles: Int, val holes: Int)

fun RoundState.total(): RoundTotal {
    val plays = round.holes.map { it.play }
    val ended = plays.filter { it.ended }
    return RoundTotal(ended.sumOf { it.score }, ended.sumOf { it.setup.par }, ended.size, plays.size)
}

fun RoundState.holeRef(holeId: String) = HoleRef(holeId, course.hole(holeId).name)

/** The view of one hole. A past hole has no questions, prompts or distance from the device. */
fun RoundState.holeView(
    holeId: String,
    nowMs: Long,
    device: Device,
    fix: GpsFix? = null,
    live: Boolean = true,
): HoleView {
    val record = round.hole(holeId)
    val facts = facts(holeId)
    val index = round.holes.indexOf(record)
    val basket = facts.basketPosition
    val distance = fix
        ?.takeIf { live && basket != null && it.isFrom(device, nowMs, GpsLimits.MAX_DISPLAY_AGE_MS) }
        ?.let { BasketDistance(distanceM(it.lat, it.lng, basket!!.lat, basket.lng), it.accuracyM) }
    return HoleView(
        roundId = round.id,
        holeId = holeId,
        facts = facts,
        live = live,
        canUndo = record.actions.newestToUndo() != null,
        markState = record.markState(nowMs),
        distance = distance,
        question = if (live) facts.question() else null,
        prompt = if (live) facts.prompt() else null,
        conflict = record.fork?.takeIf { record.hasConflict }?.let {
            val phone = record.phonePlay!!
            ConflictView(it.id, facts.play.summary(), phone.summary())
        },
        previousHole = round.holes.getOrNull(index - 1)?.let { holeRef(it.holeId) },
        nextHole = round.holes.getOrNull(index + 1)?.let { holeRef(it.holeId) },
    )
}

private fun HolePlay.summary() = VersionSummary(score, throws.size)

private fun HoleFacts.question(): Question? {
    if (ended || throws.isEmpty()) return null
    val last = throws.last()
    if (throws.size == 1 && last.source.byMark && !last.finding && last.penalty == null && last.zone == null) {
        return Question.Fairway(last.id)
    }
    val suggested = suggestedNextPutt
    return if (suggested != null && play.nextPutt == null) Question.PuttRange(last.id, suggested) else null
}

private fun HoleFacts.prompt(): SiteKind? = when {
    throws.isEmpty() && teePosition == null && SiteKind.TEE !in play.skipped -> SiteKind.TEE
    ended && basketPosition == null && SiteKind.BASKET !in play.skipped -> SiteKind.BASKET
    else -> null
}

/** The newest mark, or "Here" after a penalty, that Undo did not reverse. */
private fun HoleRecord.newestMark(): Action? =
    actions.effective().lastOrNull { it.act is Act.Mark || (it.act as? Act.Penalty)?.here == true }

/** True for 5 seconds after a mark on one of the two devices. */
fun HoleRecord.ignoresMark(nowMs: Long): Boolean =
    newestMark()?.let { abs(nowMs - it.timeMs) < GpsLimits.DOUBLE_MARK_MS } ?: false

private fun HoleRecord.markState(nowMs: Long): MarkState {
    val mark = newestMark() ?: return MarkState.READY
    val finding = play.throws.any { it.id == mark.id && it.finding }
    return when {
        finding && nowMs - mark.timeMs < GpsLimits.SEARCH_MS -> MarkState.FINDING
        ignoresMark(nowMs) -> MarkState.MARKED
        else -> MarkState.READY
    }
}
