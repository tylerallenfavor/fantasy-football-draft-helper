package com.fantasyhelper.player

import com.fantasyhelper.player.sleeper.SleeperClient
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class PlayerSyncService(
    private val sleeperClient: SleeperClient,
    private val playerRepository: PlayerRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    fun syncPlayers() {
        log.info("Starting player sync from Sleeper")

        val dtos = sleeperClient.fetchAllPlayers()
        if (dtos.isEmpty()) {
            log.warn("No players returned from Sleeper — aborting sync")
            return
        }

        val existingBySleeperId = playerRepository
            .findBySleeperIdIn(dtos.map { it.playerId })
            .associateBy { it.sleeperId }

        var newCount = 0
        val toSave = dtos.map { dto ->
            val existing = existingBySleeperId[dto.playerId]
            if (existing != null) {
                existing.apply {
                    name = dto.displayName
                    position = dto.position ?: position
                    nflTeam = dto.team
                    status = dto.status
                    injuryStatus = dto.injuryStatus
                    age = dto.age
                    yearsExp = dto.yearsExp
                    adp = dto.searchRank?.toBigDecimal()
                    updatedAt = Instant.now()
                }
            } else {
                newCount++
                Player(
                    sleeperId = dto.playerId,
                    name = dto.displayName,
                    position = dto.position ?: "UNK",
                    nflTeam = dto.team,
                    status = dto.status,
                    injuryStatus = dto.injuryStatus,
                    age = dto.age,
                    yearsExp = dto.yearsExp,
                    adp = dto.searchRank?.toBigDecimal(),
                )
            }
        }

        playerRepository.saveAll(toSave)
        log.info("Player sync complete: ${toSave.size} total ($newCount new, ${toSave.size - newCount} updated)")
    }
}
