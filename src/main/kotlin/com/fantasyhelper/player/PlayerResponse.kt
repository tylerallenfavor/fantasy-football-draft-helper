package com.fantasyhelper.player

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class PlayerResponse(
    val id: UUID,
    val sleeperId: String,
    val name: String,
    val position: String,
    val nflTeam: String?,
    val status: String?,
    val injuryStatus: String?,
    val age: Int?,
    val yearsExp: Int?,
    val adp: BigDecimal?,
    val updatedAt: Instant,
) {
    companion object {
        fun from(player: Player) = PlayerResponse(
            id = player.id!!,
            sleeperId = player.sleeperId,
            name = player.name,
            position = player.position,
            nflTeam = player.nflTeam,
            status = player.status,
            injuryStatus = player.injuryStatus,
            age = player.age,
            yearsExp = player.yearsExp,
            adp = player.adp,
            updatedAt = player.updatedAt,
        )
    }
}
