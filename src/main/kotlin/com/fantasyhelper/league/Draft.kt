package com.fantasyhelper.league

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "drafts")
class Draft(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "league_id", nullable = false)
    val league: League,

    @Column(name = "external_draft_id", nullable = false)
    val externalDraftId: String,

    @Column(nullable = false)
    var status: String,

    // JSON object mapping pick-slot → user_id, e.g. {"1":"user_abc","2":"user_xyz"}
    @Column(name = "draft_order", columnDefinition = "jsonb")
    var draftOrder: String? = null,

    // Misc draft settings from Sleeper, stored as raw JSON
    @Column(columnDefinition = "jsonb")
    var settings: String? = null,

    @Column(name = "started_at")
    var startedAt: Instant? = null,
)
