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
import java.util.*;
import java.util.regex.*;

public class MainActivity extends Activity {
    private EditText input;
    private LinearLayout results;
    private TextView callbackInfo;
    private final LinkedHashSet<String> links = new LinkedHashSet<>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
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
        note.setText("Tempel teks, JSON katalog, atau URL yang dibagikan dari launcher resmi.");
        note.setTextSize(14);
        note.setPadding(0, 8, 0, 16);
        root.addView(note);

        callbackInfo = new TextView(this);
        callbackInfo.setTextSize(13);
        callbackInfo.setPadding(0, 0, 0, 10);
        root.addView(callbackInfo);

        input = new EditText(this);
        input.setHint("Tempel teks / JSON / link di sini");
        input.setMinLines(5);
        input.setGravity(48);
        root.addView(input, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout buttons = new LinearLayout(this);
        Button parse = new Button(this); parse.setText("Cari link");
        parse.setOnClickListener(v -> parseInput(input.getText().toString()));
        Button paste = new Button(this); paste.setText("Tempel");
        paste.setOnClickListener(v -> pasteClipboard());
        buttons.addView(parse, new LinearLayout.LayoutParams(0, -2, 1));
        buttons.addView(paste, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(buttons);

        Button copyAll = new Button(this); copyAll.setText("Salin semua link");
        copyAll.setOnClickListener(v -> {
            if (links.isEmpty()) { toast("Belum ada link."); return; }
            ClipboardManager cm = (ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("Storm links", String.join("\n", links)));
            toast("Semua link disalin.");
        });
        root.addView(copyAll);

        ScrollView scroll = new ScrollView(this);
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(results);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        handleIntent(getIntent());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        android.net.Uri data = intent.getData();
        if (Intent.ACTION_VIEW.equals(intent.getAction()) && data != null
                && "shadowhub".equals(data.getScheme()) && "liberar".equals(data.getHost())) {
            String game = data.getQueryParameter("g");
            String code = data.getQueryParameter("c");
            callbackInfo.setText("Callback launcher diterima\nGame: " + safe(game)
                    + "\nKode verifikasi: " + safe(code)
                    + "\n\nCallback ini tidak berisi URL download atau tiket akses.");
            input.setText(data.toString());
            results.removeAllViews();
            addCard("Callback diterima — bukan URL download", "", data.toString());
            toast("Callback terbaca. URL download tidak ada di dalamnya.");
            return;
        }
        String text = intent.getStringExtra(Intent.EXTRA_TEXT);
        if (text == null && Intent.ACTION_PROCESS_TEXT.equals(intent.getAction()))
            text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT) == null ? null :
                intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT).toString();
        if (text != null) {
            input.setText(text);
            parseInput(text);
            return;
        }
        autoLoadMediaFireClipboard();
    }

    // The modified launcher copies the final MediaFire URL before continuing its download.
    // Read only that specific host when this app is opened; do not import unrelated clipboard text.
    private void autoLoadMediaFireClipboard() {
        ClipboardManager cm = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip().getItemCount() == 0) return;
        CharSequence value = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
        if (value == null) return;
        String raw = value.toString();
        Matcher matcher = Pattern.compile(
                "https?://download[0-9]+\\\\.mediafire\\\\.com/[^\\\\s\\\"<>]+",
                Pattern.CASE_INSENSITIVE).matcher(raw);
        if (matcher.find()) {
            input.setText(raw);
            callbackInfo.setText("URL final MediaFire dimuat otomatis dari clipboard launcher.");
            parseInput(raw);
        }
    }

    private void pasteClipboard() {
        ClipboardManager cm = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
            CharSequence t = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
            input.setText(t); parseInput(t.toString());
        } else toast("Clipboard kosong.");
    }

    private void parseInput(String raw) {
        links.clear(); results.removeAllViews();
        if (raw == null || raw.trim().isEmpty()) { toast("Masukkan teks atau JSON."); return; }
        try {
            JSONObject obj = new JSONObject(raw);
            JSONArray arr = obj.optJSONArray("arquivos");
            if (arr != null) for (int i=0; i<arr.length(); i++) {
                JSONObject item = arr.optJSONObject(i);
                if (item == null) continue;
                String url = item.optString("pagina", "");
                if (isHttp(url)) addLink(item.optString("nome", "File " + (i+1)), item.optString("tam", ""), url);
            }
        } catch (Exception ignored) { }
        Matcher m = Pattern.compile("https?://[^\\\\s\\\"<>]+", Pattern.CASE_INSENSITIVE).matcher(raw);
        int n = 0;
        while (m.find()) {
            String url = m.group().replaceAll("[),.;]+$", "");
            if (isHttp(url) && links.add(url)) addCard("Link " + (++n), "", url);
        }
        if (links.isEmpty()) toast("Tidak ditemukan URL HTTP/HTTPS.");
    }

    private String safe(String value) { return value == null || value.isEmpty() ? "(tidak ada)" : value; }

    private boolean isHttp(String s) { return s != null && (s.startsWith("https://") || s.startsWith("http://")); }
    private void addLink(String name, String size, String url) {
        if (links.add(url)) addCard(name, size, url);
    }
    private void addCard(String name, String size, String url) {
        TextView label = new TextView(this);
        label.setText(name + (size.isEmpty() ? "" : " • " + size) + "\n" + url);
        label.setTextSize(14); label.setPadding(12, 14, 12, 8);
        results.addView(label);
        Button copy = new Button(this); copy.setText("Salin link");
        copy.setOnClickListener(v -> {
            ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("URL", url));
            toast("Link disalin.");
        });
        results.addView(copy);
        View line = new View(this); line.setBackgroundColor(0xFFDDDDDD);
        results.addView(line, new LinearLayout.LayoutParams(-1, 1));
    }
    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
