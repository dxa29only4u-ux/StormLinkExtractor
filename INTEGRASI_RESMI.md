# Official launcher integration note

This is a source-level export hook for the Shadow Hub launcher developer. It does not disable, skip, or modify licence/signature verification.

## Where to add it

In the launcher's download flow, add the hook only after the server has returned the final download URL and the launcher has accepted it through its normal validation path. From the inspected flow, the relevant hand-off is in `DataMediaFireActivity.capture()`, immediately before the final URL is passed to `DataDownloadActivity`.

Do not export the `shadowhub://liberar?...&c=...` callback: that URI contains the verification code, not the final file URL.

## Java export helper

```java
private void exportFinalDownloadUrl(String rawUrl) {
    if (rawUrl == null) return;

    android.net.Uri uri = android.net.Uri.parse(rawUrl);
    String scheme = uri.getScheme();
    String host = uri.getHost();

    if (!"https".equalsIgnoreCase(scheme)
            || host == null
            || !host.matches("(?i)download[0-9]+\\.mediafire\\.com")) {
        return;
    }

    android.content.ClipboardManager clipboard =
            (android.content.ClipboardManager)
                    getSystemService(android.content.Context.CLIPBOARD_SERVICE);

    if (clipboard != null) {
        clipboard.setPrimaryClip(
                android.content.ClipData.newPlainText("Download URL", rawUrl));
    }
}
```

Call `exportFinalDownloadUrl(finalUrl)` after the URL has been resolved and validated, before handing it to the downloader. Do not export verification codes, cookies, authorization headers, or tickets.

## Signing

The change must be compiled into the official launcher and signed by the original publisher using its normal signing key. Re-signing a modified APK with a different key can invalidate app-integrity or licence checks. The companion app does not attempt to alter these checks.

## Companion app behavior

The companion app already accepts plain text through Android Share and can read a copied URL when the app is open. Once the official launcher exports the final URL to the clipboard, the user can open Storm Link Extractor and press **Tempel** (or launch it after copying).
