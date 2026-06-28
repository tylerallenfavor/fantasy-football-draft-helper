package com.fantasyhelper.league

import java.util.UUID

data class RecommendationResponse(
    val playerId: UUID,
    val sleeperPlayerId: String,
    val playerName: String,
    val position: String,
    val nflTeam: String?,
    val projectedPoints: Double,
    val score: Double,
    val vor: Double,
    val scarcityBonus: Double,
    val needBonus: Double,
    val reasoning: String,
)
