# KM Cricket Live Score + Controller

Two separate Android apps:
- **Display**: install on the streaming phone and enter the pairing code.
- **Controller**: create a match, share its 6-digit code, then control runs, wickets, extras and players.

## APK builds
GitHub Actions builds both debug APKs on every push touching this folder, or manually from **Actions → Build KM Cricket APKs → Run workflow**. Download the two APK artifacts from the completed run.

## Important backend status
Both apps currently point to `https://km-cricket-sync.choudharylumba51.workers.dev`. The pairing/sync API must be deployed there before two phones can sync. APK build success alone does not mean live sync is operational. No Firebase is used.

## Install
Download each APK artifact on its target Android phone, allow installation from that source, and install. Controller creates a room; enter its code on Display.
