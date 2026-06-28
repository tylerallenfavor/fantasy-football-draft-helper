package com.fantasyhelper.league.sleeper

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class SleeperDraftDto(
    @JsonProperty("draft_id")    val draftId: String,
    @JsonProperty("league_id")   val leagueId: String? = null,
    val type: String? = null,
    val status: String? = null,
    @JsonProperty("start_time")  val startTime: Long? = null,
    val settings: Map<String, Any> = emptyMap(),
    @JsonProperty("draft_order") val draftOrder: Map<String, Int>? = null,
)
