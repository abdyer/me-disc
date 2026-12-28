package com.andydyer.medisc.shared

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class PenaltyReason(val asksForLie: Boolean) {
    @SerialName("ob") OB(true),
    @SerialName("mandatory") MANDATORY(true),
    @SerialName("lost") LOST(false),
    @SerialName("rethrow") RETHROW(false),
    @SerialName("other") OTHER(true),
}

@Serializable
enum class Zone {
    @SerialName("fairway") FAIRWAY,
    @SerialName("off") OFF_FAIRWAY,
    @SerialName("c1") CIRCLE_1,
    @SerialName("c2") CIRCLE_2,
    @SerialName("ob") OUT_OF_BOUNDS,
    @SerialName("basket") BASKET,
}

@Serializable
enum class PuttChoice {
    @SerialName("0-11") FT_0_11,
    @SerialName("11-33") FT_11_33,
    @SerialName("33-66") FT_33_66,
    @SerialName("none") NOT_A_PUTT,
}

/** The place from which the player makes the next throw. */
sealed interface Lie {
    data class At(val position: Position) : Lie
    data object Previous : Lie
    data object Unknown : Lie
}

data class Throw(
    /** The ID of the action that added the throw. */
    val id: String,
    val lie: Lie = Lie.Unknown,
    /** The landing zone from the player. [Hole facts][HoleFacts] adds the calculated zones. */
    val zone: Zone? = null,
    val penalty: PenaltyReason? = null,
    /** The choice of the player. Null means that the range is not confirmed. */
    val putt: PuttChoice? = null,
    val inBasket: Boolean = false,
    val byMark: Boolean = false,
    /** The device still looks for the position. */
    val finding: Boolean = false,
    /** A basket throw keeps its putt range from this position after + or −. */
    val puttFrom: Position? = null,
)

/** The facts of a hole at the start of the round. */
@Serializable
data class HoleSetup(
    val teeId: String,
    val basketId: String,
    val par: Int,
    val teePositionId: String? = null,
    val basketPositionId: String? = null,
)

/** The result of all actions on one hole. The app always calculates it from the actions. */
data class HolePlay(
    val setup: HoleSetup,
    val throws: List<Throw> = emptyList(),
    /** The answer for the putt that the player did not make yet. */
    val nextPutt: PuttChoice? = null,
    val skipped: Set<SiteKind> = emptySet(),
) {
    val ended get() = throws.lastOrNull()?.inBasket == true
    val score get() = throws.size + throws.count { it.penalty != null }

    /** The start of a throw: the tee, a position, or not known. */
    fun startOf(index: Int): Start {
        for (i in index - 1 downTo 0) {
            when (val lie = throws[i].lie) {
                is Lie.At -> return Start.At(lie.position)
                Lie.Unknown -> return Start.Unknown
                Lie.Previous -> Unit
            }
        }
        return Start.Tee
    }
}

sealed interface Start {
    data object Tee : Start
    data class At(val position: Position) : Start
    data object Unknown : Start
}

/** One tap on one device. The log of a hole keeps all of them in order. */
@Serializable
data class Action(
    val id: String,
    val device: Device,
    val timeMs: Long,
    val act: Act,
    /**
     * True if the action changes the throws. Only these actions can make a conflict.
     * A position, an answer, and a mark of a tee or a basket cannot.
     */
    val change: Boolean,
    /** The number of a change on the phone. It shows if the watch had received the change. */
    val phoneChange: Int = 0,
)

@Serializable
enum class MarkedAgain {
    @SerialName("first") FIRST_MARK,
    @SerialName("moved") IT_MOVED,
    @SerialName("correct") CORRECT_THE_POSITION,
}

@Serializable
sealed interface Act {
    /** Only a throw act or a correction changes the throws. */
    val changesThrows: Boolean get() = false
    val canUndo: Boolean get() = changesThrows

    @Serializable @SerialName("mark")
    data class Mark(val position: Position? = null) : Act {
        override val changesThrows get() = true
    }

    @Serializable @SerialName("basket")
    data object InBasket : Act {
        override val changesThrows get() = true
    }

    /** "Here" has a position, or looks for one. */
    @Serializable @SerialName("penalty")
    data class Penalty(val reason: PenaltyReason, val here: Boolean, val position: Position? = null) : Act {
        override val changesThrows get() = true
    }

    @Serializable @SerialName("plus")
    data object Plus : Act {
        override val changesThrows get() = true
    }

