package com.fantasyhelper.player

import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "player_projections")
class PlayerProjection(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    val player: Player,

    @Column(nullable = false)
    val season: Int,

    val week: Int?,

    @Column(name = "projected_points", precision = 8, scale = 2)
    var projectedPoints: BigDecimal?,

    @Column(nullable = false)
    val source: String,

    @Column(name = "created_at")
    val createdAt: Instant = Instant.now(),
)
