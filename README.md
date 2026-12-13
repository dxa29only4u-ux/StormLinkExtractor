# Storm Link Extractor

Companion Android app for collecting HTTP(S) URLs that are explicitly shared to it or copied to the Android clipboard.

## Current behavior
- Accepts shared text through Android's **Share** action.
- Can paste text from the clipboard while the app is open.
- Detects HTTP/HTTPS URLs, including MediaFire direct-download hosts.
- Parses the Storm catalog JSON structure `{"arquivos":[{"nome":"...","rotulo":"...","tam":"...","pagina":"https://..."}]}`.
- Lets the user copy one URL or all detected URLs.
- Does **not** register the `shadowhub://liberar` deep link, so it will not intercept the official launcher's browser-return callback.

## Important limitation
The unmodified Shadow Hub launcher keeps the final download URL inside its own app flow and does not send it through Share or the system clipboard. Android also restricts one app from reading another app's clipboard while running in the background. Therefore this companion app cannot autonomously extract the URL from the stock launcher.

Automatic transfer requires an official launcher change by its developer: after the final MediaFire URL is resolved and validated, the launcher must copy that URL to the system clipboard (or explicitly share it). The launcher must then be built and signed through its normal official signing process.

## Build
GitHub Actions builds a debug APK on push, pull request, or manual dispatch. Download the `StormLinkExtractor-debug-apk` artifact from the successful workflow run.
