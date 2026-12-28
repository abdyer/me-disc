package com.andydyer.medisc.shared

/** The putt range of a throw or of the next throw. */
data class Putt(val choice: PuttChoice, val confirmed: Boolean)

/** The calculated facts of one throw. A null distance is not known. */
data class ThrowFacts(
    val number: Int,
    val source: Throw,
    val start: Position?,
    val fromTee: Boolean,
    /** The place where the next throw starts, or the basket for the last throw. */
    val end: Position?,
    val distanceM: Double?,
    val lieToBasketM: Double?,
    val zone: Zone?,
    /** The zone comes from the position or from the penalty, thus the player cannot change it. */
    val zoneIsCalculated: Boolean,
    val putt: Putt?,
) {
    val id get() = source.id
    val penalty get() = source.penalty
    val inBasket get() = source.inBasket
    val finding get() = source.finding

    /** The position of the lie, if the lie has its own position. */
    val lie: Position? get() = (source.lie as? Lie.At)?.position
    val unplaced get() = source.lie == Lie.Unknown && !inBasket && !finding
    val fairwayHit: Boolean?
        get() = when {
            penalty != null -> false
            zone == null -> null
            else -> zone != Zone.OFF_FAIRWAY && zone != Zone.OUT_OF_BOUNDS
        }
}

/** The facts of one hole. They come from the throws and the positions of the tee and the basket. */
class HoleFacts(val hole: Hole, val play: HolePlay) {
    val tee: Tee = hole.tee(play.setup.teeId)
    val basket: Basket = hole.basket(play.setup.basketId)
    val par get() = play.setup.par
    val score get() = play.score
    val ended get() = play.ended
    val teePosition: Position? = tee.site.usedBy(play.setup.teePositionId)
    val basketPosition: Position? = basket.site.usedBy(play.setup.basketPositionId)

    fun position(site: SiteKind) = if (site == SiteKind.TEE) teePosition else basketPosition
    val throws: List<ThrowFacts> = play.throws.mapIndexed(::facts)

    /** The last lie, from which the player makes the next throw. */
    val nextStart: Position? = position(play.startOf(play.throws.size))
    val nextIsFromTee = play.startOf(play.throws.size) == Start.Tee
    val suggestedNextPutt: PuttChoice? = if (nextIsFromTee) null else rangeFrom(nextStart)

    private fun position(start: Start): Position? = when (start) {
        is Start.At -> start.position
        Start.Tee -> teePosition
        Start.Unknown -> null
    }

    private fun toBasket(from: Position?): Double? {
        return distanceM(from ?: return null, basketPosition ?: return null)
    }

    private fun rangeFrom(position: Position?) = toBasket(position)?.let(::puttRangeOf)

    private fun facts(index: Int, thrown: Throw): ThrowFacts {
        val startPlace = play.startOf(index)
        val start = position(startPlace)
        val lie = (thrown.lie as? Lie.At)?.position
        val lieToBasket = toBasket(lie)
        val calculatedZone = when {
            thrown.inBasket -> Zone.BASKET
            thrown.penalty == PenaltyReason.OB -> Zone.OUT_OF_BOUNDS
            else -> lieToBasket?.let(::circleOf)
        }
        val stopped = if (thrown.inBasket) basketPosition else lie
        return ThrowFacts(
            number = index + 1,
            source = thrown,
            start = start,
            fromTee = startPlace == Start.Tee,
            end = when {
                thrown.inBasket -> basketPosition
                thrown.lie == Lie.Previous -> start
                else -> lie
            },
            distanceM = if (thrown.penalty != null || start == null || stopped == null) null else distanceM(start, stopped),
            lieToBasketM = lieToBasket,
            zone = calculatedZone ?: thrown.zone,
            zoneIsCalculated = calculatedZone != null,
            putt = when {
                startPlace == Start.Tee -> null
                thrown.putt != null -> Putt(thrown.putt, confirmed = true)
                else -> rangeFrom(thrown.puttFrom ?: start)?.let { Putt(it, confirmed = false) }
            },
        )
    }
}
