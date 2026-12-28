package com.andydyer.medisc.shared

// The words that the phone and the watch show for the same thing.

/** "the tee" or "the basket". If the hole has more than one, the name, for example "basket A". */
fun Hole.siteName(site: SiteKind, teeId: String, basketId: String): String = when (site) {
    SiteKind.TEE -> if (tees.size > 1) "tee ${tee(teeId).name}" else "the tee"
    SiteKind.BASKET -> if (baskets.size > 1) "basket ${basket(basketId).name}" else "the basket"
}

fun HoleFacts.siteName(site: SiteKind): String = hole.siteName(site, tee.id, basket.id)

/** The tee and the basket of the hole, only if there is a choice. For example "Basket A". */
val HoleFacts.choices: List<String>
    get() = listOfNotNull(
        "Tee ${tee.name}".takeIf { hole.tees.size > 1 },
        "Basket ${basket.name}".takeIf { hole.baskets.size > 1 },
    )

val SiteKind.label
    get() = when (this) {
        SiteKind.TEE -> "tee"
        SiteKind.BASKET -> "basket"
    }

val PuttChoice.label
    get() = when (this) {
        PuttChoice.FT_0_11 -> "0–11 ft"
        PuttChoice.FT_11_33 -> "11–33 ft"
        PuttChoice.FT_33_66 -> "33–66 ft"
        PuttChoice.NOT_A_PUTT -> "Not a putt"
    }

val PenaltyReason.label
    get() = when (this) {
        PenaltyReason.OB -> "OB"
        PenaltyReason.MANDATORY -> "Mandatory"
        PenaltyReason.LOST -> "Lost"
        PenaltyReason.RETHROW -> "Re-throw"
        PenaltyReason.OTHER -> "Other"
    }
