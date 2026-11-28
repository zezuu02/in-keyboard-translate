# In-Keyboard Translate

In-Keyboard Translate is an Android app and custom keyboard that lets you translate text without leaving the app you’re typing in. Pause typing to see a translation preview, then copy it or replace the original text.

## Download for Android

Visit [GitHub Releases](https://github.com/zezuu02/in-keyboard-translate/releases) for the Android beta. When the release is available, download the APK from **Assets** and open it on an Android 7.0 or newer device. If Android prompts you to allow installation from your browser or file manager, follow the prompt to install the app.

## Try the in-app demo

1. Open **In-Keyboard Translate** and choose a target language, such as Spanish.
2. In the **Translate** tab, scroll to **In-Keyboard Quick Replace**.
3. Long-press **friend** in the sample sentence, then tap **Translate** in the selection menu. On some devices it’s under **⋮**.
4. Tap **Replace** to put the translation into the sample sentence, or **Copy** to keep the original text. The first translation may need an internet connection to download its language pack.

To try live translation while typing, follow the app’s keyboard setup, then use the keyboard in a text field and pause for the preview.

## Features

- Live translation previews in the keyboard
- Copy translations or replace text directly
- Translate selected text from Android’s text selection menu
- Save translations to history and favorite useful phrases
- Download language packs for offline translation with Google ML Kit
- Translate to and from Nepali (नेपाली) through optional Google Cloud Translation

## Getting started

1. Open the project in Android Studio and let Gradle sync.
2. Run the `app` configuration on an Android device or emulator running Android 7.0 or later.
3. Open **In-Keyboard Translate** and follow the on-screen setup to enable and select the keyboard.
4. Open a text field, choose a target language in the keyboard, and start typing.

## Nepali translation

Nepali requires an internet connection and a Google Cloud API key with Cloud Translation enabled. In the app, go to **Languages → Nepali cloud translation** to opt in and enter your key. When enabled, translations involving Nepali send text to Google Cloud, including live keyboard previews.

## Build from source

The project uses Kotlin, Jetpack Compose, and Gradle. It is configured to use JDK 25 for Gradle and Android SDK API 37.

From the project folder on Windows, run:

```powershell
.\gradlew.bat :app:assembleDebug
```

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
