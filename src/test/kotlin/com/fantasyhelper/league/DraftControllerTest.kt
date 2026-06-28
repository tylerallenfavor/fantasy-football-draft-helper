package com.fantasyhelper.league

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.Instant
import java.util.Optional
import java.util.UUID

@WebMvcTest(DraftController::class)
class DraftControllerTest {

    @Autowired private lateinit var mvc: MockMvc
    @MockBean private lateinit var draftMonitorService: DraftMonitorService
    @MockBean private lateinit var rankingService: RankingService
    @MockBean private lateinit var draftPickRepository: DraftPickRepository
    @MockBean private lateinit var userTeamRepository: UserTeamRepository
    @MockBean private lateinit var draftRepository: DraftRepository

    private val mapper = jacksonObjectMapper()

    @Test
    fun `POST start-monitor returns 200 and monitoring status`() {
        val draftId = UUID.randomUUID()

        mvc.post("/api/v1/drafts/$draftId/start-monitor") {
            contentType = MediaType.APPLICATION_JSON
            content = mapper.writeValueAsString(StartMonitorRequest("user_abc"))
        }.andExpect {
            status { isOk() }
            jsonPath("$.draftId") { value(draftId.toString()) }
            jsonPath("$.monitoring") { value(true) }
            jsonPath("$.sleeperUserId") { value("user_abc") }
        }
    }

    @Test
    fun `POST start-monitor returns 404 when draft not found`() {
        val draftId = UUID.randomUUID()
        whenever(draftMonitorService.startMonitor(eq(draftId), any()))
            .thenThrow(NoSuchElementException("Draft not found"))

        mvc.post("/api/v1/drafts/$draftId/start-monitor") {
            contentType = MediaType.APPLICATION_JSON
            content = mapper.writeValueAsString(StartMonitorRequest("user_abc"))
        }.andExpect {
            status { isNotFound() }
        }
    }

    @Test
    fun `POST stop-monitor returns 200`() {
        val draftId = UUID.randomUUID()

        mvc.post("/api/v1/drafts/$draftId/stop-monitor") {
            contentType = MediaType.APPLICATION_JSON
        }.andExpect {
            status { isOk() }
            jsonPath("$.monitoring") { value(false) }
        }
    }

    @Test
    fun `GET draft by id returns draft`() {
        val draftId = UUID.randomUUID()
        val leagueId = UUID.randomUUID()
        val league = League(
            id = leagueId, platform = "sleeper", externalId = "L1",
            name = "Test", scoringFormat = "PPR", rosterPositions = "[]", teamCount = 12, season = 2025,
        )
        val draft = Draft(id = draftId, league = league, externalDraftId = "ext_1", status = "drafting")
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))

        mvc.get("/api/v1/drafts/$draftId").andExpect {
            status { isOk() }
            jsonPath("$.id") { value(draftId.toString()) }
            jsonPath("$.status") { value("drafting") }
        }
    }

    @Test
    fun `GET draft by id returns 404 when not found`() {
        val draftId = UUID.randomUUID()
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.empty())

        mvc.get("/api/v1/drafts/$draftId").andExpect {
            status { isNotFound() }
        }
    }

    @Test
    fun `GET picks returns ordered picks with isUserPick flag`() {
        val draftId = UUID.randomUUID()
        val leagueId = UUID.randomUUID()
        val league = League(
            id = leagueId, platform = "sleeper", externalId = "L1",
            name = "Test", scoringFormat = "PPR", rosterPositions = "[]", teamCount = 12, season = 2025,
        )
        val draft = Draft(id = draftId, league = league, externalDraftId = "ext_1", status = "drafting")
        val pick = DraftPick(
            id = UUID.randomUUID(),
            draft = draft,
            player = null,
            sleeperPlayerId = "P1",
            pickNumber = 1,
            round = 1,
            rosterSlot = 1,
            pickedBy = "user_abc",
            pickedAt = Instant.now(),
        )
        whenever(draftPickRepository.findByDraftIdOrderByPickNumberAsc(draftId))
            .thenReturn(listOf(pick))

        mvc.get("/api/v1/drafts/$draftId/picks?sleeperUserId=user_abc").andExpect {
            status { isOk() }
            jsonPath("$[0].pickNumber") { value(1) }
            jsonPath("$[0].isUserPick") { value(true) }
            jsonPath("$[0].sleeperPlayerId") { value("P1") }
        }
    }

    @Test
    fun `GET picks marks pick as not user pick for other user`() {
        val draftId = UUID.randomUUID()
        val leagueId = UUID.randomUUID()
        val league = League(
            id = leagueId, platform = "sleeper", externalId = "L1",
            name = "Test", scoringFormat = "PPR", rosterPositions = "[]", teamCount = 12, season = 2025,
        )
        val draft = Draft(id = draftId, league = league, externalDraftId = "ext_1", status = "drafting")
        val pick = DraftPick(
            id = UUID.randomUUID(),
            draft = draft,
            player = null,
            sleeperPlayerId = "P2",
            pickNumber = 2,
            round = 1,
            rosterSlot = 2,
            pickedBy = "other_user",
            pickedAt = Instant.now(),
        )
        whenever(draftPickRepository.findByDraftIdOrderByPickNumberAsc(draftId))
            .thenReturn(listOf(pick))

        mvc.get("/api/v1/drafts/$draftId/picks?sleeperUserId=user_abc").andExpect {
            status { isOk() }
            jsonPath("$[0].isUserPick") { value(false) }
        }
    }
}
