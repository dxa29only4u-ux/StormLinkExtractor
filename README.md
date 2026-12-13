# Storm Link Extractor

Android companion app for extracting and organizing HTTP(S) links from text, JSON, or a launcher clipboard export.

## Features
- Automatically reads a `downloadN.mediafire.com` URL from the clipboard when the app is opened.
- Accepts shared text from Android apps.
- Reads copied clipboard text and TXT/JSON files.
- Parses the Storm catalog shape: `{"arquivos":[{"nome":"...","rotulo":"...","tam":"...","pagina":"https://..."}]}`.
- Lists URLs with labels and file sizes.
- Copy one URL or all detected URLs.

## Using with the modified Storm 4 launcher
1. Complete the MediaFire verification in the launcher.
2. The modified launcher copies the final MediaFire URL to Android clipboard and continues the normal download flow.
3. Open Storm Link Extractor. It detects and displays a matching MediaFire download URL from the clipboard.
4. Use **Salin link** to copy the URL again.

## Important limitations
- This companion app does not call Shadow Hub APIs to exchange verification codes for tickets.
- It does not forge launcher signatures, tickets, or bypass server authentication.
- An 8-character verification code is not a download URL.
- Clipboard import works only when the launcher build explicitly copies the final URL. The unmodified launcher does not export another app's private in-memory data.

## Build
The GitHub Actions workflow builds a debug APK on each push, pull request, or manual run. Open the **Actions** tab and download the `StormLinkExtractor-debug-apk` artifact from a successful run.

For local builds, open the `StormLinkExtractor/` directory in Android Studio with JDK 17 and Android SDK Platform 35, then run `gradle assembleDebug`.
