package com.praharsh.matchcentre.network

import com.praharsh.matchcentre.model.MatchFeed
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.http.ContentType

fun interface MatchApi {
    suspend fun fetchMatches(): MatchFeed
}

class KtorMatchApi(
    private val client: HttpClient,
    baseUrl: String
) : MatchApi {
    private val matchesUrl = "${baseUrl.trimEnd('/')}/v1/matches"

    override suspend fun fetchMatches(): MatchFeed {
        return client.get(matchesUrl) {
            accept(ContentType.Application.Json)
        }.body()
    }
}
