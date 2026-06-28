package com.fantasyhelper.league.sleeper

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class SleeperUserDto(
    @JsonProperty("user_id")    val userId: String,
    val username: String? = null,
    @JsonProperty("display_name") val displayName: String? = null,
)
