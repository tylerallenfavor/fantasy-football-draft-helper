package com.fantasyhelper.league

import com.fantasyhelper.league.sleeper.SleeperLeagueClient
import com.fantasyhelper.player.PlayerRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

@Service
class DraftMonitorService(
    private val draftRepository: DraftRepository,
    private val draftPickRepository: DraftPickRepository,
    private val userTeamRepository: UserTeamRepository,
    private val playerRepository: PlayerRepository,
    private val sleeperLeagueClient: SleeperLeagueClient,
    private val rankingService: RankingService,
    private val draftWebSocketService: DraftWebSocketService,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    // draftId → Sleeper user ID being tracked
    private val monitored = ConcurrentHashMap<UUID, String>()

    fun startMonitor(draftId: UUID, sleeperUserId: String) {
        val draft = draftRepository.findById(draftId)
            .orElseThrow { NoSuchElementException("Draft $draftId not found") }
        check(draft.status != "complete") { "Draft $draftId is already complete" }
        monitored[draftId] = sleeperUserId
        log.info("Started monitoring draft {} for Sleeper user {}", draftId, sleeperUserId)
    }

    fun stopMonitor(draftId: UUID) {
        monitored.remove(draftId)
        log.info("Stopped monitoring draft {}", draftId)
    }

    fun monitoredDraftIds(): Set<UUID> = monitored.keys.toSet()

    @Scheduled(fixedDelay = 5000)
    fun pollDrafts() {
        if (monitored.isEmpty()) return
        monitored.forEach { (draftId, sleeperUserId) ->
            runCatching { pollDraft(draftId, sleeperUserId) }
                .onFailure { log.warn("Error polling draft {}: {}", draftId, it.message) }
        }
    }

    private fun pollDraft(draftId: UUID, sleeperUserId: String) {
        val draft = draftRepository.findById(draftId).orElse(null) ?: return

        val remotePicks = sleeperLeagueClient.fetchDraftPicks(draft.externalDraftId)
        val remoteDraft = sleeperLeagueClient.fetchDraft(draft.externalDraftId)

        if (remoteDraft.status != null && remoteDraft.status != draft.status) {
            draft.status = remoteDraft.status
            draftRepository.save(draft)
        }

        val existingPicks = draftPickRepository.findByDraftId(draftId)
        val existingPickNumbers = existingPicks.map { it.pickNumber }.toSet()
        val newPickDtos = remotePicks.filter { it.pickNo !in existingPickNumbers }

        if (newPickDtos.isNotEmpty()) {
            val playersBySleeperId = playerRepository
                .findBySleeperIdIn(newPickDtos.mapNotNull { it.playerId })
                .associateBy { it.sleeperId }

            val newPickEntities = newPickDtos.map { dto ->
                DraftPick(
                    draft = draft,
                    player = dto.playerId?.let { playersBySleeperId[it] },
                    sleeperPlayerId = dto.playerId,
                    pickNumber = dto.pickNo,
                    round = dto.round,
                    rosterSlot = dto.draftSlot,
                    pickedBy = dto.pickedBy,
                    pickedAt = Instant.now(),
                )
            }
            val savedPicks = draftPickRepository.saveAll(newPickEntities)

            val existingUserPlayerIds = userTeamRepository.findByDraftId(draftId)
                .map { it.player.id }.toSet()
            val userTeamEntries = savedPicks
                .filter { it.pickedBy == sleeperUserId && it.player != null }
                .filter { it.player!!.id !in existingUserPlayerIds }
                .map { UserTeam(draft = draft, player = it.player!!) }
            if (userTeamEntries.isNotEmpty()) {
                userTeamRepository.saveAll(userTeamEntries)
            }

            log.info("Draft {}: persisted {} new picks ({} user picks)",
                draftId, newPickDtos.size, userTeamEntries.size)

            val allPicks = existingPicks + savedPicks
            val userTeam = userTeamRepository.findByDraftId(draftId)
            val recommendations = rankingService.recommend(draft, allPicks, userTeam)
            draftWebSocketService.pushRecommendations(draftId, recommendations)
        }

        if (remoteDraft.status == "complete") {
            monitored.remove(draftId)
            log.info("Draft {} complete — stopped monitoring", draftId)
        }
    }
}
