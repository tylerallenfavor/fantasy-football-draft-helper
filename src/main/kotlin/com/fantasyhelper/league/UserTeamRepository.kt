package com.fantasyhelper.league

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface UserTeamRepository : JpaRepository<UserTeam, UUID> {

    fun findByDraftId(draftId: UUID): List<UserTeam>

    fun existsByDraftIdAndPlayerId(draftId: UUID, playerId: UUID): Boolean
}
