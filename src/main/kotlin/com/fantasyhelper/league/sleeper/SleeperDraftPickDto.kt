package com.fantasyhelper.league.sleeper

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class SleeperDraftPickDto(
    @JsonProperty("pick_no")    val pickNo: Int,
    @JsonProperty("round")      val round: Int,
    @JsonProperty("draft_slot") val draftSlot: Int?,
    @JsonProperty("player_id")  val playerId: String?,
    @JsonProperty("picked_by")  val pickedBy: String?,
    @JsonProperty("draft_id")   val draftId: String,
)
