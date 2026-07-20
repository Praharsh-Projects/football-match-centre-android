package com.praharsh.matchcentre.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import com.praharsh.matchcentre.model.FootballMatch
import com.praharsh.matchcentre.model.MatchStatus
import com.praharsh.matchcentre.model.Score
import com.praharsh.matchcentre.model.Team
import org.junit.Rule
import org.junit.Test

class MatchCentreScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun liveMatchAndRefreshActionAreVisible() {
        val liveMatch = FootballMatch(
            id = "match-1",
            competition = "Nordic League",
            kickoffEpochSeconds = 1_753_100_000L,
            status = MatchStatus.LIVE,
            minute = 67,
            homeTeam = Team("northport", "Northport FC", "NOR"),
            awayTeam = Team("harbour", "Harbour Athletic", "HAR"),
            score = Score(2, 1)
        )

        composeRule.setContent {
            MatchCentreTheme(darkTheme = false) {
                MatchCentreScreen(
                    uiState = MatchCentreUiState(
                        matches = listOf(liveMatch),
                        isLoading = false,
                        feedLabel = "Feed up to date",
                        dataModeLabel = "Local fixture feed"
                    ),
                    onRefresh = {},
                    onFilterSelected = {},
                    onToggleFollowing = {}
                )
            }
        }

        composeRule.onNodeWithText("Northport FC").assertIsDisplayed()
        composeRule.onNodeWithText("67' LIVE").assertIsDisplayed()
        composeRule.onNodeWithTag("refresh_button").assertIsDisplayed()
        composeRule.onNode(hasTestTag("match_feed")).assertIsDisplayed()
    }
}
