package com.fantasyhelper.league.sleeper

import org.slf4j.LoggerFactory
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class SleeperLeagueClient(private val sleeperRestClient: RestClient) {

    private val log = LoggerFactory.getLogger(javaClass)

    private val leagueListType = object : ParameterizedTypeReference<List<SleeperLeagueDto>>() {}

    fun fetchUser(username: String): SleeperUserDto {
        log.debug("Fetching Sleeper user: {}", username)
        return sleeperRestClient.get()
            .uri("/user/$username")
            .retrieve()
            .body(SleeperUserDto::class.java)
            ?: throw IllegalArgumentException("Sleeper user '$username' not found")
    }

    fun fetchLeaguesForUser(userId: String, season: Int): List<SleeperLeagueDto> {
        log.info("Fetching Sleeper leagues for user {} season {}", userId, season)
        return sleeperRestClient.get()
            .uri("/user/$userId/leagues/nfl/$season")
            .retrieve()
            .body(leagueListType)
            ?: emptyList()
    }

    fun fetchDraft(draftId: String): SleeperDraftDto {
        log.debug("Fetching Sleeper draft: {}", draftId)
        return sleeperRestClient.get()
            .uri("/draft/$draftId")
            .retrieve()
            .body(SleeperDraftDto::class.java)
            ?: throw IllegalArgumentException("Sleeper draft '$draftId' not found")
    }

    fun fetchDraftPicks(draftId: String): List<SleeperDraftPickDto> {
        log.debug("Fetching picks for Sleeper draft: {}", draftId)
        return sleeperRestClient.get()
            .uri("/draft/$draftId/picks")
            .retrieve()
            .body(object : ParameterizedTypeReference<List<SleeperDraftPickDto>>() {})
            ?: emptyList()
    }
}
