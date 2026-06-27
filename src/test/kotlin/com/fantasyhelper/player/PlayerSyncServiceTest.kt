package com.fantasyhelper.player

import com.fantasyhelper.player.sleeper.SleeperClient
import com.fantasyhelper.player.sleeper.SleeperPlayerDto
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.math.BigDecimal
import java.util.UUID

@ExtendWith(MockitoExtension::class)
class PlayerSyncServiceTest {

    @Mock private lateinit var sleeperClient: SleeperClient
    @Mock private lateinit var playerRepository: PlayerRepository

    @InjectMocks private lateinit var playerSyncService: PlayerSyncService

    @Test
    fun `syncPlayers inserts new players when none exist`() {
        val dtos = listOf(
            dto("10", "Patrick Mahomes", "QB", "KC", rank = 1),
            dto("20", "Justin Jefferson", "WR", "MIN", rank = 5),
        )
        whenever(sleeperClient.fetchAllPlayers()).thenReturn(dtos)
        whenever(playerRepository.findBySleeperIdIn(listOf("10", "20"))).thenReturn(emptyList())
        whenever(playerRepository.saveAll(org.mockito.kotlin.any<List<Player>>())).thenAnswer { it.arguments[0] }

        playerSyncService.syncPlayers()

        val captor = argumentCaptor<List<Player>>()
        verify(playerRepository).saveAll(captor.capture())
        val saved = captor.firstValue
        assertThat(saved).hasSize(2)
        assertThat(saved.map { it.sleeperId }).containsExactlyInAnyOrder("10", "20")
        assertThat(saved.all { it.id == null }).isTrue()
    }

    @Test
    fun `syncPlayers updates fields on existing players`() {
        val dto = dto("10", "Patrick Mahomes", "QB", "KC", rank = 2)
        val existing = Player(
            id = UUID.randomUUID(),
            sleeperId = "10",
            name = "Old Name",
            position = "QB",
            nflTeam = "KC",
            status = null,
            injuryStatus = null,
            age = null,
            yearsExp = null,
            adp = BigDecimal("99"),
        )

        whenever(sleeperClient.fetchAllPlayers()).thenReturn(listOf(dto))
        whenever(playerRepository.findBySleeperIdIn(listOf("10"))).thenReturn(listOf(existing))
        whenever(playerRepository.saveAll(org.mockito.kotlin.any<List<Player>>())).thenAnswer { it.arguments[0] }

        playerSyncService.syncPlayers()

        val captor = argumentCaptor<List<Player>>()
        verify(playerRepository).saveAll(captor.capture())
        val saved = captor.firstValue.first()
        assertThat(saved.name).isEqualTo("Patrick Mahomes")
        assertThat(saved.adp).isEqualByComparingTo(BigDecimal("2"))
        assertThat(saved.id).isEqualTo(existing.id)
    }

    @Test
    fun `syncPlayers does nothing when Sleeper returns empty list`() {
        whenever(sleeperClient.fetchAllPlayers()).thenReturn(emptyList())

        playerSyncService.syncPlayers()

        verify(playerRepository, never()).saveAll(org.mockito.kotlin.any<List<Player>>())
    }

    private fun dto(
        id: String,
        name: String,
        position: String,
        team: String,
        rank: Int,
    ) = SleeperPlayerDto(
        playerId = id,
        fullName = name,
        position = position,
        team = team,
        sport = "nfl",
        searchRank = rank,
    )
}
