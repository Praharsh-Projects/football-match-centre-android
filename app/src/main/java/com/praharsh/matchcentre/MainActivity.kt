package com.praharsh.matchcentre

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.praharsh.matchcentre.ui.MatchCentreApp
import com.praharsh.matchcentre.ui.MatchCentreTheme
import com.praharsh.matchcentre.ui.MatchCentreViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as MatchCentreApplication).container

        setContent {
            MatchCentreTheme {
                val matchCentreViewModel: MatchCentreViewModel = viewModel(
                    factory = MatchCentreViewModel.factory(container)
                )
                MatchCentreApp(matchCentreViewModel)
            }
        }
    }
}
