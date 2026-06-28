package com.fantasyhelper.league

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DraftRepository : JpaRepository<Draft, UUID> {

    fun findByExternalDraftId(externalDraftId: String): Draft?

    fun findByLeagueId(leagueId: UUID): Draft?

    fun findAllByStatus(status: String): List<Draft>
}
