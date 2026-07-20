package com.praharsh.matchcentre

import com.praharsh.matchcentre.model.MatchStatus
import com.praharsh.matchcentre.presentation.MatchFilter
import com.praharsh.matchcentre.presentation.filterMatches
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MatchFilterTest {
    private val matches = listOf(
        match(id = "live", status = MatchStatus.LIVE),
        match(id = "half", status = MatchStatus.HALF_TIME),
        match(id = "upcoming", status = MatchStatus.SCHEDULED),
        match(id = "finished", status = MatchStatus.FINISHED)
    )

    @Test
    fun liveFilterIncludesLiveAndHalfTimeMatches() {
        val result = filterMatches(matches, MatchFilter.LIVE, emptySet())
        assertEquals(listOf("live", "half"), result.map { it.id })
    }

    @Test
    fun upcomingAndFinishedFiltersKeepTheirOwnStates() {
        val upcoming = filterMatches(matches, MatchFilter.UPCOMING, emptySet())
        val finished = filterMatches(matches, MatchFilter.FINISHED, emptySet())
        assertEquals(listOf("upcoming"), upcoming.map { it.id })
        assertEquals(listOf("finished"), finished.map { it.id })
    }

    @Test
    fun followingFilterMatchesEitherTeam() {
        val followed = filterMatches(matches, MatchFilter.FOLLOWING, setOf("harbour"))
        assertEquals(matches, followed)
        assertTrue(filterMatches(matches, MatchFilter.FOLLOWING, setOf("unknown")).isEmpty())
    }

    @Test
    fun allFilterPreservesRepositoryOrdering() {
        assertEquals(matches, filterMatches(matches, MatchFilter.ALL, emptySet()))
    }
}
