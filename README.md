# Aura — Bilingual Voice & Action Personal AI Assistant (Android)

Aura is a native Kotlin & Jetpack Compose Siri-style personal AI assistant built for **Bengali (বাংলা)** and **English**, featuring a dark glassmorphic interface, a glowing audio-reactive voice orb, and real Android device actions.

## Key Features

- **Bilingual Voice & Text Commands:** Understands English, Bengali (`bn-BD`), and natural mixed phrasing (`Auto / EN / বাং`).
- **Dual Voice Input Engines:**
  - **Live Speech-to-Text (`SpeechRecognizer`)** with partial transcripts and live audio waveform reactivity.
  - **Direct AI Voice (`AudioRecord` -> Gemini Multimodal Audio)** for accurate bilingual voice understanding even on devices without local Bengali speech packs.
- **Bilingual Voice Replies (`TextToSpeech`):** Cleans markdown and symbols automatically and matches Bengali or English voice output with a quick mute/unmute toggle.
- **Structured AI Actions (via Firebase AI Logic + Gemini):**
  - `SET_REMINDER` — Saves reminders to the local workspace.
  - `CREATE_EVENT` — Schedules calendar events locally.
  - `CREATE_NOTE` — Saves notes locally.
  - `CALL_CONTACT` — Resolves contacts and opens the Android Phone Dialer (`ACTION_DIAL`) after confirmation.
  - `DRAFT_MESSAGE` — Drafts messages and opens SMS (`ACTION_SENDTO`) or WhatsApp after confirmation.
  - `OPEN_APP_OR_LINK` & `SEARCH_INFO` — Launches links or web searches.
  - `DELETE_ITEM` — Removes workspace items after explicit user confirmation.
- **Siri-Style System Launch:**
  - **Default Digital Assistant** support (`VoiceInteractionService`, `ACTION_ASSIST`, `ACTION_VOICE_COMMAND`) with automatic voice listening on launch.
  - **Quick Settings Tile** (`Ask Aura`) for 1-tap voice launch from the notification shade.
- **Local Productivity Workspace (Room + DataStore):** Offline local storage for reminders, events, notes, message drafts, and remembered contacts, with adaptive split-pane layout on tablets/foldables.

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                      # Edge-to-edge entry, App Check & assist intent handling
├── ai/
│   ├── AssistantAction.kt               # Action enums & confirmation guardrail models
│   ├── ActionParser.kt                  # Structured JSON response decoder
│   └── GeminiAssistantRepository.kt     # Firebase AI Logic (gemini-4-hydrogen + failover)
├── assistant/
│   ├── AuraVoiceInteractionService.kt   # System Default Digital Assistant service
│   ├── AuraQuickSettingsTileService.kt  # Quick Settings Tile launcher
│   ├── AssistantSetupHelper.kt          # Assistant settings & Quick Tile pinning helpers
│   └── PhoneAndMessageLauncher.kt       # Zero-permission Dialer, SMS, WhatsApp & Contact Picker
├── core/
│   └── AppCheckHelper.kt                # Firebase App Check (Debug & Release reCAPTCHA)
├── data/local/
│   ├── AuraDatabase.kt                  # Room database
│   ├── WorkspaceDao.kt                  # Reactive Flow DAOs
│   ├── WorkspaceEntities.kt             # Reminder, Event, Note, Draft, Contact entities
│   ├── WorkspaceRepository.kt           # Local persistence repository
│   └── PreferencesRepository.kt         # DataStore user preferences
├── ui/
│   ├── AuraScreen.kt                    # Responsive adaptive UI (Compact + Expanded Supporting Pane)
│   ├── AssistantUiState.kt              # UI state models
│   ├── AssistantViewModel.kt            # MVVM state orchestration
│   ├── components/                      # VoiceOrb, ChatBubbles, CommandBar, WorkspacePanel, Dialogs
│   └── theme/                           # Dark cosmic glassmorphic theme & bundled fonts
└── voice/
    ├── AudioRecorderManager.kt          # 16kHz PCM/WAV recorder for Direct AI Voice
    ├── SpeechInputManager.kt            # Android SpeechRecognizer wrapper
    ├── SpeechOutputManager.kt           # Bilingual TextToSpeech manager
    └── VoiceLanguageMode.kt             # Language mode & Bengali script detection
```

## Publishing & Releasing as an Android App

### 1. Push Safely to GitHub (Public Repository)
- Keystores (`*.jks`, `*.keystore`, `debug.keystore`), local `.env`, and build artifacts are excluded in `.gitignore`.
- No hardcoded API keys exist in the source code — Gemini requests authenticate through Firebase AI Logic and Firebase App Check.
- If you fork or clone this repository for your own Firebase project, replace `app/google-services.json` and `recaptcha_site_key` in `app/src/main/res/values/firebase_applet_config.xml` with your own Firebase project values.

### 2. Generate Release APK / Play Store App Bundle (AAB)
- **Automatic via GitHub Actions (No PC / Android Studio needed):**
  - This repository includes `.github/workflows/android-release.yml`.
  - Pushing to `main`, creating a `v*` tag, publishing a GitHub Release, or clicking **Run workflow** in the **Actions** tab automatically builds `Aura-release.apk`, `Aura-debug.apk`, and `Aura-release.aab`.
  - On any GitHub Release (`v*` tag or published release), the workflow automatically attaches the built `.apk` and `.aab` files to the release page.
  - For consistent Play Store signing across updates, add these repository secrets in **GitHub → Settings → Secrets and variables → Actions**:
    - `KEYSTORE_BASE64` (base64-encoded `my-upload-key.jks` with key alias `upload`)
    - `STORE_PASSWORD`
    - `KEY_PASSWORD`
- **In Android Studio / Gradle CLI:**
  1. Generate your upload keystore (`my-upload-key.jks` with key alias `upload`) and keep it outside the Git repository.
  2. Export signing credentials in your environment:
     ```bash
     export KEYSTORE_PATH=/path/to/my-upload-key.jks
     export STORE_PASSWORD=your_store_password
     export KEY_PASSWORD=your_key_password
     ```
  3. Build the Play Store bundle or release APK:
     ```bash
     ./gradlew :app:bundleRelease
     # or
     ./gradlew :app:assembleRelease
     ```

### 3. Firebase App Check for Release (Important Before Play Store Launch)
- Debug builds use `DebugAppCheckProviderFactory` (via `FIREBASE_APPCHECK_DEBUG_TOKEN`).
- Release builds use `RecaptchaAppCheckProviderFactory` with `recaptcha_site_key` in `app/src/main/res/values/firebase_applet_config.xml`.
- Before publishing on Google Play, register your **Play App Signing SHA-256** (and upload key SHA-1/SHA-256) in **Firebase Console → Project Settings → Your Android App** and verify **Firebase App Check** (Play Integrity / reCAPTCHA Enterprise) is enabled for your production package ID (`com.aistudio.auravoice.kxmptq`) so Gemini AI calls succeed in release APKs/AABs.
