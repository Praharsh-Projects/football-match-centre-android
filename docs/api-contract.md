# Match feed API contract

## Request

```http
GET /v1/matches
Accept: application/json
```

The Android client uses a 5-second connection timeout and 10-second request/socket timeouts. Ktor is configured to reject non-2xx responses, and OkHttp retries a failed connection where its own retry rules consider that safe.

## Response

```json
{
  "generatedAtEpochSeconds": 1753099900,
  "matches": [
    {
      "id": "nordic-101",
      "competition": "Nordic League",
      "kickoffEpochSeconds": 1753096000,
      "status": "LIVE",
      "minute": 67,
      "homeTeam": {
        "id": "northport",
        "name": "Northport FC",
        "shortName": "NOR"
      },
      "awayTeam": {
        "id": "harbour",
        "name": "Harbour Athletic",
        "shortName": "HAR"
      },
      "score": {
        "home": 2,
        "away": 1
      },
      "events": [
        {
          "id": "event-3",
          "minute": 63,
          "type": "GOAL",
          "teamId": "northport",
          "label": "A. Lind"
        }
      ]
    }
  ]
}
```

`status` accepts `SCHEDULED`, `LIVE`, `HALF_TIME`, `FINISHED`, or `POSTPONED`. Unknown JSON fields are ignored so the backend can add metadata without breaking older clients. Unknown enum values are not silently accepted; they fail decoding and trigger the repository's cache fallback.

## Validation after decoding

Decoding establishes the JSON shape. The repository then applies domain validation and duplicate resolution before the feed reaches UI state. This keeps transport concerns separate from product consistency rules.
