package com.fantasyhelper.player

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import java.util.Optional
import java.util.UUID

@ExtendWith(MockitoExtension::class)
class PlayerServiceTest {

    @Mock private lateinit var playerRepository: PlayerRepository

    @InjectMocks private lateinit var playerService: PlayerService

    @Test
    fun `findAll delegates to repository with position and team filters`() {
        val pageable = PageRequest.of(0, 10)
        val expected = PageImpl(listOf(player()))
        whenever(playerRepository.findFiltered(eq("QB"), eq("KC"), eq(pageable))).thenReturn(expected)

        val result = playerService.findAll("QB", "KC", pageable)

        assertThat(result.content).hasSize(1)
    }

    @Test
    fun `findAll passes null filters through to repository`() {
        val pageable = PageRequest.of(0, 50)
        whenever(playerRepository.findFiltered(eq(null), eq(null), any())).thenReturn(PageImpl(emptyList()))

        playerService.findAll(null, null, pageable)
    }

    @Test
    fun `findById returns player when found`() {
        val p = player()
        whenever(playerRepository.findById(p.id!!)).thenReturn(Optional.of(p))

        val result = playerService.findById(p.id!!)

        assertThat(result.sleeperId).isEqualTo(p.sleeperId)
    }

    @Test
    fun `findById throws NoSuchElementException when player does not exist`() {
        val id = UUID.randomUUID()
        whenever(playerRepository.findById(id)).thenReturn(Optional.empty())

        assertThatThrownBy { playerService.findById(id) }
            .isInstanceOf(NoSuchElementException::class.java)
            .hasMessageContaining(id.toString())
    }

    private fun player() = Player(
        id = UUID.randomUUID(),
        sleeperId = "42",
        name = "Patrick Mahomes",
        position = "QB",
        nflTeam = "KC",
        status = "Active",
        injuryStatus = null,
        age = 28,
        yearsExp = 6,
        adp = java.math.BigDecimal("1.0"),
    )
}
