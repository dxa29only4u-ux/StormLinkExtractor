package com.stormlink.extractor;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.LinkedHashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final Pattern URL_PATTERN =
            Pattern.compile("https?://[^\\s\\\"<>]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern MEDIAFIRE_PATTERN =
            Pattern.compile("https?://download[0-9]+\\.mediafire\\.com/[^\\s\\\"<>]+",
                    Pattern.CASE_INSENSITIVE);

    private EditText input;
    private LinearLayout results;
    private TextView status;
    private final LinkedHashSet<String> links = new LinkedHashSet<>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        handleIntent(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 28, 24, 24);
        root.setBackgroundColor(0xFFF5F6F8);

        TextView title = new TextView(this);
        title.setText("Storm Link Extractor");
        title.setTextSize(24);
        title.setTypeface(null, Typeface.BOLD);
        root.addView(title);

        TextView note = new TextView(this);
        note.setText("Terima URL melalui Share atau tombol Tempel. APK asli tidak membagikan URL secara otomatis kecuali pembuat launcher menambahkan fitur ekspor.");
        note.setTextSize(14);
        note.setPadding(0, 8, 0, 12);
        root.addView(note);

        status = new TextView(this);
        status.setText("Menunggu URL. Buka aplikasi ini setelah menyalin link, atau gunakan menu Share.");
        status.setTextSize(13);
        status.setPadding(0, 0, 0, 10);
        root.addView(status);

        input = new EditText(this);
        input.setHint("Tempel teks / JSON / link di sini");
        input.setMinLines(4);
        input.setGravity(48);
        root.addView(input, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout buttons = new LinearLayout(this);
        Button parse = new Button(this);
        parse.setText("Cari link");
        parse.setOnClickListener(v -> parseInput(input.getText().toString()));
        Button paste = new Button(this);
        paste.setText("Tempel");
        paste.setOnClickListener(v -> pasteClipboard());
        buttons.addView(parse, new LinearLayout.LayoutParams(0, -2, 1));
        buttons.addView(paste, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(buttons);

        Button copyAll = new Button(this);
        copyAll.setText("Salin semua link");
        copyAll.setOnClickListener(v -> {
            if (links.isEmpty()) {
                toast("Belum ada link.");
                return;
            }
            ClipboardManager cm = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Storm links", String.join("\\n", links)));
                toast("Semua link disalin.");
            }
        });
        root.addView(copyAll);

        ScrollView scroll = new ScrollView(this);
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(results);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private void handleIntent(Intent intent) {
        if (intent == null) {
            loadMediaFireClipboard();
            return;
        }

        String action = intent.getAction();
        String text = null;

        if (Intent.ACTION_SEND.equals(action)) {
            CharSequence shared = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
            if (shared != null) text = shared.toString();
        } else if (Intent.ACTION_PROCESS_TEXT.equals(action)) {
            CharSequence selected = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
            if (selected != null) text = selected.toString();
        }

        if (text != null && !text.trim().isEmpty()) {
            input.setText(text);
            status.setText("Teks diterima melalui Android Share.");
            parseInput(text);
        } else {
            loadMediaFireClipboard();
        }
    }

    // Clipboard is read only while this activity is open in the foreground.
    private void loadMediaFireClipboard() {
        ClipboardManager cm = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip().getItemCount() == 0) {
            status.setText("Clipboard kosong. Salin URL terlebih dahulu, lalu tekan Tempel.");
            return;
        }

        CharSequence value = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
        if (value == null) return;

        String raw = value.toString();
        Matcher matcher = MEDIAFIRE_PATTERN.matcher(raw);
        if (matcher.find()) {
            input.setText(raw);
            status.setText("URL MediaFire ditemukan di clipboard.");
            parseInput(raw);
        } else {
            status.setText("Tidak ada URL MediaFire di clipboard. Tekan Tempel untuk memeriksa teks.");
        }
    }

    private void pasteClipboard() {
        ClipboardManager cm = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip().getItemCount() == 0) {
            toast("Clipboard kosong.");
            return;
        }
        CharSequence value = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
        String raw = value == null ? "" : value.toString();
        input.setText(raw);
        status.setText("Teks ditempel dari clipboard.");
        parseInput(raw);
    }

    private void parseInput(String raw) {
        links.clear();
        results.removeAllViews();

        if (raw == null || raw.trim().isEmpty()) {
            toast("Masukkan teks atau JSON.");
            return;
        }

        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray("arquivos");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject item = arr.optJSONObject(i);
                    if (item == null) continue;
                    String url = item.optString("pagina", "");
                    if (isHttp(url)) {
                        addLink(item.optString("nome", "File " + (i + 1)),
                                item.optString("tam", ""), url);
                    }
                }
            }
        } catch (Exception ignored) {
            // The input may be plain text rather than JSON.
        }

        Matcher matcher = URL_PATTERN.matcher(raw);
        int index = 0;
        while (matcher.find()) {
            String url = matcher.group().replaceAll("[),.;]+$", "");
            if (isHttp(url) && links.add(url)) {
                addCard("Link " + (++index), "", url);
            }
        }

        if (links.isEmpty()) {
            status.setText("Tidak ditemukan URL HTTP/HTTPS.");
            toast("Tidak ditemukan URL HTTP/HTTPS.");
        } else {
            status.setText(links.size() + " URL ditemukan.");
        }
    }

    private boolean isHttp(String value) {
        return value != null && (value.startsWith("https://") || value.startsWith("http://"));
    }

    private void addLink(String name, String size, String url) {
        if (links.add(url)) addCard(name, size, url);
    }

    private void addCard(String name, String size, String url) {
        TextView label = new TextView(this);
        label.setText(name + (size.isEmpty() ? "" : " • " + size) + "\\n" + url);
        label.setTextSize(14);
        label.setPadding(12, 14, 12, 8);
        results.addView(label);

        Button copy = new Button(this);
        copy.setText("Salin link");
        copy.setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("URL", url));
                toast("Link disalin.");
            }
        });
        results.addView(copy);

        View line = new View(this);
        line.setBackgroundColor(0xFFDDDDDD);
        results.addView(line, new LinearLayout.LayoutParams(-1, 1));
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
