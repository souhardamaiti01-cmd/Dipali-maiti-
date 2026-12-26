# Kotha AI

Bengali, Banglish, and English AI voice assistant Android app powered by **Firebase AI Logic (Gemini)**, Android `SpeechRecognizer`, `TextToSpeech`, Contacts lookup, and smart phone call / SMS drafting.

> **Important Android note:** Android does not allow third-party apps to speak directly inside regular cellular phone calls to the other person. Kotha AI finds contacts, opens the dialer or places the call (Direct Call mode), and prepares a ready-to-say talking script or SMS draft.

## Build & Download APK from GitHub

This project includes a GitHub Actions workflow (`.github/workflows/build-apk.yml`) that automatically builds an installable APK every time you push to `main` or `master`.

1. Click the **GitHub** button in AI Studio and push this project to a **private** GitHub repository (recommended because `debug.keystore.base64` and `app/google-services.json` are included for matching Firebase setup).
2. Open your repository on GitHub and go to the **Actions** tab.
3. Wait for **Build Android APK** to finish (green checkmark). You can also run it anytime via **Run workflow**.
4. Open the completed run and download **`KothaAI-debug-apk`** under **Artifacts**.
5. Unzip the downloaded file on your Android phone and tap **`app-debug.apk`** to install it (allow "Install unknown apps" if Android asks).

## First-Time App Check Note for Real Phones

- For **debug APKs** installed outside AI Studio, Firebase App Check prints a debug token in Logcat the first time the app launches. Register that token in **Firebase Console → App Check → Manage debug tokens** if Gemini requests return HTTP 403.
- For **release APKs**, sign with your own release keystore (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) — reCAPTCHA Enterprise is already configured in `app/src/main/res/values/firebase_applet_config.xml`.

## Local Build

```bash
[ -f debug.keystore ] || base64 -d debug.keystore.base64 > debug.keystore
./gradlew :app:assembleDebug
```

The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.
