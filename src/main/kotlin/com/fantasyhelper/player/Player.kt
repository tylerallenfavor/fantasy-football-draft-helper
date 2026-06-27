package com.fantasyhelper.player

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "players")
class Player(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @Column(name = "sleeper_id", nullable = false, unique = true)
    val sleeperId: String,

    @Column(nullable = false)
    var name: String,

    @Column(nullable = false)
    var position: String,

    @Column(name = "nfl_team")
    var nflTeam: String?,

    var status: String?,

    @Column(name = "injury_status")
    var injuryStatus: String?,

    var age: Int?,

    @Column(name = "years_exp")
    var yearsExp: Int?,

    @Column(precision = 8, scale = 2)
    var adp: BigDecimal?,

    @Column(name = "updated_at")
    var updatedAt: Instant = Instant.now(),
)
