# Renalink — Native Android Media Link Analyzer & Download Manager

**Application ID:** `com.renalink.app`  
**Minimum Android:** Android 8.0 (API 26)  
**Target SDK:** API 36  
**Stack:** Kotlin, Jetpack Compose (Material 3), MVVM, Room, DataStore, WorkManager, Retrofit, OkHttp, Moshi, Coil.

## 1. Setup & Secrets Configuration

1. Open the **Secrets panel in AI Studio** (or local `.env` based on `.env.example`) and add:
   - `YOUTUBE_API_KEY` — YouTube Data API v3 key (used exclusively for reading official public video metadata such as title, channel, duration, resolution, and full description).
   - Never hardcode secrets in Kotlin files or commit `.env`.
2. Build Debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. Build Release APK:
   ```bash
   ./gradlew :app:assembleRelease
   ```
4. Run Unit & Robolectric Tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

## 2. Official APIs & Storage Used

- **YouTube Data API v3** (`https://www.googleapis.com/youtube/v3/videos`) + **YouTube oEmbed** fallback (`https://www.youtube.com/oembed`) for video metadata & description copying.
- **TikTok Official oEmbed** (`https://www.tiktok.com/oembed`) for caption, creator, and thumbnail preview.
- **X Publish oEmbed** (`https://publish.twitter.com/oembed`) for tweet text, hashtags, and author metadata.
- **Public HTTPS OpenGraph & HTTP HEAD/Range Inspection** for accessible media streams and multi-photo URLs.
- **Android WorkManager + OkHttp** for queued background downloads with HTTP `Range` pause/resume.
- **Android MediaExtractor / MediaMuxer** for native local audio track extraction (`.m4a`) from downloaded video files.
- **Android MediaStore & FileProvider** for categorized storage under `Movies/Renalink`, `Music/Renalink`, and `Pictures/Renalink` (or App Private Folder).
- **Android DataStore Preferences** for persistent Theme Mode (Light / Dark / System Default), Language (Indonesian / English), Download Location, Clipboard, and Notification preferences.
- **Room Database** for download queue, categorized saved library, and link activity history.

## 3. Feature Support Matrix

### Working Features
- Automatic platform detection (`TikTok`, `YouTube`, `Instagram`, `X`, `Terabox`, `Direct HTTPS`).
- Strict HTTPS URL validation (blocks cleartext `http://`, `javascript:`, `file:`, and private/local IPs).
- Manual Paste button (no background clipboard reading) + Android `ACTION_SEND` Share Sheet integration.
- Rich media metadata preview (title, creator, thumbnail, duration, resolution) and one-tap **Copy Description** preserving newlines & `#hashtags`.
- Real queued WorkManager downloads for accessible HTTPS video, audio, and single/multi-photo streams with real-time progress, Pause/Resume (`Range`), Cancel, Retry, and notifications.
- Native audio track extraction from downloaded videos.
- Strict platform × media-type categorization, Grid/List view toggle, search, in-app Play modal, Share, Open File, and safe Delete (entry-only vs physical file deletion).
- Full History log with re-inspect and non-destructive Clear History.
- Persistent Light / Dark / System Default theme, Bilingual ID/EN UI, Storage stats, and Cache cleanup.

### Platform Restrictions (Honest Policy Compliance)
- **YouTube:** YouTube Data API v3 does not authorize raw video/audio stream extraction. Renalink provides rich metadata, full description copy, and **Open on Official Platform**.
- **TikTok & X (Twitter):** Official public oEmbed APIs provide metadata/captions/thumbnails only without raw stream URLs. Direct downloads work only when a direct accessible HTTPS media URL is provided.
- **Instagram & Terabox:** Login-protected or session-verified posts cannot be bypassed; Renalink reads public OpenGraph metadata when exposed and otherwise offers **Open on Official Platform**.
