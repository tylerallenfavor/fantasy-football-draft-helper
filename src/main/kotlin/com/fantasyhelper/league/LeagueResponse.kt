package com.fantasyhelper.league

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import java.util.UUID

data class LeagueResponse(
    val id: UUID,
    val platform: String,
    val externalId: String,
    val name: String,
    val scoringFormat: String,
    val rosterPositions: List<String>,
    val teamCount: Int,
    val season: Int,
) {
    companion object {
        private val listType = object : TypeReference<List<String>>() {}

        fun from(league: League, objectMapper: ObjectMapper) = LeagueResponse(
            id = league.id!!,
            platform = league.platform,
            externalId = league.externalId,
            name = league.name,
            scoringFormat = league.scoringFormat,
            rosterPositions = objectMapper.readValue(league.rosterPositions, listType),
            teamCount = league.teamCount,
            season = league.season,
        )
    }
}
