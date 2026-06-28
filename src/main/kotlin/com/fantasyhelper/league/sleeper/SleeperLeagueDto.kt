package com.fantasyhelper.league.sleeper

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class SleeperLeagueDto(
    @JsonProperty("league_id")         val leagueId: String,
    val name: String = "",
    val status: String? = null,
    val season: String? = null,
    @JsonProperty("total_rosters")     val totalRosters: Int = 0,
    @JsonProperty("roster_positions")  val rosterPositions: List<String> = emptyList(),
    @JsonProperty("scoring_settings")  val scoringSettings: Map<String, Double> = emptyMap(),
    @JsonProperty("draft_id")          val draftId: String? = null,
)
