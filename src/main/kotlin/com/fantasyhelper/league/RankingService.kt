package com.fantasyhelper.league

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import com.fantasyhelper.player.Player
import com.fantasyhelper.player.PlayerProjectionRepository
import com.fantasyhelper.player.PlayerRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class RankingService(
    private val playerRepository: PlayerRepository,
    private val projectionRepository: PlayerProjectionRepository,
    private val objectMapper: ObjectMapper,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private const val VOR_WEIGHT = 0.50
        private const val SCARCITY_WEIGHT = 0.25
        private const val NEED_WEIGHT = 0.25
        private const val MAX_RECOMMENDATIONS = 50
        private val BENCH_SLOTS = setOf("BN", "BE", "IR")
        private val FLEX_SLOT_NAMES = setOf("FLEX", "WRRB", "WRTE", "WRRBTE", "REC_FLEX", "SUPER_FLEX")
        private val FLEX_ELIGIBLE = setOf("RB", "WR", "TE")
        private val SCORABLE_POSITIONS = listOf("QB", "RB", "WR", "TE", "K", "DEF")
    }

    fun recommend(
        draft: Draft,
        picks: List<DraftPick>,
        userTeam: List<UserTeam>,
    ): List<RecommendationResponse> {
        val season = draft.league.season
        val teamCount = draft.league.teamCount
        val rosterSlots: List<String> = objectMapper.readValue(draft.league.rosterPositions)

        val starterSlots = rosterSlots.filter { it !in BENCH_SLOTS }
        val rawCounts = starterSlots.groupingBy { it }.eachCount().toMutableMap()
        val flexCount = FLEX_SLOT_NAMES.sumOf { rawCounts.remove(it) ?: 0 }
        // rawCounts is now only primary position slots, e.g. {QB:1, RB:2, WR:2, TE:1}
        val primarySlots: Map<String, Int> = rawCounts

        val totalRounds = rosterSlots.size
        val draftedSleeperIds = picks.mapNotNull { it.sleeperPlayerId }.toSet()

        val allPlayers = playerRepository.findByPositionIn(SCORABLE_POSITIONS)
        val available = allPlayers.filter { it.sleeperId !in draftedSleeperIds }

        if (available.isEmpty()) return emptyList()

        val projections = projectionRepository
            .findByPlayerIdInAndSeasonAndWeekIsNull(allPlayers.mapNotNull { it.id }, season)
            .associateBy { it.player.id }

        fun pts(p: Player) = projections[p.id]?.projectedPoints?.toDouble() ?: adpEstimate(p)

        val byPosition: Map<String, List<Player>> = allPlayers
            .groupBy { it.position }
            .mapValues { (_, ps) -> ps.sortedByDescending { pts(it) } }

        fun replacementLevel(position: String): Double {
            val primary = primarySlots[position] ?: 0
            val flex = if (position in FLEX_ELIGIBLE) flexCount else 0
            val n = teamCount * (primary + flex)
            return byPosition[position]?.getOrNull(n)?.let { pts(it) } ?: 0.0
        }

        val positions = available.map { it.position }.toSet()
        val replacements = positions.associateWith { replacementLevel(it) }

        val availableWithPts = available.map { it to pts(it) }
        val rawVors = availableWithPts.map { (p, playerPts) ->
            playerPts - (replacements[p.position] ?: 0.0)
        }
        val vorMax = rawVors.maxOrNull() ?: 1.0
        val vorMin = rawVors.minOrNull() ?: 0.0
        val vorRange = if (vorMax > vorMin) vorMax - vorMin else 1.0

        val picksMade = picks.size
        val picksRemaining = (totalRounds * teamCount - picksMade).coerceAtLeast(1)
        val availableCountByPos = available.groupBy { it.position }.mapValues { it.value.size }
        val pickedCountByPos = picks.groupBy { it.player?.position }.mapValues { it.value.size }

        fun scarcityBonus(position: String): Double {
            val primary = primarySlots[position] ?: 0
            val flex = if (position in FLEX_ELIGIBLE) flexCount else 0
            val totalSlots = teamCount * (primary + flex)
            val filled = pickedCountByPos[position] ?: 0
            val slotsLeft = (totalSlots - filled).coerceAtLeast(0)
            val avail = (availableCountByPos[position] ?: 1).coerceAtLeast(1)
            return (slotsLeft.toDouble() / avail * 20.0).coerceIn(0.0, 20.0)
        }

        val userByPos = userTeam.groupBy { it.player.position }.mapValues { it.value.size }

        fun needBonus(position: String): Double {
            val primary = primarySlots[position] ?: 0
            val flex = if (position in FLEX_ELIGIBLE) flexCount else 0
            val needed = primary + flex
            val have = userByPos[position] ?: 0
            val stillNeed = (needed - have).coerceAtLeast(0)
            return (stillNeed * 5.0).coerceAtMost(20.0)
        }

        log.debug(
            "Ranking {} available players for draft {} (season {}, {} picks made)",
            available.size, draft.id, season, picksMade,
        )

        return availableWithPts.map { (player, playerPts) ->
            val rawVor = playerPts - (replacements[player.position] ?: 0.0)
            val normedVor = ((rawVor - vorMin) / vorRange * 100.0).coerceIn(0.0, 100.0)
            val scarcity = scarcityBonus(player.position)
            val need = needBonus(player.position)
            val score = normedVor * VOR_WEIGHT + scarcity * SCARCITY_WEIGHT + need * NEED_WEIGHT

            RecommendationResponse(
                playerId = player.id!!,
                sleeperPlayerId = player.sleeperId,
                playerName = player.name,
                position = player.position,
                nflTeam = player.nflTeam,
                projectedPoints = playerPts.round(1),
                score = score.round(1),
                vor = rawVor.round(1),
                scarcityBonus = scarcity.round(1),
                needBonus = need.round(1),
                reasoning = buildReasoning(player, rawVor, scarcity, need, availableCountByPos),
            )
        }
            .sortedByDescending { it.score }
            .take(MAX_RECOMMENDATIONS)
    }

    private fun adpEstimate(player: Player): Double =
        player.adp?.toDouble()?.let { (200.0 - it * 1.5).coerceIn(0.0, 400.0) } ?: 0.0

    private fun buildReasoning(
        player: Player,
        vor: Double,
        scarcity: Double,
        need: Double,
        availableCountByPos: Map<String, Int>,
    ): String {
        val parts = mutableListOf<String>()
        if (vor > 10) parts.add("high VOR over replacement")
        if (scarcity > 12) {
            val left = availableCountByPos[player.position] ?: 0
            parts.add("${player.position} thinning fast ($left left)")
        }
        if (need > 8) parts.add("fills a roster need")
        return parts.joinToString("; ").ifEmpty { "Best available ${player.position}" }
    }

    private fun Double.round(places: Int): Double {
        val factor = Math.pow(10.0, places.toDouble())
        return Math.round(this * factor) / factor
    }
}
