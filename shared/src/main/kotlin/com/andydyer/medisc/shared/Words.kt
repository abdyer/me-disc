package com.andydyer.medisc.shared

// The words that the phone and the watch show for the same thing.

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
