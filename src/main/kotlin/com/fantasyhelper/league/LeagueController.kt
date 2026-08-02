package com.fantasyhelper.league

import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.web.PageableDefault
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.time.Year
import java.util.UUID

@RestController
@RequestMapping("/api/v1/leagues")
class LeagueController(
    private val leagueService: LeagueService,
    private val objectMapper: ObjectMapper,
) {

    @PostMapping("/sync")
    @ResponseStatus(HttpStatus.OK)
    fun sync(@RequestBody request: SyncLeaguesRequest): List<LeagueResponse> =
        leagueService
            .syncLeagues(request.username, request.season ?: (Year.now().value - 1))
            .map { LeagueResponse.from(it, objectMapper) }

    @GetMapping
    fun getLeagues(
        @RequestParam(required = false) season: Int?,
        @PageableDefault(size = 20) pageable: Pageable,
    ): Page<LeagueResponse> =
        leagueService.findAll(season, pageable).map { LeagueResponse.from(it, objectMapper) }

    @GetMapping("/{id}")
    fun getLeague(@PathVariable id: UUID): LeagueResponse =
        LeagueResponse.from(leagueService.findById(id), objectMapper)

    @GetMapping("/{id}/draft")
    fun getDraft(@PathVariable id: UUID): DraftResponse =
        DraftResponse.from(leagueService.findDraftByLeague(id))

    @GetMapping("/resolve-user")
    fun resolveUser(@RequestParam username: String): SleeperUserResponse {
        val user = leagueService.resolveSleeperUser(username)
        return SleeperUserResponse(userId = user.userId, username = user.username, displayName = user.displayName)
    }
}

data class SyncLeaguesRequest(
    val username: String,
    val season: Int? = null,
)

data class SleeperUserResponse(
    val userId: String,
    val username: String?,
    val displayName: String?,
)
