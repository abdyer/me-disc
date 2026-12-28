package com.andydyer.medisc.shared

import kotlinx.serialization.Serializable

/** One round. Its holes are in the order of play, thus the first hole of the round is first. */
@Serializable
data class Round(
    val id: String,
    val courseId: String,
    val startedAtMs: Long,
    val finishedAtMs: Long? = null,
    val holes: List<HoleRecord>,
) {
    val finished get() = finishedAtMs != null

    fun hole(holeId: String): HoleRecord = holes.first { it.holeId == holeId }

    fun withHole(holeId: String, change: (HoleRecord) -> HoleRecord) =
        copy(holes = holes.map { if (it.holeId == holeId) change(it) else it })
}

/** The data of a conflict: the two versions of a hole that each device changed before it received the other change. */
@Serializable
data class Fork(
    val id: String,
    val phoneActions: List<Action>,
    /** The number of the newest change on the phone at the time of the conflict. */
    val phoneChange: Int,
)

/** The watch version that the player rejected. Late actions of the watch continue from it. */
@Serializable
data class Rejected(val watchActions: List<Action>, val phoneChange: Int)

/** All actions on one hole of a round. The official version is in [actions]. */
@Serializable
data class HoleRecord(
    val holeId: String,
    val setup: HoleSetup,
    val actions: List<Action> = emptyList(),
    /** The number of the newest change on the phone. It never decreases. */
    val phoneChanges: Int = 0,
    val fork: Fork? = null,
    val rejected: Rejected? = null,
    /** The IDs of all watch actions that the phone saved. The phone never applies an ID again. */
    val watchActionIds: Set<String> = emptySet(),
) {
    val play: HolePlay get() = actions.play(setup)
    val phonePlay: HolePlay? get() = fork?.phoneActions?.play(setup)

    /** The player must select a version only if the two scores are different. */
    val hasConflict: Boolean get() = phonePlay?.let { it.score != play.score } ?: false
}

/** A course and one of its rounds. The phone and the watch use the same rules to change them. */
@Serializable
data class RoundState(val course: Course, val round: Round) {
    fun facts(holeId: String) = HoleFacts(course.hole(holeId), round.hole(holeId).play)

    fun factsOfPhone(holeId: String) =
        round.hole(holeId).phonePlay?.let { HoleFacts(course.hole(holeId), it) }

    private fun with(record: HoleRecord) = copy(round = round.withHole(record.holeId) { record })

    /** Applies a tap on the phone. The phone always sees the official version. */
    fun applyOnPhone(holeId: String, action: Action): RoundState {
        val record = round.hole(holeId)
        if (!action.change) return withoutChange(record, action)
        val number = record.phoneChanges + 1
        // The phone shows the watch version. A new change on it accepts a version with the same score.
        val fork = record.fork.takeIf { record.hasConflict }
        return with(
            record.copy(
                actions = record.actions + action.copy(phoneChange = number),
                phoneChanges = number,
                fork = fork,
            ),
        )
    }

    /** Applies an action of the watch that knew the changes of the phone up to [seenPhoneChange]. */
    fun applyFromWatch(holeId: String, action: Action, seenPhoneChange: Int): RoundState {
        val old = round.hole(holeId)
        if (action.id in old.watchActionIds) return this
        val record = old.copy(watchActionIds = old.watchActionIds + action.id)
        // If the site already has a first mark, the phone keeps its own position.
        if (isSecondFirstMark(holeId, action.act)) return with(record)
        if (!action.change) return withoutChange(record, action)

        val unseen = record.actions.filter { it.isUnseen(seenPhoneChange) }
        val rejected = record.rejected?.takeIf { it.phoneChange > seenPhoneChange }
        if (unseen.isEmpty() && rejected == null) {
            // If the watch saw the fork, an equal score needs no question.
            val settled = record.fork != null && record.fork.phoneChange <= seenPhoneChange && !record.hasConflict
            return with(
                record.copy(actions = record.actions + action, fork = record.fork.takeUnless { settled }),
            )
        }
        val watchVersion = if (rejected == null) {
            record.actions.filterNot { it.isUnseen(seenPhoneChange) }
        } else {
            rejected.watchActions
        } + action
        return with(record.forked(action.id, watchVersion))
    }

