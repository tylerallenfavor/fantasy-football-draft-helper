package com.fantasyhelper.player

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class PlayerService(private val playerRepository: PlayerRepository) {

    fun findAll(position: String?, team: String?, pageable: Pageable): Page<Player> =
        playerRepository.findFiltered(position, team, pageable)

    fun findById(id: UUID): Player =
        playerRepository.findById(id)
            .orElseThrow { NoSuchElementException("Player $id not found") }
}
