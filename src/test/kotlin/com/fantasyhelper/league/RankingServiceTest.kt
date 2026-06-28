package com.fantasyhelper.league

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fantasyhelper.player.Player
import com.fantasyhelper.player.PlayerProjection
import com.fantasyhelper.player.PlayerProjectionRepository
import com.fantasyhelper.player.PlayerRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Spy
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import java.math.BigDecimal
import java.util.UUID

@ExtendWith(MockitoExtension::class)
class RankingServiceTest {

    @Mock private lateinit var playerRepository: PlayerRepository
    @Mock private lateinit var projectionRepository: PlayerProjectionRepository
    @Spy  private val objectMapper = jacksonObjectMapper()

    @InjectMocks private lateinit var service: RankingService

    // --- recommend ---

    @Test
    fun `recommend returns empty list when no players available`() {
        whenever(playerRepository.findByPositionIn(any())).thenReturn(emptyList())

        val result = service.recommend(draft(), emptyList(), emptyList())

        assertThat(result).isEmpty()
    }

    @Test
    fun `recommend ranks higher-projected player first`() {
        val wr1 = player("W1", "Justin Jefferson", "WR")
        val wr2 = player("W2", "Davante Adams", "WR")
        val allPlayers = listOf(wr1, wr2)
        whenever(playerRepository.findByPositionIn(any())).thenReturn(allPlayers)
        whenever(projectionRepository.findByPlayerIdInAndSeasonAndWeekIsNull(any(), any()))
            .thenReturn(listOf(projection(wr1, 320.0), projection(wr2, 250.0)))

        val result = service.recommend(draft(), emptyList(), emptyList())

        assertThat(result).isNotEmpty
        assertThat(result[0].sleeperPlayerId).isEqualTo("W1")
    }

    @Test
    fun `recommend excludes drafted players`() {
        val qb1 = player("QB1", "Patrick Mahomes", "QB")
        val qb2 = player("QB2", "Josh Allen", "QB")
        val pick = draftPick(qb1, pickNumber = 1)
        whenever(playerRepository.findByPositionIn(any())).thenReturn(listOf(qb1, qb2))
        whenever(projectionRepository.findByPlayerIdInAndSeasonAndWeekIsNull(any(), any()))
            .thenReturn(listOf(projection(qb1, 450.0), projection(qb2, 400.0)))

        val result = service.recommend(draft(), listOf(pick), emptyList())

        assertThat(result.map { it.sleeperPlayerId }).doesNotContain("QB1")
        assertThat(result.map { it.sleeperPlayerId }).contains("QB2")
    }

    @Test
    fun `recommend applies need bonus for unfilled roster slot`() {
        val te = player("TE1", "Travis Kelce", "TE")
        val wr = player("WR1", "Stefon Diggs", "WR")
        whenever(playerRepository.findByPositionIn(any())).thenReturn(listOf(te, wr))
        whenever(projectionRepository.findByPlayerIdInAndSeasonAndWeekIsNull(any(), any()))
            .thenReturn(listOf(
                projection(te, 200.0),  // lower raw pts
                projection(wr, 210.0),  // slightly higher raw pts
            ))

        // User has 2 WRs already, still needs a TE
        val userTeam = listOf(
            userTeamEntry(wr, draft = draft()),
            userTeamEntry(wr, draft = draft()),
        )

        val result = service.recommend(draft(), emptyList(), userTeam)

        // TE should be boosted by need bonus enough to compete with WR
        val teResult = result.find { it.position == "TE" }
        assertThat(teResult).isNotNull
        assertThat(teResult!!.needBonus).isGreaterThan(0.0)
    }

    @Test
    fun `recommend scores are non-negative`() {
        val players = listOf(
            player("QB1", "Lamar Jackson", "QB"),
            player("RB1", "Christian McCaffrey", "RB"),
            player("WR1", "Tyreek Hill", "WR"),
            player("TE1", "Mark Andrews", "TE"),
        )
        whenever(playerRepository.findByPositionIn(any())).thenReturn(players)
        whenever(projectionRepository.findByPlayerIdInAndSeasonAndWeekIsNull(any(), any()))
            .thenReturn(players.mapIndexed { i, p -> projection(p, (400 - i * 50).toDouble()) })

        val result = service.recommend(draft(), emptyList(), emptyList())

        assertThat(result).allSatisfy { rec ->
            assertThat(rec.score).isGreaterThanOrEqualTo(0.0)
        }
    }

    @Test
    fun `recommend falls back to adp estimate when no projection exists`() {
        val qb = player("QB1", "Jalen Hurts", "QB", adp = BigDecimal("5.0"))
        whenever(playerRepository.findByPositionIn(any())).thenReturn(listOf(qb))
        whenever(projectionRepository.findByPlayerIdInAndSeasonAndWeekIsNull(any(), any()))
            .thenReturn(emptyList())

        val result = service.recommend(draft(), emptyList(), emptyList())

        assertThat(result).hasSize(1)
        assertThat(result[0].projectedPoints).isGreaterThan(0.0)
    }

    // --- helpers ---

    private val leagueId = UUID.randomUUID()

    private fun draft(): Draft {
        val league = League(
            id = leagueId,
            platform = "sleeper",
            externalId = "L1",
            name = "Test League",
            scoringFormat = "PPR",
            rosterPositions = """["QB","RB","RB","WR","WR","TE","FLEX","BN","BN","BN"]""",
            teamCount = 12,
            season = 2025,
        )
        return Draft(
            id = UUID.randomUUID(),
            league = league,
            externalDraftId = "ext_1",
            status = "drafting",
        )
    }

    private fun player(
        sleeperId: String,
        name: String,
        position: String,
        adp: BigDecimal? = null,
    ) = Player(
        id = UUID.randomUUID(),
        sleeperId = sleeperId,
        name = name,
        position = position,
        nflTeam = "NFL",
        status = "Active",
        injuryStatus = null,
        age = 27,
        yearsExp = 5,
        adp = adp,
    )

    private fun projection(player: Player, pts: Double) = PlayerProjection(
        id = UUID.randomUUID(),
        player = player,
        season = 2025,
        week = null,
        projectedPoints = BigDecimal.valueOf(pts),
        source = "sleeper",
    )

    private fun draftPick(player: Player, pickNumber: Int): DraftPick {
        val d = draft()
        return DraftPick(
            id = UUID.randomUUID(),
            draft = d,
            player = player,
            sleeperPlayerId = player.sleeperId,
            pickNumber = pickNumber,
            round = 1,
            rosterSlot = 1,
            pickedBy = "other_user",
        )
    }

    private fun userTeamEntry(player: Player, draft: Draft) = UserTeam(
        id = UUID.randomUUID(),
        draft = draft,
        player = player,
    )
}