    @Serializable @SerialName("minus")
    data object Minus : Act {
        override val changesThrows get() = true
    }

    @Serializable @SerialName("undo")
    data class Undo(val actionId: String) : Act

    @Serializable @SerialName("found")
    data class PositionFound(val actionId: String, val position: Position) : Act

    @Serializable @SerialName("notFound")
    data class PositionNotFound(val actionId: String) : Act

    @Serializable @SerialName("fairway")
    data class AnswerFairway(val throwId: String, val onFairway: Boolean) : Act

    /** The answer is for the throw after [afterThrowId]. That throw possibly does not exist yet. */
    @Serializable @SerialName("putt")
    data class AnswerPutt(val afterThrowId: String, val choice: PuttChoice) : Act

    @Serializable @SerialName("skip")
    data class SkipPrompt(val site: SiteKind) : Act

    @Serializable @SerialName("site")
    data class MarkSite(
        val site: SiteKind,
        val teeId: String,
        val basketId: String,
        val position: Position,
        val how: MarkedAgain,
        /** The wrong position that "Correct the position" replaced. */
        val replaced: Position? = null,
    ) : Act {
        override val canUndo get() = true
    }

    @Serializable @SerialName("tee")
    data class SetTee(val teeId: String, val par: Int, val positionId: String?) : Act {
        override val canUndo get() = true
    }

    @Serializable @SerialName("toBasket")
    data class SetBasket(val basketId: String, val par: Int, val positionId: String?) : Act {
        override val canUndo get() = true
    }

    @Serializable @SerialName("par")
    data class SetPar(val teeId: String, val basketId: String, val par: Int, val before: Int) : Act {
        override val canUndo get() = true
    }

    @Serializable @SerialName("moveLie")
    data class MoveLie(val throwId: String, val position: Position) : Act {
        override val changesThrows get() = true
    }

    @Serializable @SerialName("setZone")
    data class SetZone(val throwId: String, val zone: Zone?) : Act {
        override val changesThrows get() = true
    }

    @Serializable @SerialName("setPenalty")
    data class SetPenalty(val throwId: String, val reason: PenaltyReason?, val previousLie: Boolean) : Act {
        override val changesThrows get() = true
    }

    @Serializable @SerialName("setPutt")
    data class SetPutt(val throwId: String, val choice: PuttChoice?) : Act {
        override val changesThrows get() = true
    }

    /** Null means before the first throw. */
    @Serializable @SerialName("insert")
    data class InsertThrow(val afterThrowId: String?) : Act {
        override val changesThrows get() = true
    }

    @Serializable @SerialName("remove")
    data class RemoveThrow(val throwId: String) : Act {
        override val changesThrows get() = true
    }
}

/** The actions that Undo did not reverse. */
fun List<Action>.effective(): List<Action> {
    val undone = mapNotNullTo(HashSet()) { (it.act as? Act.Undo)?.actionId }
    return filter { it.act !is Act.Undo && it.id !in undone }
}

/** The action that the next Undo reverses. */
fun List<Action>.newestToUndo(): Action? = effective().lastOrNull { it.act.canUndo }

/** Applies the rules of a throw to all actions of a hole. */
fun List<Action>.play(setup: HoleSetup): HolePlay = effective().fold(HolePlay(setup), ::applyTo)

