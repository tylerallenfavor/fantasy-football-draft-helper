package com.fantasyhelper.league

import com.fasterxml.jackson.databind.ObjectMapper
import com.fantasyhelper.league.sleeper.SleeperLeagueClient
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class LeagueService(
    private val sleeperLeagueClient: SleeperLeagueClient,
    private val leagueRepository: LeagueRepository,
    private val draftRepository: DraftRepository,
    private val objectMapper: ObjectMapper,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun syncLeagues(username: String, season: Int): List<League> {
        val user = sleeperLeagueClient.fetchUser(username)
        val dtos = sleeperLeagueClient.fetchLeaguesForUser(user.userId, season)
        log.info("Syncing {} leagues for user '{}' season {}", dtos.size, username, season)

        val existingByExternalId = leagueRepository
            .findByPlatformAndExternalIdIn("sleeper", dtos.map { it.leagueId })
            .associateBy { it.externalId }

        var newCount = 0
        val toSave = dtos.map { dto ->
            val existing = existingByExternalId[dto.leagueId]
            if (existing != null) {
                existing.apply {
                    name = dto.name
                    scoringFormat = deriveScoringFormat(dto.scoringSettings)
                    rosterPositions = objectMapper.writeValueAsString(dto.rosterPositions)
                    scoringSettings = objectMapper.writeValueAsString(dto.scoringSettings)
                    teamCount = dto.totalRosters
                }
            } else {
                newCount++
                League(
                    platform = "sleeper",
                    externalId = dto.leagueId,
                    name = dto.name,
                    scoringFormat = deriveScoringFormat(dto.scoringSettings),
                    rosterPositions = objectMapper.writeValueAsString(dto.rosterPositions),
                    scoringSettings = objectMapper.writeValueAsString(dto.scoringSettings),
                    teamCount = dto.totalRosters,
                    season = season,
                )
            }
        }

        val saved = leagueRepository.saveAll(toSave)
        log.info("League sync complete: {} total ({} new, {} updated)", saved.size, newCount, saved.size - newCount)

        saved.forEach { league ->
            val draftId = dtos.first { it.leagueId == league.externalId }.draftId
            if (draftId != null) {
                runCatching { syncDraft(league, draftId) }
                    .onFailure { log.warn("Failed to sync draft $draftId for league ${league.id}", it) }
            }
        }

        return saved
    }

    private fun syncDraft(league: League, draftId: String) {
        val dto = sleeperLeagueClient.fetchDraft(draftId)
        val existing = draftRepository.findByExternalDraftId(draftId)

        if (existing != null) {
            existing.apply {
                status = dto.status ?: status
                draftOrder = dto.draftOrder?.let { objectMapper.writeValueAsString(it) }
                settings = objectMapper.writeValueAsString(dto.settings)
                startedAt = dto.startTime?.let { Instant.ofEpochMilli(it) }
            }
            draftRepository.save(existing)
        } else {
            draftRepository.save(
                Draft(
                    league = league,
                    externalDraftId = draftId,
                    status = dto.status ?: "pre_draft",
                    draftOrder = dto.draftOrder?.let { objectMapper.writeValueAsString(it) },
                    settings = objectMapper.writeValueAsString(dto.settings),
                    startedAt = dto.startTime?.let { Instant.ofEpochMilli(it) },
                )
            )
        }
    }

    fun resolveSleeperUser(username: String) = sleeperLeagueClient.fetchUser(username)

    fun findAll(season: Int?, pageable: Pageable): Page<League> =
        if (season != null) leagueRepository.findBySeason(season, pageable)
        else leagueRepository.findAll(pageable)

    fun findById(id: UUID): League =
        leagueRepository.findById(id)
            .orElseThrow { NoSuchElementException("League $id not found") }

    fun findDraftByLeague(leagueId: UUID): Draft =
        draftRepository.findByLeagueId(leagueId)
            ?: throw NoSuchElementException("No draft found for league $leagueId")

    internal fun deriveScoringFormat(scoringSettings: Map<String, Double>): String {
        val rec = scoringSettings["rec"] ?: 0.0
        return when {
            rec >= 1.0 -> "PPR"
            rec >= 0.5 -> "HALF_PPR"
            else       -> "STANDARD"
        }
    }
}
