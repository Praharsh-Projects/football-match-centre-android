package com.praharsh.matchcentre.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.praharsh.matchcentre.data.AppContainer
import com.praharsh.matchcentre.model.FootballMatch
import com.praharsh.matchcentre.repository.FeedSource
import com.praharsh.matchcentre.repository.MatchFeedState
import com.praharsh.matchcentre.repository.MatchRepository
import com.praharsh.matchcentre.presentation.MatchFilter
import com.praharsh.matchcentre.presentation.filterMatches
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MatchCentreUiState(
    val matches: List<FootballMatch> = emptyList(),
    val selectedFilter: MatchFilter = MatchFilter.ALL,
    val followedTeamIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val notice: String? = null,
    val error: String? = null,
    val feedLabel: String = "Loading match feed",
    val dataModeLabel: String = "",
    val generatedAtEpochSeconds: Long? = null
)

class MatchCentreViewModel(
    private val repository: MatchRepository,
    private val dataModeLabel: String,
    private val pollingIntervalMillis: Long = 30_000L
) : ViewModel() {
    private val selectedFilter = MutableStateFlow(MatchFilter.ALL)
    private val followedTeamIds = MutableStateFlow<Set<String>>(emptySet())

    val uiState: StateFlow<MatchCentreUiState> = combine(
        repository.state,
        selectedFilter,
        followedTeamIds
    ) { feedState, filter, followed ->
        feedState.toUiState(filter, followed)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MatchCentreUiState(dataModeLabel = dataModeLabel)
    )

    init {
        viewModelScope.launch {
            repository.loadCachedFeed()
            while (isActive) {
                repository.refresh()
                delay(pollingIntervalMillis)
            }
        }
    }

    fun refresh() {
        viewModelScope.launch { repository.refresh() }
    }

    fun selectFilter(filter: MatchFilter) {
        selectedFilter.value = filter
    }

    fun toggleFollowing(teamId: String) {
        followedTeamIds.value = followedTeamIds.value.toMutableSet().apply {
            if (!add(teamId)) {
                remove(teamId)
            }
        }
    }

    private fun MatchFeedState.toUiState(
        filter: MatchFilter,
        followed: Set<String>
    ): MatchCentreUiState {
        return when (this) {
            is MatchFeedState.Loading -> MatchCentreUiState(
                matches = filterMatches(previousMatches, filter, followed),
                selectedFilter = filter,
                followedTeamIds = followed,
                isLoading = true,
                notice = if (previousMatches.isEmpty()) null else "Refreshing match data...",
                feedLabel = "Refreshing",
                dataModeLabel = dataModeLabel
            )

            is MatchFeedState.Content -> MatchCentreUiState(
                matches = filterMatches(matches, filter, followed),
                selectedFilter = filter,
                followedTeamIds = followed,
                isLoading = false,
                notice = notice,
                feedLabel = when (source) {
                    FeedSource.REMOTE -> "Feed up to date"
                    FeedSource.CACHE -> "Saved data${cacheAgeSeconds?.let { " - ${it}s old" } ?: ""}"
                },
                dataModeLabel = dataModeLabel,
                generatedAtEpochSeconds = generatedAtEpochSeconds
            )

            is MatchFeedState.Failed -> MatchCentreUiState(
                matches = filterMatches(previousMatches, filter, followed),
                selectedFilter = filter,
                followedTeamIds = followed,
                isLoading = false,
                error = message,
                feedLabel = "Feed unavailable",
                dataModeLabel = dataModeLabel
            )
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(MatchCentreViewModel::class.java))
                    return MatchCentreViewModel(
                        repository = container.repository,
                        dataModeLabel = container.dataModeLabel
                    ) as T
                }
            }
        }
    }
}
