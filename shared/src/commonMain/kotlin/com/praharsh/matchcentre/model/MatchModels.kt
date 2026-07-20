package com.praharsh.matchcentre.model

import kotlinx.serialization.Serializable

@Serializable
enum class MatchStatus {
    SCHEDULED,
    LIVE,
    HALF_TIME,
    FINISHED,
    POSTPONED
}

@Serializable
data class Team(
    val id: String,
    val name: String,
    val shortName: String
)

@Serializable
data class Score(
    val home: Int,
    val away: Int
)

@Serializable
data class MatchEvent(
    val id: String,
    val minute: Int,
    val type: String,
    val teamId: String,
    val label: String
)

@Serializable
data class FootballMatch(
    val id: String,
    val competition: String,
    val kickoffEpochSeconds: Long,
    val status: MatchStatus,
    val minute: Int? = null,
    val homeTeam: Team,
    val awayTeam: Team,
    val score: Score? = null,
    val events: List<MatchEvent> = emptyList()
)

@Serializable
data class MatchFeed(
    val generatedAtEpochSeconds: Long,
    val matches: List<FootballMatch>
)

@Serializable
data class CachedMatchFeed(
    val feed: MatchFeed,
    val savedAtEpochMillis: Long
)

fun FootballMatch.isLive(): Boolean = status == MatchStatus.LIVE || status == MatchStatus.HALF_TIME
