package com.fantasyhelper.player.sleeper

import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class SleeperClient(
    private val sleeperRestClient: RestClient,
    private val objectMapper: ObjectMapper,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    private val skillPositions = setOf("QB", "RB", "WR", "TE", "K")

    private val playerMapType = object : ParameterizedTypeReference<Map<String, Any>>() {}

    fun fetchAllPlayers(): List<SleeperPlayerDto> {
        log.info("Fetching NFL players from Sleeper API")

        val raw = sleeperRestClient.get()
            .uri("/players/nfl")
            .retrieve()
            .body(playerMapType)
            ?: return emptyList()

        return parseAndFilter(raw)
            .also { log.info("Fetched ${it.size} skill-position players from Sleeper") }
    }

    internal fun parseAndFilter(raw: Map<String, Any>): List<SleeperPlayerDto> =
        raw.values
            .mapNotNull { value ->
                runCatching { objectMapper.convertValue(value, SleeperPlayerDto::class.java) }
                    .getOrNull()
            }
            .filter { it.sport == "nfl" && it.position in skillPositions }
}
