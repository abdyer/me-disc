package com.andydyer.medisc.shared

import kotlin.math.roundToInt

data class Share(val count: Int, val of: Int) {
    val percent: Int? get() = if (of == 0) null else (100.0 * count / of).roundToInt()
}

data class ThrowStats(
    val fairwayHits: Share,
    val putts: Map<PuttChoice, Share>,
    val averageTeeThrowM: Double?,
    val longestTeeThrowM: Double?,
)

data class HoleStats(val average: Double, val best: Int, val rounds: Int)

val PUTT_RANGES = listOf(PuttChoice.FT_0_11, PuttChoice.FT_11_33, PuttChoice.FT_33_66)

fun throwStats(holes: List<HoleFacts>): ThrowStats {
    val teeThrows = holes.mapNotNull { it.throws.firstOrNull() }
    val fairway = teeThrows.mapNotNull { it.fairwayHit }
    val putts = holes.flatMap { it.throws }.filter { it.putt != null }.groupBy { it.putt!!.choice }
    val distances = teeThrows.mapNotNull { it.distanceM }
    return ThrowStats(
        fairwayHits = Share(fairway.count { it }, fairway.size),
        putts = PUTT_RANGES.associateWith { range ->
            putts[range].orEmpty().let { list -> Share(list.count { it.inBasket }, list.size) }
        },
        averageTeeThrowM = distances.takeIf { it.isNotEmpty() }?.average(),
        longestTeeThrowM = distances.maxOrNull(),
    )
}

/** The holes of a round for the statistics. */
fun RoundState.allFacts(): List<HoleFacts> = round.holes.map { facts(it.holeId) }

/** The average and best score from one tee to one basket. Only ended holes of finished rounds count. */
fun holeStats(rounds: List<Round>, holeId: String, teeId: String, basketId: String): HoleStats? {
    val scores = rounds.filter { it.finished }
        .mapNotNull { round -> round.holes.firstOrNull { it.holeId == holeId }?.play }
        .filter { it.ended && it.setup.teeId == teeId && it.setup.basketId == basketId }
        .map { it.score }
    return if (scores.isEmpty()) null else HoleStats(scores.average(), scores.min(), scores.size)
}