    /** The watch sends its full version of a hole, because an import removed some of its actions. */
    fun applyFullWatchVersion(holeId: String, id: String, allActions: List<Action>, phoneChanges: Int): RoundState {
        val record = round.hole(holeId)
        val known = record.actions.mapTo(HashSet()) { it.id }
        val watchVersion = allActions.filter { it.id in known || !isSecondFirstMark(holeId, it.act) }
        val missing = watchVersion.filter { it.id !in known && it.id !in record.watchActionIds }
        if (missing.isEmpty()) return this
        val inWatch = watchVersion.mapTo(HashSet()) { it.id }
        val extra = record.actions.filter { it.id !in inWatch }
        val merged = record.copy(
            phoneChanges = maxOf(record.phoneChanges, phoneChanges),
            watchActionIds = record.watchActionIds + missing.filter { it.device == Device.WATCH }.map { it.id },
        )
        val state = missing.fold(this) { state, action -> state.withCourseEffect(holeId, action) }
        return state.with(
            if (extra.any { it.change }) {
                merged.forked(id, watchVersion)
            } else {
                merged.copy(actions = watchVersion + extra, fork = null, rejected = null)
            },
        )
    }

    /** The first answer that the phone saves counts. A late answer changes nothing. */
    fun chooseVersion(holeId: String, forkId: String, version: Device, chosenOn: Device): RoundState {
        val record = round.hole(holeId)
        val fork = record.fork?.takeIf { it.id == forkId } ?: return this
        if (version == Device.WATCH) return with(record.copy(fork = null))
        if (chosenOn == Device.WATCH) return with(record.copy(actions = fork.phoneActions, fork = null))
        val number = record.phoneChanges + 1
        return with(
            record.copy(
                actions = fork.phoneActions,
                fork = null,
                phoneChanges = number,
                rejected = Rejected(record.actions, number),
            ),
        )
    }

    /** True if a device sends the first mark of a tee or a basket that already has a position. */
    fun isSecondFirstMark(holeId: String, act: Act): Boolean =
        act is Act.MarkSite && act.how == MarkedAgain.FIRST_MARK &&
            course.hole(holeId).site(act.site, act.teeId).positions.isNotEmpty()

    private fun Action.isUnseen(seenPhoneChange: Int) =
        device == Device.PHONE && change && phoneChange > seenPhoneChange

    private fun HoleRecord.forked(id: String, watchVersion: List<Action>): HoleRecord {
        val ids = watchVersion.mapTo(HashSet()) { it.id }
        val shared = actions.filter { !it.change && it.id !in ids }
        val phoneVersion = actions
        val next = copy(actions = watchVersion + shared, rejected = null)
        // With an earlier conflict and an equal score, the earlier phone version stays.
        val sameScore = next.play.score == phoneVersion.play(setup).score
        return if (sameScore && fork != null) next else next.copy(fork = Fork(id, phoneVersion, phoneChanges))
    }

    /** These actions go into each version, because the player selects only between the throws. */
    private fun withoutChange(record: HoleRecord, action: Action): RoundState {
        val state = with(
            record.copy(
                actions = record.actions + action,
                fork = record.fork?.let { it.copy(phoneActions = it.phoneActions + action) },
                rejected = record.rejected?.let { it.copy(watchActions = it.watchActions + action) },
            ),
        )
        return state.withCourseEffect(record.holeId, action, record.actions)
    }

    private fun withCourseEffect(
        holeId: String,
        action: Action,
        before: List<Action> = round.hole(holeId).actions,
    ): RoundState {
        val act = action.act
        val hole = course.hole(holeId)
        val changed = when (act) {
            is Act.MarkSite -> hole.withSite(act) { site ->
                when {
                    act.how == MarkedAgain.CORRECT_THE_POSITION -> site.replace(act.position)
                    site.positions.any { it.id == act.position.id } -> site
                    else -> site.add(act.position)
                }
            }
            is Act.SetPar -> hole.withTee(act.teeId) { it.copy(par = act.par) }
            is Act.Undo -> {
                val target = before.firstOrNull { it.id == act.actionId }?.act
                val again = before.any { (it.act as? Act.Undo)?.actionId == act.actionId }
                if (again) hole else hole.withReversed(target)
            }
            else -> hole
        }
        return if (changed === hole) this else copy(course = course.withHole(holeId) { changed })
    }
}

private fun Hole.withSite(act: Act.MarkSite, change: (Site) -> Site): Hole = when (act.site) {
    SiteKind.BASKET -> copy(basket = change(basket))
    SiteKind.TEE -> withTee(act.teeId) { it.copy(site = change(it.site)) }
}

private fun Hole.withReversed(act: Act?): Hole = when (act) {
    is Act.MarkSite -> withSite(act) { site ->
        when {
            act.how != MarkedAgain.CORRECT_THE_POSITION -> site.remove(act.position.id)
            // A later correction of the same position stays.
            act.replaced != null && act.position in site.positions -> site.replace(act.replaced)
            else -> site
        }
    }
    is Act.SetPar -> withTee(act.teeId) { if (it.par == act.par) it.copy(par = act.before) else it }
    else -> this
}

fun Hole.site(kind: SiteKind, teeId: String): Site = if (kind == SiteKind.BASKET) basket else tee(teeId).site
