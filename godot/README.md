# Gatta Cricket 3D — Godot prototype

This branch contains the Godot 4 3D prototype for the covered-net gatta cricket game.

## Current prototype
- Covered veranda practice-net room with roof, three front pillars, side/rear net panels, pitch and stumps.
- Behind-the-batter camera, procedural player models, rectangular gatta board, rigid-body ball, basic fielders and touch controls.
- Starter Batting, Bowling and Match mode framework, six selectable player names and jersey colours.
- Cloudflare Worker API bridge for guest profile, saved character preference, match history and leaderboard updates. The existing Worker stores data in Cloudflare KV.

## Backend and privacy
- Firebase is not used by this Godot prototype.
- No payment or billing integration is added.
- Guest identity is stored locally on the device and sent to the Cloudflare Worker over HTTPS. This is not Gmail/password authentication.
- Cloud sync requires a working internet connection and still needs end-to-end testing on an Android device.

## Build status
This is a playable mechanics prototype, not a finished realistic cricket game. Character meshes and animation are procedural placeholders, and match rules/fielding/physics need further gameplay tuning. Android APK export is handled by the Godot Android workflow; it uses the standard Godot templates and Android SDK (no custom NDK build is configured). Do not treat the older Jetpack Compose APK as this 3D game.

Open this folder with Godot 4.3+ and run Main.tscn to inspect the prototype.
