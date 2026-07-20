package com.praharsh.matchcentre.presentation

import com.praharsh.matchcentre.model.FootballMatch
import com.praharsh.matchcentre.model.MatchStatus
import com.praharsh.matchcentre.model.isLive

enum class MatchFilter {
    ALL,
    LIVE,
    UPCOMING,
    FINISHED,
    FOLLOWING
}

fun filterMatches(
    matches: List<FootballMatch>,
    filter: MatchFilter,
    followedTeamIds: Set<String>
): List<FootballMatch> {
    return matches.filter { match ->
        when (filter) {
            MatchFilter.ALL -> true
            MatchFilter.LIVE -> match.isLive()
            MatchFilter.UPCOMING -> match.status == MatchStatus.SCHEDULED
            MatchFilter.FINISHED -> match.status == MatchStatus.FINISHED
            MatchFilter.FOLLOWING -> {
                match.homeTeam.id in followedTeamIds || match.awayTeam.id in followedTeamIds
            }
        }
    }
}
