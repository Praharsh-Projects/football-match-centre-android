package com.praharsh.matchcentre

import com.praharsh.matchcentre.model.CachedMatchFeed
import com.praharsh.matchcentre.model.MatchEvent
import com.praharsh.matchcentre.model.MatchStatus
import com.praharsh.matchcentre.model.Score
import com.praharsh.matchcentre.network.MatchApi
import com.praharsh.matchcentre.repository.EpochClock
import com.praharsh.matchcentre.repository.FeedSource
import com.praharsh.matchcentre.repository.MatchCache
import com.praharsh.matchcentre.repository.MatchFeedState
import com.praharsh.matchcentre.repository.MatchRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MatchRepositoryTest {

    @Test
    fun remoteRefreshNormalizesFeedAndWritesCache() = runTest {
        val cache = FakeCache()
        val live = match(
            id = "match-1",
            status = MatchStatus.LIVE,
            minute = 74,
            score = Score(2, 1),
            events = listOf(MatchEvent("goal-1", 74, "GOAL", "northport", "Goal"))
        )
        val invalid = match(id = "").copy(competition = "")
        val api = MatchApi { feed(match(id = "match-1"), live, invalid) }
        val repository = MatchRepository(api, cache, EpochClock { 20_000L })

        repository.refresh()

        val state = assertIs<MatchFeedState.Content>(repository.state.value)
        assertEquals(FeedSource.REMOTE, state.source)
        assertEquals(listOf(live), state.matches)
        assertEquals(20_000L, cache.value?.savedAtEpochMillis)
    }

    @Test
    fun liveMatchesSortAheadOfScheduledAndFinishedMatches() = runTest {
        val scheduled = match(id = "scheduled", kickoff = 100L)
        val finished = match(id = "finished", status = MatchStatus.FINISHED, kickoff = 50L)
        val live = match(id = "live", status = MatchStatus.LIVE, kickoff = 200L, minute = 11)
        val repository = MatchRepository(
            api = MatchApi { feed(scheduled, finished, live) },
            cache = FakeCache(),
            clock = EpochClock { 0L }
        )

        repository.refresh()

        val state = assertIs<MatchFeedState.Content>(repository.state.value)
        assertEquals(listOf("live", "scheduled", "finished"), state.matches.map { it.id })
    }

    @Test
    fun failedRefreshFallsBackToSavedFeedAndReportsAge() = runTest {
        val cached = CachedMatchFeed(
            feed = feed(match(id = "cached")),
            savedAtEpochMillis = 10_000L
        )
        val repository = MatchRepository(
            api = MatchApi { error("network down") },
            cache = FakeCache(cached),
            clock = EpochClock { 17_500L }
        )

        repository.refresh()

        val state = assertIs<MatchFeedState.Content>(repository.state.value)
        assertEquals(FeedSource.CACHE, state.source)
        assertEquals(7L, state.cacheAgeSeconds)
        assertTrue(state.notice?.contains("Live refresh failed") == true)
    }

    @Test
    fun failedRefreshWithoutCacheProducesActionableError() = runTest {
        val repository = MatchRepository(
            api = MatchApi { error("network down") },
            cache = FakeCache(),
            clock = EpochClock { 0L }
        )

        repository.refresh()

        val state = assertIs<MatchFeedState.Failed>(repository.state.value)
        assertEquals("Match data is unavailable. Check the connection and retry.", state.message)
        assertTrue(state.previousMatches.isEmpty())
    }

    @Test
    fun cachedFeedCanRenderBeforeNetworkRefresh() = runTest {
        val cached = CachedMatchFeed(feed(match(id = "cached")), savedAtEpochMillis = 4_000L)
        val repository = MatchRepository(
            api = MatchApi { feed() },
            cache = FakeCache(cached),
            clock = EpochClock { 4_500L }
        )

        repository.loadCachedFeed()

        val state = assertIs<MatchFeedState.Content>(repository.state.value)
        assertEquals(FeedSource.CACHE, state.source)
        assertEquals(0L, state.cacheAgeSeconds)
        assertEquals("cached", state.matches.single().id)
    }

    @Test
    fun cancellationIsNeverConvertedToOfflineContent() = runTest {
        val cache = FakeCache(CachedMatchFeed(feed(match()), 0L))
        val repository = MatchRepository(
            api = MatchApi { throw CancellationException("cancel polling") },
            cache = cache,
            clock = EpochClock { 0L }
        )

        assertFailsWith<CancellationException> { repository.refresh() }
        assertIs<MatchFeedState.Loading>(repository.state.value)
        assertNull(cache.lastWrite)
    }

    private class FakeCache(initial: CachedMatchFeed? = null) : MatchCache {
        var value: CachedMatchFeed? = initial
        var lastWrite: CachedMatchFeed? = null

        override suspend fun read(): CachedMatchFeed? = value

        override suspend fun write(feed: CachedMatchFeed) {
            lastWrite = feed
            value = feed
        }
    }
}
