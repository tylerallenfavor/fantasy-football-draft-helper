package com.fantasyhelper.player

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PlayerProjectionRepository : JpaRepository<PlayerProjection, UUID> {

    fun findByPlayerIdAndSeasonAndWeekIsNullAndSource(
        playerId: UUID,
        season: Int,
        source: String,
    ): PlayerProjection?
}
