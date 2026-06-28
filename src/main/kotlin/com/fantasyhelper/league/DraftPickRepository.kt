package com.fantasyhelper.league

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DraftPickRepository : JpaRepository<DraftPick, UUID> {

    fun findByDraftId(draftId: UUID): List<DraftPick>

    fun findByDraftIdOrderByPickNumberAsc(draftId: UUID): List<DraftPick>

    fun existsByDraftIdAndPickNumber(draftId: UUID, pickNumber: Int): Boolean
}
