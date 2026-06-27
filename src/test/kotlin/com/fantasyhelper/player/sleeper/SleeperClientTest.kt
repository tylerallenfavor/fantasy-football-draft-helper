package com.fantasyhelper.player.sleeper

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock

class SleeperClientTest {

    private lateinit var sleeperClient: SleeperClient

    private val objectMapper = jacksonObjectMapper().apply {
        configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
    }

    @BeforeEach
    fun setup() {
        sleeperClient = SleeperClient(mock(), objectMapper)
    }

    @Test
    fun `parseAndFilter keeps only nfl skill-position players`() {
        val raw = mapOf(
            "1" to player("1", "Patrick Mahomes", "QB", "nfl"),
            "2" to player("2", "Travis Kelce",    "TE", "nfl"),
            "3" to player("3", "Some Lineman",     "OL", "nfl"),
            "4" to player("4", "MLB Player",       "SP", "mlb"),
        )

        val result = sleeperClient.parseAndFilter(raw)

        assertThat(result).hasSize(2)
        assertThat(result.map { it.playerId }).containsExactlyInAnyOrder("1", "2")
    }

    @Test
    fun `parseAndFilter accepts all skill positions`() {
        val raw = mapOf(
            "1" to player("1", "QB Guy",  "QB",  "nfl"),
            "2" to player("2", "RB Guy",  "RB",  "nfl"),
            "3" to player("3", "WR Guy",  "WR",  "nfl"),
            "4" to player("4", "TE Guy",  "TE",  "nfl"),
            "5" to player("5", "K Guy",   "K",   "nfl"),
        )

        val result = sleeperClient.parseAndFilter(raw)

        assertThat(result).hasSize(5)
    }

    @Test
    fun `parseAndFilter returns empty list when input is empty`() {
        val result = sleeperClient.parseAndFilter(emptyMap())
        assertThat(result).isEmpty()
    }

    @Test
    fun `parseAndFilter derives display name from first and last when full_name is absent`() {
        val raw = mapOf(
            "1" to mapOf(
                "player_id" to "1",
                "first_name" to "Davante",
                "last_name" to "Adams",
                "position" to "WR",
                "sport" to "nfl",
            )
        )

        val result = sleeperClient.parseAndFilter(raw)

        assertThat(result).hasSize(1)
        assertThat(result.first().displayName).isEqualTo("Davante Adams")
    }

    @Test
    fun `parseAndFilter silently skips malformed entries`() {
        val raw = mapOf(
            "good" to player("good", "Patrick Mahomes", "QB", "nfl"),
            "bad"  to "not a map at all",
        )

        val result = sleeperClient.parseAndFilter(raw)

        assertThat(result).hasSize(1)
    }

    private fun player(id: String, name: String, position: String, sport: String): Map<String, Any> =
        mapOf("player_id" to id, "full_name" to name, "position" to position, "sport" to sport)
}
