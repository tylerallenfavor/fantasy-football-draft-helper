package com.fantasyhelper.league

import com.fantasyhelper.player.Player
import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "draft_picks")
class DraftPick(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "draft_id", nullable = false)
    val draft: Draft,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id")
    val player: Player?,

    @Column(name = "sleeper_player_id")
    val sleeperPlayerId: String?,

    @Column(name = "pick_number", nullable = false)
    val pickNumber: Int,

    @Column(nullable = false)
    val round: Int,

    @Column(name = "roster_slot")
    val rosterSlot: Int?,

    @Column(name = "picked_by")
    val pickedBy: String?,

    @Column(name = "picked_at", nullable = false)
    val pickedAt: Instant = Instant.now(),
)
