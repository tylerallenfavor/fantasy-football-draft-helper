package com.fantasyhelper.league

import java.time.Instant
import java.util.UUID

data class DraftResponse(
    val id: UUID,
    val leagueId: UUID,
    val externalDraftId: String,
    val status: String,
    val startedAt: Instant?,
) {
    companion object {
        fun from(draft: Draft) = DraftResponse(
            id = draft.id!!,
            leagueId = draft.league.id!!,
            externalDraftId = draft.externalDraftId,
            status = draft.status,
            startedAt = draft.startedAt,
        )
    }
}
