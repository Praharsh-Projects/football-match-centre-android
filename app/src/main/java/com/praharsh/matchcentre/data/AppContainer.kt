package com.praharsh.matchcentre.data

import android.content.Context
import com.praharsh.matchcentre.BuildConfig
import com.praharsh.matchcentre.network.KtorMatchApi
import com.praharsh.matchcentre.network.MatchApi
import com.praharsh.matchcentre.repository.EpochClock
import com.praharsh.matchcentre.repository.MatchRepository
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    private val httpClient: HttpClient = createHttpClient()
    private val api: MatchApi = if (BuildConfig.USE_FIXTURE_FEED) {
        FixtureMatchApi()
    } else {
        KtorMatchApi(httpClient, BuildConfig.MATCH_API_BASE_URL)
    }

    val dataModeLabel: String = if (BuildConfig.USE_FIXTURE_FEED) {
        "Local fixture feed"
    } else {
        "Remote match API"
    }

    val repository = MatchRepository(
        api = api,
        cache = FileMatchCache(context),
        clock = EpochClock(System::currentTimeMillis)
    )

    private fun createHttpClient(): HttpClient {
        return HttpClient(OkHttp) {
            expectSuccess = true
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                    }
                )
            }
            install(HttpTimeout) {
                connectTimeoutMillis = 5_000
                requestTimeoutMillis = 10_000
                socketTimeoutMillis = 10_000
            }
            engine {
                config {
                    retryOnConnectionFailure(true)
                    connectTimeout(5, TimeUnit.SECONDS)
                    readTimeout(10, TimeUnit.SECONDS)
                }
            }
        }
    }
}
