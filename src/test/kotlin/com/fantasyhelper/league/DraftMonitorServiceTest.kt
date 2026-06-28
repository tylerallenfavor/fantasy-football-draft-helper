package com.fantasyhelper.league

import com.fantasyhelper.league.sleeper.SleeperDraftDto
import com.fantasyhelper.league.sleeper.SleeperDraftPickDto
import com.fantasyhelper.league.sleeper.SleeperLeagueClient
import com.fantasyhelper.player.Player
import com.fantasyhelper.player.PlayerRepository
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.Optional
import java.util.UUID

@ExtendWith(MockitoExtension::class)
class DraftMonitorServiceTest {

    @Mock private lateinit var draftRepository: DraftRepository
    @Mock private lateinit var draftPickRepository: DraftPickRepository
    @Mock private lateinit var userTeamRepository: UserTeamRepository
    @Mock private lateinit var playerRepository: PlayerRepository
    @Mock private lateinit var sleeperLeagueClient: SleeperLeagueClient
    @Mock private lateinit var rankingService: RankingService
    @Mock private lateinit var draftWebSocketService: DraftWebSocketService

    @InjectMocks private lateinit var service: DraftMonitorService

    private val leagueId = UUID.randomUUID()
    private val draftId = UUID.randomUUID()
    private lateinit var draft: Draft

    @BeforeEach
    fun setUp() {
        val league = League(
            id = leagueId,
            platform = "sleeper",
            externalId = "L1",
            name = "Test",
            scoringFormat = "PPR",
            rosterPositions = "[]",
            teamCount = 12,
            season = 2025,
        )
        draft = Draft(
            id = draftId,
            league = league,
            externalDraftId = "ext_draft_1",
            status = "drafting",
        )
    }

    // --- startMonitor ---

