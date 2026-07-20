package com.praharsh.matchcentre.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.praharsh.matchcentre.model.FootballMatch
import com.praharsh.matchcentre.model.MatchStatus
import com.praharsh.matchcentre.presentation.MatchFilter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val LightColors = lightColorScheme(
    primary = Color(0xFF146B3A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F4DF),
    onPrimaryContainer = Color(0xFF062D18),
    secondary = Color(0xFF475D4E),
    background = Color(0xFFF4F7F3),
    surface = Color.White,
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF73DA9B),
    onPrimary = Color(0xFF00391C),
    primaryContainer = Color(0xFF005229),
    background = Color(0xFF101511),
    surface = Color(0xFF171D18)
)

@Composable
fun MatchCentreTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}

@Composable
fun MatchCentreApp(viewModel: MatchCentreViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MatchCentreScreen(
        uiState = uiState,
        onRefresh = viewModel::refresh,
        onFilterSelected = viewModel::selectFilter,
        onToggleFollowing = viewModel::toggleFollowing
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchCentreScreen(
    uiState: MatchCentreUiState,
    onRefresh: () -> Unit,
    onFilterSelected: (MatchFilter) -> Unit,
    onToggleFollowing: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Match centre", fontWeight = FontWeight.Bold)
                        Text(
                            text = uiState.feedLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_button")
                    ) {
                        Text("Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            FeedContextRow(uiState)
            FilterRow(
                selected = uiState.selectedFilter,
                onSelected = onFilterSelected
            )

            when {
                uiState.error != null && uiState.matches.isEmpty() -> ErrorState(
                    message = uiState.error,
                    onRetry = onRefresh
                )

                uiState.matches.isEmpty() -> EmptyState(uiState.selectedFilter)

                else -> MatchList(
                    matches = uiState.matches,
                    followedTeamIds = uiState.followedTeamIds,
                    onToggleFollowing = onToggleFollowing
                )
            }
        }
    }
}

@Composable
private fun FeedContextRow(uiState: MatchCentreUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = uiState.dataModeLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            uiState.generatedAtEpochSeconds?.let {
                Text(
                    text = "Updated ${formatTime(it)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        uiState.notice?.let { notice ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = notice,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun FilterRow(
    selected: MatchFilter,
    onSelected: (MatchFilter) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(MatchFilter.entries, key = { it.name }) { filter ->
            FilterChip(
                selected = selected == filter,
                onClick = { onSelected(filter) },
                label = { Text(filter.displayLabel()) },
                modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun MatchList(
    matches: List<FootballMatch>,
    followedTeamIds: Set<String>,
    onToggleFollowing: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("match_feed"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(matches, key = FootballMatch::id) { match ->
            MatchCard(match, followedTeamIds, onToggleFollowing)
        }
    }
}

@Composable
private fun MatchCard(
    match: FootballMatch,
    followedTeamIds: Set<String>,
    onToggleFollowing: (String) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.competition,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MatchStatusPill(match)
            }

            TeamRow(
                name = match.homeTeam.name,
                shortName = match.homeTeam.shortName,
                score = match.score?.home,
                isFollowed = match.homeTeam.id in followedTeamIds,
                onToggleFollowing = { onToggleFollowing(match.homeTeam.id) }
            )
            TeamRow(
                name = match.awayTeam.name,
                shortName = match.awayTeam.shortName,
                score = match.score?.away,
                isFollowed = match.awayTeam.id in followedTeamIds,
                onToggleFollowing = { onToggleFollowing(match.awayTeam.id) }
            )

            match.events.lastOrNull()?.let { event ->
                Text(
                    text = "${event.minute}' ${event.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TeamRow(
    name: String,
    shortName: String,
    score: Int?,
    isFollowed: Boolean,
    onToggleFollowing: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(7.dp)
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(shortName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
        TextButton(onClick = onToggleFollowing) {
            Text(if (isFollowed) "Following" else "Follow")
        }
        score?.let {
            Text(
                text = it.toString(),
                modifier = Modifier.width(28.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MatchStatusPill(match: FootballMatch) {
    val live = match.status == MatchStatus.LIVE || match.status == MatchStatus.HALF_TIME
    val label = when (match.status) {
        MatchStatus.LIVE -> "${match.minute ?: 0}' LIVE"
        MatchStatus.HALF_TIME -> "HT"
        MatchStatus.FINISHED -> "FT"
        MatchStatus.POSTPONED -> "Postponed"
        MatchStatus.SCHEDULED -> formatKickoff(match.kickoffEpochSeconds)
    }
    val background = if (live) Color(0xFFFFE0DF) else MaterialTheme.colorScheme.surfaceVariant
    val foreground = if (live) Color(0xFF9C1C1A) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(color = background, shape = RoundedCornerShape(99.dp)) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelSmall,
            color = foreground,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EmptyState(filter: MatchFilter) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("No ${filter.displayLabel().lowercase()} matches")
            Spacer(Modifier.height(4.dp))
            Text(
                "Try another filter or refresh the feed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
            Button(onClick = onRetry) { Text("Retry") }
        }
    }
}

private fun MatchFilter.displayLabel(): String = when (this) {
    MatchFilter.ALL -> "All"
    MatchFilter.LIVE -> "Live"
    MatchFilter.UPCOMING -> "Upcoming"
    MatchFilter.FINISHED -> "Finished"
    MatchFilter.FOLLOWING -> "Following"
}

private fun formatTime(epochSeconds: Long): String {
    return DateTimeFormatter.ofPattern("HH:mm")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochSecond(epochSeconds))
}

private fun formatKickoff(epochSeconds: Long): String {
    return DateTimeFormatter.ofPattern("EEE HH:mm")
        .withZone(ZoneId.systemDefault())
        .format(Instant.ofEpochSecond(epochSeconds))
}
