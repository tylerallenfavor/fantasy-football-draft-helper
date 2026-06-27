package com.fantasyhelper.player

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.data.domain.PageImpl
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@WebMvcTest(PlayerController::class)
class PlayerControllerTest {

    @Autowired private lateinit var mockMvc: MockMvc
    @Autowired private lateinit var objectMapper: ObjectMapper

    @MockBean private lateinit var playerService: PlayerService
    @MockBean private lateinit var playerSyncService: PlayerSyncService

    @Test
    fun `GET players returns paginated list`() {
        whenever(playerService.findAll(anyOrNull(), anyOrNull(), any())).thenReturn(PageImpl(listOf(player())))

        mockMvc.perform(get("/api/v1/players").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content[0].sleeperId").value("42"))
            .andExpect(jsonPath("$.content[0].name").value("Patrick Mahomes"))
            .andExpect(jsonPath("$.content[0].position").value("QB"))
    }

    @Test
    fun `GET players passes position and team query params to service`() {
        whenever(playerService.findAll(anyOrNull(), anyOrNull(), any())).thenReturn(PageImpl(emptyList()))

        mockMvc.perform(
            get("/api/v1/players")
                .param("position", "QB")
                .param("team", "KC")
        ).andExpect(status().isOk)

        verify(playerService).findAll(
            org.mockito.kotlin.eq("QB"),
            org.mockito.kotlin.eq("KC"),
            any(),
        )
    }

    @Test
    fun `GET players by id returns player`() {
        val response = playerResponse()
        whenever(playerService.findById(response.id)).thenReturn(player(response.id))

        mockMvc.perform(get("/api/v1/players/${response.id}").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(response.id.toString()))
            .andExpect(jsonPath("$.name").value("Patrick Mahomes"))
    }

    @Test
    fun `GET player by id returns 404 when not found`() {
        val id = UUID.randomUUID()
        whenever(playerService.findById(id)).thenThrow(NoSuchElementException("Player $id not found"))

        mockMvc.perform(get("/api/v1/players/$id").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.error").exists())
    }

    @Test
    fun `POST sync triggers sync service and returns ok`() {
        mockMvc.perform(post("/api/v1/players/sync"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("sync completed"))

        verify(playerSyncService).syncPlayers()
    }

    private fun player(id: UUID = UUID.randomUUID()) = Player(
        id = id,
        sleeperId = "42",
        name = "Patrick Mahomes",
        position = "QB",
        nflTeam = "KC",
        status = "Active",
        injuryStatus = null,
        age = 28,
        yearsExp = 6,
        adp = BigDecimal("1.0"),
    )

    private fun playerResponse(id: UUID = UUID.randomUUID()) = PlayerResponse(
        id = id,
        sleeperId = "42",
        name = "Patrick Mahomes",
        position = "QB",
        nflTeam = "KC",
        status = "Active",
        injuryStatus = null,
        age = 28,
        yearsExp = 6,
        adp = BigDecimal("1.0"),
        updatedAt = Instant.now(),
    )
}
