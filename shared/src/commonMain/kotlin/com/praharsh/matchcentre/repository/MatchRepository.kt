package com.praharsh.matchcentre.repository

import com.praharsh.matchcentre.model.CachedMatchFeed
import com.praharsh.matchcentre.model.FootballMatch
import com.praharsh.matchcentre.model.MatchFeed
import com.praharsh.matchcentre.model.MatchStatus
import com.praharsh.matchcentre.network.MatchApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface MatchCache {
    suspend fun read(): CachedMatchFeed?
    suspend fun write(feed: CachedMatchFeed)
}

fun interface EpochClock {
    fun nowEpochMillis(): Long
}

enum class FeedSource {
    REMOTE,
    CACHE
}

sealed interface MatchFeedState {
    data class Loading(val previousMatches: List<FootballMatch> = emptyList()) : MatchFeedState

    data class Content(
        val matches: List<FootballMatch>,
        val source: FeedSource,
        val generatedAtEpochSeconds: Long,
        val cacheAgeSeconds: Long? = null,
        val notice: String? = null
    ) : MatchFeedState

    data class Failed(
        val message: String,
        val previousMatches: List<FootballMatch> = emptyList()
    ) : MatchFeedState
}

class MatchRepository(
    private val api: MatchApi,
    private val cache: MatchCache,
    private val clock: EpochClock
) {
    private val refreshMutex = Mutex()
    private val mutableState = MutableStateFlow<MatchFeedState>(MatchFeedState.Loading())

    val state: StateFlow<MatchFeedState> = mutableState.asStateFlow()

    suspend fun loadCachedFeed() {
        val cached = cache.read() ?: return
        mutableState.value = cached.toContent(
            notice = "Showing saved match data while the live feed refreshes."
        )
    }

    suspend fun refresh() = refreshMutex.withLock {
        val previous = currentMatches()
        mutableState.value = MatchFeedState.Loading(previous)

        try {
            val normalized = normalize(api.fetchMatches())
            val savedAt = clock.nowEpochMillis()
            cache.write(CachedMatchFeed(normalized, savedAt))
            mutableState.value = MatchFeedState.Content(
                matches = normalized.matches,
                source = FeedSource.REMOTE,
                generatedAtEpochSeconds = normalized.generatedAtEpochSeconds
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            val cached = cache.read()
            mutableState.value = if (cached != null) {
                cached.toContent(
                    notice = "Live refresh failed. Showing the most recent saved match data."
                )
            } else {
                MatchFeedState.Failed(
                    message = "Match data is unavailable. Check the connection and retry.",
                    previousMatches = previous
                )
            }
        }
    }

    private fun currentMatches(): List<FootballMatch> {
        return when (val current = mutableState.value) {
            is MatchFeedState.Content -> current.matches
            is MatchFeedState.Failed -> current.previousMatches
            is MatchFeedState.Loading -> current.previousMatches
        }
    }

    private fun CachedMatchFeed.toContent(notice: String): MatchFeedState.Content {
        val ageSeconds = ((clock.nowEpochMillis() - savedAtEpochMillis).coerceAtLeast(0L)) / 1_000L
        return MatchFeedState.Content(
            matches = normalize(feed).matches,
            source = FeedSource.CACHE,
            generatedAtEpochSeconds = feed.generatedAtEpochSeconds,
            cacheAgeSeconds = ageSeconds,
            notice = notice
        )
    }

    internal fun normalize(feed: MatchFeed): MatchFeed {
        val validMatches = feed.matches.filter(::isValid)
        val deduplicated = validMatches
            .groupBy(FootballMatch::id)
            .mapNotNull { (_, candidates) ->
                candidates.maxWithOrNull(
                    compareBy<FootballMatch> { statusPriority(it.status) }
                        .thenBy { it.minute ?: -1 }
                        .thenBy { it.events.size }
                )
            }
            .sortedWith(
                compareBy<FootballMatch> { displayGroup(it.status) }
                    .thenBy { it.kickoffEpochSeconds }
                    .thenBy { it.id }
            )

        return feed.copy(matches = deduplicated)
    }

    private fun isValid(match: FootballMatch): Boolean {
        return match.id.isNotBlank() &&
            match.competition.isNotBlank() &&
            match.homeTeam.id.isNotBlank() &&
            match.awayTeam.id.isNotBlank() &&
            match.homeTeam.id != match.awayTeam.id &&
            match.homeTeam.name.isNotBlank() &&
            match.awayTeam.name.isNotBlank()
    }

    private fun statusPriority(status: MatchStatus): Int = when (status) {
        MatchStatus.LIVE -> 5
        MatchStatus.HALF_TIME -> 4
        MatchStatus.FINISHED -> 3
        MatchStatus.SCHEDULED -> 2
        MatchStatus.POSTPONED -> 1
    }

    private fun displayGroup(status: MatchStatus): Int = when (status) {
        MatchStatus.LIVE, MatchStatus.HALF_TIME -> 0
        MatchStatus.SCHEDULED -> 1
        MatchStatus.FINISHED -> 2
        MatchStatus.POSTPONED -> 3
    }
}
