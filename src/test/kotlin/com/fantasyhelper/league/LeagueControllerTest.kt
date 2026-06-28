package com.fantasyhelper.league

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.data.domain.PageImpl
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import java.time.Instant
import java.util.UUID

@WebMvcTest(LeagueController::class)
class LeagueControllerTest {

    @Autowired private lateinit var mockMvc: MockMvc
    @Autowired private lateinit var objectMapper: ObjectMapper

    @MockBean private lateinit var leagueService: LeagueService

    @Test
    fun `POST sync returns list of synced leagues`() {
        val league = league()
        whenever(leagueService.syncLeagues(eq("tylerallen"), any())).thenReturn(listOf(league))

        mockMvc.perform(
            post("/api/v1/leagues/sync")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"username":"tylerallen","season":2025}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].externalId").value("league_001"))
            .andExpect(jsonPath("$[0].scoringFormat").value("PPR"))
            .andExpect(jsonPath("$[0].teamCount").value(12))
    }

    @Test
    fun `GET leagues returns paginated list`() {
        whenever(leagueService.findAll(anyOrNull(), any())).thenReturn(PageImpl(listOf(league())))

        mockMvc.perform(get("/api/v1/leagues").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content[0].name").value("Test League"))
    }

    @Test
    fun `GET leagues filters by season when provided`() {
        whenever(leagueService.findAll(eq(2025), any())).thenReturn(PageImpl(emptyList()))

        mockMvc.perform(
            get("/api/v1/leagues")
                .param("season", "2025")
        ).andExpect(status().isOk)
    }

    @Test
    fun `GET league by id returns league`() {
        val league = league()
        whenever(leagueService.findById(league.id!!)).thenReturn(league)

        mockMvc.perform(get("/api/v1/leagues/${league.id}").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(league.id.toString()))
            .andExpect(jsonPath("$.name").value("Test League"))
    }

    @Test
    fun `GET league by id returns 404 when not found`() {
        val id = UUID.randomUUID()
        whenever(leagueService.findById(id)).thenThrow(NoSuchElementException("League $id not found"))

        mockMvc.perform(get("/api/v1/leagues/$id"))
            .andExpect(status().isNotFound)
    }

    @Test
    fun `GET draft for league returns draft`() {
        val league = league()
        val draft = draft(league)
        whenever(leagueService.findDraftByLeague(league.id!!)).thenReturn(draft)

        mockMvc.perform(get("/api/v1/leagues/${league.id}/draft").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.externalDraftId").value("draft_001"))
            .andExpect(jsonPath("$.status").value("complete"))
    }

    @Test
    fun `GET draft returns 404 when no draft for league`() {
        val id = UUID.randomUUID()
        whenever(leagueService.findDraftByLeague(id))
            .thenThrow(NoSuchElementException("No draft found for league $id"))

        mockMvc.perform(get("/api/v1/leagues/$id/draft"))
            .andExpect(status().isNotFound)
    }

    private fun league(id: UUID = UUID.randomUUID()) = League(
        id = id,
        platform = "sleeper",
        externalId = "league_001",
        name = "Test League",
        scoringFormat = "PPR",
        rosterPositions = """["QB","RB","WR","TE"]""",
        teamCount = 12,
        season = 2025,
    )

    private fun draft(league: League) = Draft(
        id = UUID.randomUUID(),
        league = league,
        externalDraftId = "draft_001",
        status = "complete",
        startedAt = Instant.now(),
    )
}
