package com.fantasyhelper.league

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface LeagueRepository : JpaRepository<League, UUID> {

    fun findByPlatformAndExternalIdIn(
        platform: String,
        externalIds: Collection<String>,
    ): List<League>

    fun findBySeason(season: Int, pageable: Pageable): Page<League>
}
