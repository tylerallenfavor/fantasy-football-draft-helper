package com.fantasyhelper.league

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fantasyhelper.league.sleeper.SleeperDraftDto
import com.fantasyhelper.league.sleeper.SleeperLeagueClient
import com.fantasyhelper.league.sleeper.SleeperLeagueDto
import com.fantasyhelper.league.sleeper.SleeperUserDto
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Spy
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doAnswer
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.Optional
import java.util.UUID

@ExtendWith(MockitoExtension::class)
class LeagueServiceTest {

    @Mock private lateinit var sleeperLeagueClient: SleeperLeagueClient
    @Mock private lateinit var leagueRepository: LeagueRepository
    @Mock private lateinit var draftRepository: DraftRepository
    @Spy  private val objectMapper = jacksonObjectMapper()

    @InjectMocks private lateinit var leagueService: LeagueService

    // --- deriveScoringFormat ---

    @Test
    fun `deriveScoringFormat returns PPR when rec is 1`() {
        assertThat(leagueService.deriveScoringFormat(mapOf("rec" to 1.0))).isEqualTo("PPR")
    }

    @Test
    fun `deriveScoringFormat returns HALF_PPR when rec is 0_5`() {
        assertThat(leagueService.deriveScoringFormat(mapOf("rec" to 0.5))).isEqualTo("HALF_PPR")
    }

    @Test
    fun `deriveScoringFormat returns STANDARD when rec is absent`() {
        assertThat(leagueService.deriveScoringFormat(emptyMap())).isEqualTo("STANDARD")
    }

    @Test
    fun `deriveScoringFormat returns STANDARD when rec is 0`() {
        assertThat(leagueService.deriveScoringFormat(mapOf("rec" to 0.0))).isEqualTo("STANDARD")
    }

    // --- syncLeagues ---

    @Test
    fun `syncLeagues inserts new leagues returned by Sleeper`() {
        setupSleeperMocks(listOf(leagueDto("L1"), leagueDto("L2")))
        whenever(leagueRepository.findByPlatformAndExternalIdIn(any(), any())).thenReturn(emptyList())
        whenever(leagueRepository.saveAll(any<List<League>>())).thenAnswer { it.arguments[0] }
        whenever(draftRepository.findByExternalDraftId(any())).thenReturn(null)
        doAnswer { it.arguments[0] }.whenever(draftRepository).save(any())

        val result = leagueService.syncLeagues("tylerallen", 2025)

        assertThat(result).hasSize(2)
        val captor = argumentCaptor<List<League>>()
        verify(leagueRepository).saveAll(captor.capture())
        assertThat(captor.firstValue.map { it.externalId }).containsExactlyInAnyOrder("L1", "L2")
        assertThat(captor.firstValue.all { it.id == null }).isTrue()
    }

    @Test
    fun `syncLeagues updates existing league fields`() {
        val existing = league(externalId = "L1", name = "Old Name", scoringFormat = "STANDARD")
        setupSleeperMocks(listOf(leagueDto("L1", name = "New Name", rec = 1.0)))
        whenever(leagueRepository.findByPlatformAndExternalIdIn(any(), any())).thenReturn(listOf(existing))
        whenever(leagueRepository.saveAll(any<List<League>>())).thenAnswer { it.arguments[0] }
        whenever(draftRepository.findByExternalDraftId(any())).thenReturn(null)
        doAnswer { it.arguments[0] }.whenever(draftRepository).save(any())

        leagueService.syncLeagues("tylerallen", 2025)

        assertThat(existing.name).isEqualTo("New Name")
        assertThat(existing.scoringFormat).isEqualTo("PPR")
    }

    @Test
    fun `syncLeagues syncs draft for each league that has a draft_id`() {
        setupSleeperMocks(listOf(leagueDto("L1", draftId = "D1")))
        whenever(leagueRepository.findByPlatformAndExternalIdIn(any(), any())).thenReturn(emptyList())
        whenever(leagueRepository.saveAll(any<List<League>>())).thenAnswer { it.arguments[0] }
        whenever(draftRepository.findByExternalDraftId("D1")).thenReturn(null)
        doAnswer { it.arguments[0] }.whenever(draftRepository).save(any())

        leagueService.syncLeagues("tylerallen", 2025)

        verify(sleeperLeagueClient).fetchDraft("D1")
        verify(draftRepository).save(any())
    }

    @Test
    fun `syncLeagues skips draft sync when league has no draft_id`() {
        setupSleeperMocks(listOf(leagueDto("L1", draftId = null)))
        whenever(leagueRepository.findByPlatformAndExternalIdIn(any(), any())).thenReturn(emptyList())
        whenever(leagueRepository.saveAll(any<List<League>>())).thenAnswer { it.arguments[0] }

        leagueService.syncLeagues("tylerallen", 2025)

        verify(sleeperLeagueClient, never()).fetchDraft(any())
    }

    // --- findById ---

    @Test
    fun `findById returns league when found`() {
        val l = league()
        whenever(leagueRepository.findById(l.id!!)).thenReturn(Optional.of(l))

        assertThat(leagueService.findById(l.id!!).externalId).isEqualTo(l.externalId)
    }

    @Test
    fun `findById throws NoSuchElementException when league does not exist`() {
        val id = UUID.randomUUID()
        whenever(leagueRepository.findById(id)).thenReturn(Optional.empty())

        assertThatThrownBy { leagueService.findById(id) }
            .isInstanceOf(NoSuchElementException::class.java)
    }

    // --- findDraftByLeague ---

    @Test
    fun `findDraftByLeague throws when no draft exists for league`() {
        val id = UUID.randomUUID()
        whenever(draftRepository.findByLeagueId(id)).thenReturn(null)

        assertThatThrownBy { leagueService.findDraftByLeague(id) }
            .isInstanceOf(NoSuchElementException::class.java)
    }

    // --- helpers ---

    private fun setupSleeperMocks(leagues: List<SleeperLeagueDto>) {
        whenever(sleeperLeagueClient.fetchUser("tylerallen"))
            .thenReturn(SleeperUserDto(userId = "user_001", username = "tylerallen"))
        whenever(sleeperLeagueClient.fetchLeaguesForUser("user_001", 2025)).thenReturn(leagues)
        leagues.filter { it.draftId != null }.forEach { dto ->
            whenever(sleeperLeagueClient.fetchDraft(dto.draftId!!))
                .thenReturn(SleeperDraftDto(draftId = dto.draftId!!, status = "complete"))
        }
    }

    private fun leagueDto(
        id: String,
        name: String = "Test League",
        rec: Double = 1.0,
        draftId: String? = "draft_$id",
    ) = SleeperLeagueDto(
        leagueId = id,
        name = name,
        totalRosters = 12,
        rosterPositions = listOf("QB", "RB", "WR", "TE"),
        scoringSettings = mapOf("rec" to rec, "pass_td" to 4.0),
        draftId = draftId,
    )

    private fun league(
        id: UUID = UUID.randomUUID(),
        externalId: String = "L1",
        name: String = "Test League",
        scoringFormat: String = "PPR",
    ) = League(
        id = id,
        platform = "sleeper",
        externalId = externalId,
        name = name,
        scoringFormat = scoringFormat,
        rosterPositions = """["QB","RB","WR","TE"]""",
        teamCount = 12,
        season = 2025,
    )
}
