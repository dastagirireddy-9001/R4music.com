# TuneAI — AI Music Streaming Android App

TuneAI is a native Android music streaming application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Firebase Auth & Firestore**, **Firebase AI Logic (Gemini)**, and real **Android MediaPlayer** audio playback.

## Key Features
- **Google Sign-In & Profiles**: Jetpack Credential Manager Google Sign-In, user profile, avatar, Free vs. Premium plan, and Dark/Light theme persistence via DataStore.
- **Home & Discovery**: Trending Now chart, Top Artists, New Releases, Recently Played, "Because you listened to..." smart recommendations, and Daily Mix.
- **Full Audio Player**: Real audio playback with Play/Pause, Next/Previous, Seek bar, Volume slider, Shuffle, Repeat (Off/All/One), Up-Next Queue, Lyrics View, and floating Mini Player.
- **Search & Filters**: Instant search across songs, artists, albums, and languages, plus filters for Language (Telugu, Hindi, English, Tamil), Genre, Mood, and Release Year.
- **Library Management**: Liked Songs, Recently Played, Premium Offline Downloads, Followed Artists, and full Playlist CRUD + shareable playlist links.
- **Gemini AI Studio**:
  - **AI DJ**: Live curated DJ set and spoken intro for any mood.
  - **Mood Playlist Generator**: Natural-language mood prompt to 10-track playlist with 1-tap Save to Library.
  - **AI Intent Search**: Understands queries like `"calm Telugu songs for studying"`.
  - **AI Song Story**: Streaming 2-line poetic meaning inside Now Playing.
  - **Daily Mix**: Auto-curated mix from your listening history and likes.
- **Admin Console & Premium Checkout**: Admin song publishing (Photo Picker + Audio Picker), cloud catalog management, user analytics chart, report moderation, and demo UPI/Card Premium upgrade.

## Running Locally
1. Open the project in Android Studio (or build from CLI with `gradle :app:assembleDebug`).
2. Ensure Firebase configuration files (`app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml`) are provisioned.
3. Run Firestore security rules tests locally:
   ```bash
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```
4. Build and install on an Android device or emulator (`minSdk 24`, `targetSdk 36`).
