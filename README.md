# ⚡ FPS Booster — Android App (Kotlin)

A no-root Android app that boosts game FPS using legitimate Android APIs.

## What It Does

| Optimization | Method | Benefit |
|---|---|---|
| Kill Background Apps | `ActivityManager.killBackgroundProcesses()` | Frees CPU & RAM |
| WiFi High-Perf Lock | `WifiManager.WIFI_MODE_FULL_HIGH_PERF` | Lower ping in online games |
| OLED Brightness Tune | `WindowManager.LayoutParams.screenBrightness` | Reduces GPU display load |
| Immersive Fullscreen | `View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY` | Removes UI rendering overhead |
| JVM GC Hint | `System.gc()` + `Runtime.gc()` | Frees heap memory before gaming |
| Keep Screen Awake | `FLAG_KEEP_SCREEN_ON` | Prevents throttling from sleep |

## How to Build

### Requirements
- Android Studio Hedgehog (2023.1) or newer
- JDK 8+
- Android SDK API 23–34

### Steps

1. Open **Android Studio**
2. Click **File → Open** and select the `FpsBooster` folder
3. Wait for Gradle sync to finish
4. Plug in your Android phone (enable USB debugging in Developer Options)
5. Click the **▶ Run** button

### Enable USB Debugging
1. Go to **Settings → About Phone**
2. Tap **Build Number** 7 times to unlock Developer Options
3. Go to **Settings → Developer Options**
4. Enable **USB Debugging**

## Permissions Used
- `KILL_BACKGROUND_PROCESSES` — required to clear background apps
- `ACCESS_WIFI_STATE` + `CHANGE_WIFI_STATE` — for WiFi high-performance lock
- `WAKE_LOCK` — to keep screen on

## No Root Required ✅
All optimizations use public Android APIs. No root, no ADB, no special permissions beyond what's declared in the manifest.

## Tips for Best Results
1. Run FPS Booster **before** launching your game
2. Enable all 6 optimizations for maximum effect
3. Close FPS Booster after boosting — it has done its job
4. Re-run before each gaming session
