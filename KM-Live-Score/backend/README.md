# KM Cricket live sync backend

Cloudflare Worker: `km-cricket-sync`

Public endpoint: https://km-cricket-sync.choudharylumba51.workers.dev

Storage: dedicated D1 database `km-cricket-live-sync` (binding `DB`). This is separate from the `km chat db` database and other app databases.

## API
- `GET /health` — health check
- `POST /api/rooms` with `{"state":{...}}` — creates a room; returns a six-digit code and controller token
- `GET /api/rooms/{code}` — reads the latest scoreboard state
- `PUT /api/rooms/{code}` with header `X-Controller-Token` and body `{"state":{...}}` — updates the state; requires the controller token

The Android controller creates the room and retains the token locally. The display app only needs the six-digit code.