private fun applyTo(play: HolePlay, action: Action): HolePlay {
    val throws = play.throws
    return when (val act = action.act) {
        is Act.Mark -> if (play.ended) play else play.append(
            Throw(action.id, lieAt(act.position), byMark = true, finding = act.position == null),
        )
        Act.InBasket -> if (play.ended) play else play.append(Throw(action.id, inBasket = true))
        is Act.Penalty -> if (play.ended) play else play.append(
            Throw(
                id = action.id,
                lie = if (act.here) lieAt(act.position) else Lie.Previous,
                penalty = act.reason,
                finding = act.here && act.position == null,
            ),
        )
        Act.Plus -> if (play.ended) play.insert(throws.lastIndex, Throw(action.id)) else play.append(Throw(action.id))
        Act.Minus -> {
            val index = if (play.ended) throws.lastIndex - 1 else throws.lastIndex
            val target = throws.getOrNull(index)
            when {
                target == null -> play
                target.penalty != null -> play.edit(target.id) { it.copy(penalty = null) }
                else -> play.keepLastPutt().without(target.id)
            }
        }
        is Act.Undo -> play
        is Act.PositionFound -> play.edit(act.actionId) {
            if (it.finding || it.lie == Lie.Unknown) it.copy(lie = Lie.At(act.position), finding = false) else it
        }
        is Act.PositionNotFound -> play.edit(act.actionId) { it.copy(finding = false) }
        is Act.AnswerFairway -> play.edit(act.throwId) {
            it.copy(zone = if (act.onFairway) Zone.FAIRWAY else Zone.OFF_FAIRWAY)
        }
        is Act.AnswerPutt -> {
            val index = throws.indexOfFirst { it.id == act.afterThrowId }
            val next = throws.getOrNull(index + 1)
            when {
                index < 0 -> play
                next == null -> play.copy(nextPutt = act.choice)
                else -> play.edit(next.id) { it.copy(putt = act.choice) }
            }
        }
        is Act.SkipPrompt -> play.copy(skipped = play.skipped + act.site)
        is Act.MarkSite -> play.copy(setup = play.setup.afterMark(act))
        is Act.SetTee -> play.copy(
            setup = play.setup.copy(teeId = act.teeId, par = act.par, teePositionId = act.positionId),
        )
        is Act.SetBasket -> play.copy(
            setup = play.setup.copy(basketId = act.basketId, par = act.par, basketPositionId = act.positionId),
        )
        is Act.SetPar ->
            if (play.setup.teeId == act.teeId && play.setup.basketId == act.basketId) play.copy(setup = play.setup.copy(par = act.par)) else play
        is Act.MoveLie -> {
            val next = throws.getOrNull(throws.indexOfFirst { it.id == act.throwId } + 1)
            play.edit(act.throwId) { it.copy(lie = Lie.At(act.position), finding = false) }
                .edit(next?.id) { it.copy(puttFrom = null) }
        }
        is Act.SetZone -> play.edit(act.throwId) { it.copy(zone = act.zone) }
        is Act.SetPenalty -> play.edit(act.throwId) {
            it.copy(penalty = act.reason, lie = if (act.previousLie) Lie.Previous else it.lie)
        }
        is Act.SetPutt -> play.edit(act.throwId) { it.copy(putt = act.choice) }
        is Act.InsertThrow -> {
            val index = throws.indexOfFirst { it.id == act.afterThrowId } + 1
            when {
                act.afterThrowId != null && index == 0 -> play
                index == throws.size && !play.ended -> play.append(Throw(action.id))
                else -> play.insert(index.coerceAtMost(if (play.ended) throws.lastIndex else throws.size), Throw(action.id))
            }
        }
        // The putt then starts from a different lie, thus it gets a new suggestion.
        is Act.RemoveThrow -> play.without(act.throwId)
    }
}

private fun lieAt(position: Position?) = if (position == null) Lie.Unknown else Lie.At(position)

private fun HoleSetup.afterMark(act: Act.MarkSite): HoleSetup = when {
    act.how == MarkedAgain.CORRECT_THE_POSITION -> this
    // The player can mark a tee or a basket that this hole does not use.
    act.site == SiteKind.BASKET -> if (act.basketId == basketId) copy(basketPositionId = act.position.id) else this
    act.teeId == teeId -> copy(teePositionId = act.position.id)
    else -> this
}

private fun HolePlay.append(new: Throw) = copy(throws = throws + new.copy(putt = nextPutt), nextPutt = null)

private fun HolePlay.insert(index: Int, new: Throw): HolePlay {
    val kept = if (index == throws.lastIndex) keepLastPutt() else this
    return kept.copy(throws = kept.throws.toMutableList().apply { add(index, new) })
}

/** The basket throw keeps its putt range when the throw before it changes. */
private fun HolePlay.keepLastPutt(): HolePlay {
    val last = throws.lastOrNull()?.takeIf { it.inBasket && it.puttFrom == null } ?: return this
    val start = startOf(throws.lastIndex) as? Start.At ?: return this
    return edit(last.id) { it.copy(puttFrom = start.position) }
}

/** An answer for the next throw belongs to the lie of the last throw. It goes away with that lie. */
private fun HolePlay.without(throwId: String) = copy(
    throws = throws.filter { it.id != throwId },
    nextPutt = nextPutt.takeIf { throws.lastOrNull()?.id != throwId },
)

private fun HolePlay.edit(throwId: String?, change: (Throw) -> Throw) =
    copy(throws = throws.map { if (it.id == throwId) change(it) else it })