    @Test
    fun `startMonitor registers draft for polling`() {
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))

        service.startMonitor(draftId, "user_abc")

        assertThat(service.monitoredDraftIds()).containsExactly(draftId)
    }

    @Test
    fun `startMonitor throws when draft does not exist`() {
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.empty())

        assertThatThrownBy { service.startMonitor(draftId, "user_abc") }
            .isInstanceOf(NoSuchElementException::class.java)
    }

    @Test
    fun `startMonitor throws when draft is already complete`() {
        draft.status = "complete"
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))

        assertThatThrownBy { service.startMonitor(draftId, "user_abc") }
            .isInstanceOf(IllegalStateException::class.java)
    }

    // --- stopMonitor ---

    @Test
    fun `stopMonitor removes draft from monitored set`() {
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))
        service.startMonitor(draftId, "user_abc")

        service.stopMonitor(draftId)

        assertThat(service.monitoredDraftIds()).isEmpty()
    }

    // --- pollDrafts ---

    @Test
    fun `pollDrafts does nothing when no drafts are monitored`() {
        service.pollDrafts()

        verify(sleeperLeagueClient, never()).fetchDraftPicks(any())
    }

    @Test
    fun `pollDrafts persists new picks and user team entries`() {
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))
        service.startMonitor(draftId, "user_abc")

        val player = player("P1", "Josh Allen", "QB")
        val pick = pickDto(pickNo = 1, playerId = "P1", pickedBy = "user_abc")
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))
        whenever(sleeperLeagueClient.fetchDraftPicks("ext_draft_1")).thenReturn(listOf(pick))
        whenever(sleeperLeagueClient.fetchDraft("ext_draft_1"))
            .thenReturn(SleeperDraftDto(draftId = "ext_draft_1", status = "drafting"))
        whenever(draftPickRepository.findByDraftId(draftId)).thenReturn(emptyList())
        whenever(playerRepository.findBySleeperIdIn(listOf("P1"))).thenReturn(listOf(player))
        whenever(draftPickRepository.saveAll(any<List<DraftPick>>())).thenAnswer { it.arguments[0] }
        whenever(userTeamRepository.findByDraftId(draftId)).thenReturn(emptyList())
        whenever(userTeamRepository.saveAll(any<List<UserTeam>>())).thenAnswer { it.arguments[0] }

        service.pollDrafts()

        val pickCaptor = argumentCaptor<List<DraftPick>>()
        verify(draftPickRepository).saveAll(pickCaptor.capture())
        assertThat(pickCaptor.firstValue).hasSize(1)
        assertThat(pickCaptor.firstValue[0].pickNumber).isEqualTo(1)
        assertThat(pickCaptor.firstValue[0].pickedBy).isEqualTo("user_abc")

        val teamCaptor = argumentCaptor<List<UserTeam>>()
        verify(userTeamRepository).saveAll(teamCaptor.capture())
        assertThat(teamCaptor.firstValue).hasSize(1)
        assertThat(teamCaptor.firstValue[0].player.sleeperId).isEqualTo("P1")
    }

    @Test
    fun `pollDrafts skips already-persisted picks`() {
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))
        service.startMonitor(draftId, "user_abc")

        val existingPick = DraftPick(
            draft = draft,
            player = null,
            sleeperPlayerId = "P1",
            pickNumber = 1,
            round = 1,
            rosterSlot = 1,
            pickedBy = "user_abc",
        )
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))
        whenever(sleeperLeagueClient.fetchDraftPicks("ext_draft_1"))
            .thenReturn(listOf(pickDto(pickNo = 1, playerId = "P1", pickedBy = "user_abc")))
        whenever(sleeperLeagueClient.fetchDraft("ext_draft_1"))
            .thenReturn(SleeperDraftDto(draftId = "ext_draft_1", status = "drafting"))
        whenever(draftPickRepository.findByDraftId(draftId)).thenReturn(listOf(existingPick))

        service.pollDrafts()

        verify(draftPickRepository, never()).saveAll(any<List<DraftPick>>())
    }

    @Test
    fun `pollDrafts stops monitoring when remote draft is complete`() {
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))
        service.startMonitor(draftId, "user_abc")

        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))
        whenever(sleeperLeagueClient.fetchDraftPicks("ext_draft_1")).thenReturn(emptyList())
        whenever(sleeperLeagueClient.fetchDraft("ext_draft_1"))
            .thenReturn(SleeperDraftDto(draftId = "ext_draft_1", status = "complete"))
        whenever(draftPickRepository.findByDraftId(draftId)).thenReturn(emptyList())
        doReturn(draft).whenever(draftRepository).save(any())

        service.pollDrafts()

        assertThat(service.monitoredDraftIds()).isEmpty()
    }

    @Test
    fun `pollDrafts does not add pick to user team when picked by another user`() {
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))
        service.startMonitor(draftId, "user_abc")

        val player = player("P1", "Justin Jefferson", "WR")
        val pick = pickDto(pickNo = 1, playerId = "P1", pickedBy = "other_user")
        whenever(draftRepository.findById(draftId)).thenReturn(Optional.of(draft))
        whenever(sleeperLeagueClient.fetchDraftPicks("ext_draft_1")).thenReturn(listOf(pick))
        whenever(sleeperLeagueClient.fetchDraft("ext_draft_1"))
            .thenReturn(SleeperDraftDto(draftId = "ext_draft_1", status = "drafting"))
        whenever(draftPickRepository.findByDraftId(draftId)).thenReturn(emptyList())
        whenever(playerRepository.findBySleeperIdIn(listOf("P1"))).thenReturn(listOf(player))
        whenever(draftPickRepository.saveAll(any<List<DraftPick>>())).thenAnswer { it.arguments[0] }
        whenever(userTeamRepository.findByDraftId(draftId)).thenReturn(emptyList())

        service.pollDrafts()

        verify(userTeamRepository, never()).saveAll(any<List<UserTeam>>())
    }

    // --- helpers ---

    private fun player(sleeperId: String, name: String, position: String) = Player(
        id = UUID.randomUUID(),
        sleeperId = sleeperId,
        name = name,
        position = position,
        nflTeam = "BUF",
        status = "Active",
        injuryStatus = null,
        age = 27,
        yearsExp = 5,
        adp = null,
    )

    private fun pickDto(pickNo: Int, playerId: String?, pickedBy: String?) = SleeperDraftPickDto(
        pickNo = pickNo,
        round = 1,
        draftSlot = pickNo,
        playerId = playerId,
        pickedBy = pickedBy,
        draftId = "ext_draft_1",
    )
}
