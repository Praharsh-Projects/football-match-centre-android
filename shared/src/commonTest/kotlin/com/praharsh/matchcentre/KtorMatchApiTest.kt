package com.praharsh.matchcentre

import com.praharsh.matchcentre.model.MatchStatus
import com.praharsh.matchcentre.network.KtorMatchApi
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class KtorMatchApiTest {

    @Test
    fun decodesMatchFeedAndUsesExpectedEndpoint() = runTest {
        var capturedRequest: HttpRequestData? = null
        val engine = MockEngine { request ->
            capturedRequest = request
            respond(
                content = """
                    {
                      "generatedAtEpochSeconds": 1753099900,
                      "matches": [
                        {
                          "id": "match-1",
                          "competition": "Nordic League",
                          "kickoffEpochSeconds": 1753100000,
                          "status": "LIVE",
                          "minute": 67,
                          "homeTeam": {"id":"northport","name":"Northport FC","shortName":"NOR"},
                          "awayTeam": {"id":"harbour","name":"Harbour Athletic","shortName":"HAR"},
                          "score": {"home":2,"away":1},
                          "events": []
                        }
                      ]
                    }
                """.trimIndent(),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }
        val client = testClient(engine)

        val result = KtorMatchApi(client, "https://scores.example.test/").fetchMatches()

        assertEquals("/v1/matches", capturedRequest?.url?.encodedPath)
        assertEquals(1, result.matches.size)
        assertEquals(MatchStatus.LIVE, result.matches.single().status)
        assertEquals(2, result.matches.single().score?.home)
        client.close()
    }

    @Test
    fun rejectsNonSuccessfulResponses() = runTest {
        val engine = MockEngine {
            respond(
                content = "service unavailable",
                status = HttpStatusCode.ServiceUnavailable,
                headers = headersOf(HttpHeaders.ContentType, "text/plain")
            )
        }
        val client = testClient(engine)

        assertFailsWith<ServerResponseException> {
            KtorMatchApi(client, "https://scores.example.test").fetchMatches()
        }
        client.close()
    }

    private fun testClient(engine: MockEngine): HttpClient {
        return HttpClient(engine) {
            expectSuccess = true
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
    }
}
