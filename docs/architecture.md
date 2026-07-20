# Architecture and failure handling

## Boundaries

### Shared Kotlin Multiplatform module

The `shared` module contains platform-neutral football models, the Ktor API boundary, repository rules, cache interface, and feed filters. It is compiled for Android and JVM. Keeping these rules in common code lets tests exercise the same normalization and fallback logic that the Android UI consumes.

### Android application module

The `app` module owns Android-specific behavior:

- OkHttp as Ktor's engine
- network timeout and retry-on-connection-failure configuration
- app-private JSON cache files
- fixture data for an API-key-free debug run
- ViewModel polling and Compose rendering

## Refresh sequence

```text
ViewModel starts
    -> load cached snapshot if present
    -> request refresh
        -> repository acquires refresh mutex
        -> API returns a feed
        -> repository validates, de-duplicates, and orders matches
        -> repository writes one cache snapshot
        -> StateFlow emits fresh content
    -> wait 30 seconds while the ViewModel remains active
```

Manual refresh and timed polling call the same repository method. The `Mutex` prevents overlapping requests from racing to write the cache or publishing an older response over a newer one.

## Failure sequence

```text
API request fails
    -> rethrow CancellationException
    -> otherwise read the last cache snapshot
        -> cache exists: emit content with CACHE source and age
        -> no cache: emit an actionable error state
```

Cancellation is handled separately so leaving the screen or clearing the ViewModel stops work promptly. A cancellation is never presented as an offline-network error.

## Feed consistency rules

Before publishing a response, the repository:

1. removes entries with blank IDs, competition names, or team identities;
2. rejects matches in which the home and away team have the same ID;
3. groups entries by match ID;
4. selects the candidate with the most advanced status, minute, and event count;
5. orders live and half-time matches first, then scheduled, finished, and postponed matches.

These rules are deterministic and covered by shared tests.

## Deliberate scope limits

The project does not model authentication, video, notifications, betting, or a production score provider. Those concerns would change the privacy, backend, and operations requirements and are outside this repository's evidence goal.
