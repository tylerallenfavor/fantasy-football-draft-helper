package com.fantasyhelper.player

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface PlayerRepository : JpaRepository<Player, UUID> {

    fun findBySleeperIdIn(sleeperIds: Collection<String>): List<Player>

    fun findByPositionIn(positions: Collection<String>): List<Player>

    @Query("""
        SELECT p FROM Player p
        WHERE (:position IS NULL OR p.position = :position)
          AND (:team     IS NULL OR p.nflTeam  = :team)
        ORDER BY p.adp ASC NULLS LAST, p.name ASC
    """)
    fun findFiltered(
        @Param("position") position: String?,
        @Param("team") team: String?,
        pageable: Pageable,
    ): Page<Player>
}
