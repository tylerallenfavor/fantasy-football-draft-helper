package com.fantasyhelper.player.sleeper

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class SleeperPlayerDto(
    @JsonProperty("player_id")        val playerId: String = "",
    @JsonProperty("full_name")        val fullName: String? = null,
    @JsonProperty("first_name")       val firstName: String? = null,
    @JsonProperty("last_name")        val lastName: String? = null,
    val position: String? = null,
    val team: String? = null,
    val status: String? = null,
    @JsonProperty("injury_status")    val injuryStatus: String? = null,
    val age: Int? = null,
    @JsonProperty("years_exp")        val yearsExp: Int? = null,
    val sport: String? = null,
    @JsonProperty("fantasy_positions") val fantasyPositions: List<String>? = null,
    @JsonProperty("search_rank")      val searchRank: Int? = null,
) {
    val displayName: String
        get() = fullName
            ?: listOfNotNull(firstName, lastName).joinToString(" ").ifBlank { playerId }
}
