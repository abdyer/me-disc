package com.andydyer.medisc.shared

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class Device {
    @SerialName("phone") PHONE,
    @SerialName("watch") WATCH,
}

@Serializable
enum class Source {
    @SerialName("marked") MARKED,

    /** Only for a lie. */
    @SerialName("moved") MOVED_BY_HAND,

    /** From a course file. Only for a tee or a basket. */
    @SerialName("imported") IMPORTED,
}

@Serializable
data class Position(
    val id: String,
    val lat: Double,
    val lng: Double,
    val source: Source,
    val device: Device,
    val accuracyM: Double? = null,
    val timeMs: Long,
)

@Serializable
data class Course(val id: String, val name: String, val holes: List<Hole>) {
    val visibleHoles get() = holes.filter { !it.hidden }

    fun hole(id: String): Hole = holes.first { it.id == id }

    fun withHole(holeId: String, change: (Hole) -> Hole) =
        copy(holes = holes.map { if (it.id == holeId) change(it) else it })
}

@Serializable
data class Hole(
    val id: String,
    val name: String,
    val tees: List<Tee>,
    val baskets: List<Basket>,
    val hidden: Boolean = false,
) {
    /** The tee of the round. If this hole has no tee with that name, the first tee. */
    fun teeNamed(name: String): Tee = tees.firstOrNull { it.name == name } ?: tees.first()

    fun tee(id: String): Tee = tees.first { it.id == id }

    /** The basket of the round. If this hole has no basket with that name, the first basket. */
    fun basketNamed(name: String): Basket = baskets.firstOrNull { it.name == name } ?: baskets.first()

    fun basket(id: String): Basket = baskets.first { it.id == id }

    fun par(teeId: String, basketId: String): Int = tee(teeId).par(basketId)

    fun site(kind: SiteKind, teeId: String, basketId: String): Site =
        if (kind == SiteKind.BASKET) basket(basketId).site else tee(teeId).site

    fun withBasket(basketId: String, change: (Basket) -> Basket) =
        copy(baskets = baskets.map { if (it.id == basketId) change(it) else it })

    fun withTee(teeId: String, change: (Tee) -> Tee) =
        copy(tees = tees.map { if (it.id == teeId) change(it) else it })
}

/** Each combination of a tee and a basket has its own par. The keys of [pars] are the IDs of the baskets. */
@Serializable
data class Tee(val id: String, val name: String, val pars: Map<String, Int>, val site: Site = Site()) {
    fun par(basketId: String): Int = pars[basketId] ?: NEW_PAR

    fun withPar(basketId: String, par: Int) = copy(pars = pars + (basketId to par))
}

@Serializable
data class Basket(val id: String, val name: String, val site: Site = Site())

const val NEW_PAR = 3

@Serializable
enum class SiteKind {
    @SerialName("tee") TEE,
    @SerialName("basket") BASKET,
}

/**
 * All positions of one tee or one basket.
 *
 * A round saves the ID of the position that it used. Thus "Correct the position" changes all
 * rounds that used the position, and "It moved" changes no old round. A round with no ID used the
 * site before the first mark. It then uses the first position.
 */
@Serializable
data class Site(
    val positions: List<Position> = emptyList(),
    val currentId: String? = null,
    /** The positions that Undo removed, and the position that each round must use instead. */
    val removed: Map<String, String?> = emptyMap(),
) {
    val current: Position? get() = currentId?.let(::find)

    fun usedBy(id: String?): Position? = if (id == null) positions.firstOrNull() else find(id)

    private fun find(id: String): Position? =
        positions.firstOrNull { it.id == id } ?: if (id in removed) usedBy(removed[id]) else null

    fun add(position: Position) = copy(positions = positions + position, currentId = position.id)

    fun replace(position: Position) =
        copy(positions = positions.map { if (it.id == position.id) position else it })

    fun remove(id: String): Site {
        val index = positions.indexOfFirst { it.id == id }
        if (index < 0) return this
        val before = positions.getOrNull(index - 1)?.id
        return copy(
            positions = positions.filter { it.id != id },
            currentId = if (currentId == id) before ?: positions.getOrNull(1)?.id else currentId,
            removed = removed + (id to before),
        )
    }
}
