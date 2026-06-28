package com.fantasyhelper.league

import java.time.Instant
import java.util.UUID

data class DraftPickResponse(
    val id: UUID,
    val draftId: UUID,
    val playerId: UUID?,
    val sleeperPlayerId: String?,
    val playerName: String?,
    val position: String?,
    val pickNumber: Int,
    val round: Int,
    val rosterSlot: Int?,
    val pickedBy: String?,
    val isUserPick: Boolean,
    val pickedAt: Instant,
) {
    companion object {
        fun from(pick: DraftPick, sleeperUserId: String?) = DraftPickResponse(
            id = pick.id!!,
            draftId = pick.draft.id!!,
            playerId = pick.player?.id,
            sleeperPlayerId = pick.sleeperPlayerId,
            playerName = pick.player?.name,
            position = pick.player?.position,
            pickNumber = pick.pickNumber,
            round = pick.round,
            rosterSlot = pick.rosterSlot,
            pickedBy = pick.pickedBy,
            isUserPick = sleeperUserId != null && pick.pickedBy == sleeperUserId,
            pickedAt = pick.pickedAt,
        )
    }
}
