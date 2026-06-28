package com.fantasyhelper.league

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*
import java.util.UUID

@RestController
@RequestMapping("/api/v1/drafts")
class DraftController(
    private val draftMonitorService: DraftMonitorService,
    private val rankingService: RankingService,
    private val draftPickRepository: DraftPickRepository,
    private val userTeamRepository: UserTeamRepository,
    private val draftRepository: DraftRepository,
) {

    @PostMapping("/{id}/start-monitor")
    @ResponseStatus(HttpStatus.OK)
    fun startMonitor(
        @PathVariable id: UUID,
        @RequestBody request: StartMonitorRequest,
    ): MonitorStatusResponse {
        draftMonitorService.startMonitor(id, request.sleeperUserId)
        return MonitorStatusResponse(draftId = id, monitoring = true, sleeperUserId = request.sleeperUserId)
    }

    @PostMapping("/{id}/stop-monitor")
    @ResponseStatus(HttpStatus.OK)
    fun stopMonitor(@PathVariable id: UUID): MonitorStatusResponse {
        draftMonitorService.stopMonitor(id)
        return MonitorStatusResponse(draftId = id, monitoring = false, sleeperUserId = null)
    }

    @GetMapping("/{id}")
    fun getDraft(@PathVariable id: UUID): DraftResponse {
        val draft = draftRepository.findById(id)
            .orElseThrow { NoSuchElementException("Draft $id not found") }
        return DraftResponse.from(draft)
    }

    @GetMapping("/{id}/picks")
    fun getPicks(
        @PathVariable id: UUID,
        @RequestParam(required = false) sleeperUserId: String?,
    ): List<DraftPickResponse> =
        draftPickRepository.findByDraftIdOrderByPickNumberAsc(id)
            .map { DraftPickResponse.from(it, sleeperUserId) }

    @GetMapping("/{id}/recommendations")
    fun getRecommendations(@PathVariable id: UUID): List<RecommendationResponse> {
        val draft = draftRepository.findById(id)
            .orElseThrow { NoSuchElementException("Draft $id not found") }
        val picks = draftPickRepository.findByDraftId(id)
        val userTeam = userTeamRepository.findByDraftId(id)
        return rankingService.recommend(draft, picks, userTeam)
    }
}

data class StartMonitorRequest(val sleeperUserId: String)

data class MonitorStatusResponse(
    val draftId: UUID,
    val monitoring: Boolean,
    val sleeperUserId: String?,
)
