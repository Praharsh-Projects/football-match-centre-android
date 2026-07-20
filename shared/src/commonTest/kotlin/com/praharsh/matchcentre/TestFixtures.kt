package com.praharsh.matchcentre

import com.praharsh.matchcentre.model.FootballMatch
import com.praharsh.matchcentre.model.MatchEvent
import com.praharsh.matchcentre.model.MatchFeed
import com.praharsh.matchcentre.model.MatchStatus
import com.praharsh.matchcentre.model.Score
import com.praharsh.matchcentre.model.Team

internal fun match(
    id: String = "match-1",
    status: MatchStatus = MatchStatus.SCHEDULED,
    kickoff: Long = 1_753_100_000L,
    minute: Int? = null,
    score: Score? = null,
    events: List<MatchEvent> = emptyList()
): FootballMatch {
    return FootballMatch(
        id = id,
        competition = "Nordic League",
        kickoffEpochSeconds = kickoff,
        status = status,
        minute = minute,
        homeTeam = Team("northport", "Northport FC", "NOR"),
        awayTeam = Team("harbour", "Harbour Athletic", "HAR"),
        score = score,
        events = events
    )
}

internal fun feed(vararg matches: FootballMatch): MatchFeed {
    return MatchFeed(
        generatedAtEpochSeconds = 1_753_099_900L,
        matches = matches.toList()
    )
}
