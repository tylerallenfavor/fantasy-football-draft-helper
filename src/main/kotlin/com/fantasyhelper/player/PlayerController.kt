package com.fantasyhelper.player

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.web.PageableDefault
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/v1/players")
class PlayerController(
    private val playerService: PlayerService,
    private val playerSyncService: PlayerSyncService,
) {

    @GetMapping
    fun getPlayers(
        @RequestParam(required = false) position: String?,
        @RequestParam(required = false) team: String?,
        @PageableDefault(size = 50) pageable: Pageable,
    ): Page<PlayerResponse> =
        playerService.findAll(position, team, pageable).map { PlayerResponse.from(it) }

    @GetMapping("/{id}")
    fun getPlayer(@PathVariable id: UUID): PlayerResponse =
        PlayerResponse.from(playerService.findById(id))

    @PostMapping("/sync")
    fun triggerSync(): ResponseEntity<Map<String, String>> {
        playerSyncService.syncPlayers()
        return ResponseEntity.ok(mapOf("status" to "sync completed"))
    }
}
