package com.fantasyhelper.league

import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "leagues")
class League(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,

    @Column(nullable = false)
    val platform: String,

    @Column(name = "external_id", nullable = false)
    val externalId: String,

    @Column(nullable = false)
    var name: String,

    @Column(name = "scoring_format", nullable = false)
    var scoringFormat: String,

    // JSON array of position strings, e.g. ["QB","RB","WR","TE","FLEX","BN"]
    @Column(name = "roster_positions", columnDefinition = "jsonb", nullable = false)
    var rosterPositions: String = "[]",

    // Raw Sleeper scoring_settings map serialised to JSON
    @Column(name = "scoring_settings", columnDefinition = "jsonb")
    var scoringSettings: String? = null,

    @Column(name = "team_count", nullable = false)
    var teamCount: Int,

    @Column(nullable = false)
    val season: Int,
)
