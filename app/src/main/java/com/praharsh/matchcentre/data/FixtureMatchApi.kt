package com.praharsh.matchcentre.data

import com.praharsh.matchcentre.model.FootballMatch
import com.praharsh.matchcentre.model.MatchEvent
import com.praharsh.matchcentre.model.MatchFeed
import com.praharsh.matchcentre.model.MatchStatus
import com.praharsh.matchcentre.model.Score
import com.praharsh.matchcentre.model.Team
import com.praharsh.matchcentre.network.MatchApi
import kotlinx.coroutines.delay

class FixtureMatchApi(
    private val nowEpochSeconds: () -> Long = { System.currentTimeMillis() / 1_000L }
) : MatchApi {
    override suspend fun fetchMatches(): MatchFeed {
        delay(250)
        val now = nowEpochSeconds()

        return MatchFeed(
            generatedAtEpochSeconds = now,
            matches = listOf(
                FootballMatch(
                    id = "nordic-101",
                    competition = "Nordic League",
                    kickoffEpochSeconds = now - 3_900,
                    status = MatchStatus.LIVE,
                    minute = 67,
                    homeTeam = Team("northport", "Northport FC", "NOR"),
                    awayTeam = Team("harbour", "Harbour Athletic", "HAR"),
                    score = Score(2, 1),
                    events = listOf(
                        MatchEvent("e-1", 18, "GOAL", "northport", "E. Holm"),
                        MatchEvent("e-2", 49, "GOAL", "harbour", "L. Berg"),
                        MatchEvent("e-3", 63, "GOAL", "northport", "A. Lind")
                    )
                ),
                FootballMatch(
                    id = "nordic-102",
                    competition = "Nordic League",
                    kickoffEpochSeconds = now - 2_700,
                    status = MatchStatus.HALF_TIME,
                    minute = 45,
                    homeTeam = Team("stockholm", "Stockholm United", "STU"),
                    awayTeam = Team("malmo", "Malmo Harbour", "MAL"),
                    score = Score(0, 0)
                ),
                FootballMatch(
                    id = "womens-201",
                    competition = "Scandinavian Women's Cup",
                    kickoffEpochSeconds = now + 2_400,
                    status = MatchStatus.SCHEDULED,
                    homeTeam = Team("gothenburg-w", "Gothenburg Athletic", "GOT"),
                    awayTeam = Team("uppsala-w", "Uppsala City", "UPP")
                ),
                FootballMatch(
                    id = "nordic-103",
                    competition = "Nordic League",
                    kickoffEpochSeconds = now + 6_000,
                    status = MatchStatus.SCHEDULED,
                    homeTeam = Team("lund", "Lund FC", "LUN"),
                    awayTeam = Team("northport", "Northport FC", "NOR")
                ),
                FootballMatch(
                    id = "youth-301",
                    competition = "Nordic U21",
                    kickoffEpochSeconds = now - 8_000,
                    status = MatchStatus.FINISHED,
                    homeTeam = Team("orebro-u21", "Orebro U21", "ORE"),
                    awayTeam = Team("vaxjo-u21", "Vaxjo U21", "VAX"),
                    score = Score(1, 3)
                )
            )
        )
    }
}
