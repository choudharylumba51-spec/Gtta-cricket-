# Gatta Cricket — Backend

Cloudflare Workers + Cloudflare KV backend. This is a separate project from DKS Handloom. No Firebase and no payment integration.

## Cloud resources
- Worker: `gatta-cricket-api`
- Public base URL: https://gatta-cricket-api.choudharylumba51.workers.dev
- KV binding: `GATTA_CRICKET_DATA`
- KV namespace ID: `bb3d796069ac4fde9c98801115c1ea16`

## API
- `GET /api/health` — service status
- `GET /api/config` — game rules/config (exam-pad board replaces bat)
- `POST /api/auth/guest` — create guest player; JSON: `{"name":"Player"}`
- `GET /api/player/profile` — current profile (auth required)
- `PUT /api/player/profile` — update name (auth required)
- `POST /api/matches` — save match score (auth required)
- `GET /api/matches` — recent match history (auth required)
- `GET /api/player/stats` — player statistics (auth required)
- `GET /api/leaderboard` — public leaderboard

Authenticated requests send `x-player-id` and `x-player-key` headers returned by guest registration. Store the player key securely on the client; never publish it.

## Storage model
KV keys: `player:<id>`, `auth:<id>`, `matches:<id>`, and `leaderboard:all`.
The API currently provides guest profiles, match history, aggregate stats, and a basic leaderboard. KV is eventually consistent and does not provide relational transactions; before adding competitive multiplayer or prize/anti-cheat features, move match-critical state to a transactional database or Durable Objects.

## Local development
Install Wrangler, then run `npx wrangler dev`. Configure the KV namespace binding in `wrangler.toml`.
