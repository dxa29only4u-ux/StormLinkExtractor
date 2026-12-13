# Storm Link Extractor

Android companion app for extracting and organizing HTTP(S) links from text, JSON, or files shared by the official launcher.

## Features
- Accepts shared text from Android apps.
- Reads copied clipboard text and TXT/JSON files.
- Parses the Storm catalog shape: `{"arquivos":[{"nome":"...","rotulo":"...","tam":"...","pagina":"https://..."}]}`.
- Lists URLs with labels and file sizes.
- Copy one URL or all detected URLs; open links in a browser.

## Important limitations
- This app does not call Shadow Hub APIs to exchange verification codes for tickets.
- It does not forge launcher signatures, tickets, or bypass server authentication.
- An 8-character verification code is not a download URL.
- The official launcher must explicitly share/export the catalog text, JSON, or URLs. Android apps cannot read another app's private in-memory data.

## Build
The GitHub Actions workflow builds a debug APK on each push, pull request, or manual run. Open the **Actions** tab and download the `StormLinkExtractor-debug-apk` artifact from a successful run.

For local builds, open the `StormLinkExtractor/` directory in Android Studio with JDK 17 and Android SDK Platform 35, then run `gradle assembleDebug`.
