package com.stormlink.extractor;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final int PICK_TEXT = 4102;
    private static final int ORANGE = 0xFFF47B20;
    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s\\\"'<>]+", Pattern.CASE_INSENSITIVE);
    private EditText input;
    private LinearLayout results;
    private TextView status;
    private final List<LinkItem> parsedItems = new ArrayList<>();

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        handleIncomingIntent(getIntent());
    }
    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }
    private void buildUi() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(dp(18), dp(20), dp(18), dp(16));
        page.setBackgroundColor(0xFF120B08);
        TextView title = new TextView(this);
        title.setText("STORM LINK EXTRACTOR");
        title.setTextColor(ORANGE);
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        page.addView(title);
        TextView intro = new TextView(this);
        intro.setText("Ambil daftar tautan dari teks atau JSON yang dibagikan oleh launcher resmi.");
        intro.setTextColor(0xFFE7DAD2);
        intro.setTextSize(14);
        intro.setPadding(0, dp(6), 0, dp(14));
        page.addView(intro);
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(0);
        Button paste = makeButton("Tempel clipboard");
        paste.setOnClickListener(v -> pasteClipboard());
        Button importFile = makeButton("Impor TXT/JSON");
        importFile.setOnClickListener(v -> pickFile());
        actions.addView(paste, new LinearLayout.LayoutParams(0, dp(46), 1));
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, dp(46), 1);
        second.leftMargin = dp(8);
        actions.addView(importFile, second);
        page.addView(actions);
        input = new EditText(this);
        input.setHint("Tempel teks atau JSON di sini…");
        input.setHintTextColor(0xFF99877D);
        input.setTextColor(-1);
        input.setTextSize(13);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setMinLines(6);
        input.setPadding(dp(12), dp(12), dp(12), dp(12));
        input.setBackgroundColor(0xFF2A1A13);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(-1, dp(150));
        inputParams.topMargin = dp(12);
        page.addView(input, inputParams);
        Button analyze = makeButton("ANALISIS TAUTAN");
        analyze.setOnClickListener(v -> analyzeInput());
        LinearLayout.LayoutParams analyzeParams = new LinearLayout.LayoutParams(-1, dp(48));
        analyzeParams.topMargin = dp(10);
        page.addView(analyze, analyzeParams);
        status = new TextView(this);
        status.setText("Belum ada data. Bagikan teks/JSON dari aplikasi sumber atau impor file.");
        status.setTextColor(0xFFFFC27B);
        status.setTextSize(13);
        status.setPadding(0, dp(12), 0, dp(8));
        page.addView(status);
        ScrollView scroll = new ScrollView(this);
        results = new LinearLayout(this);
        results.setOrientation(1);
        scroll.addView(results);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        TextView foot = new TextView(this);
        foot.setText("Catatan: kode verifikasi 8 karakter bukan URL. Aplikasi ini tidak menerbitkan tiket atau melewati autentikasi server.");
        foot.setTextColor(0xFFB9A79D);
        foot.setTextSize(11);
        foot.setPadding(0, dp(12), 0, 0);
        page.addView(foot);
        setContentView(page);
    }
    private Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(-1);
        b.setTextSize(13);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ORANGE));
        return b;
    }
    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        String incoming = null;
        if (Intent.ACTION_SEND.equals(action)) {
            incoming = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (incoming == null && intent.getParcelableExtra(Intent.EXTRA_STREAM) != null)
                incoming = readUri((Uri) intent.getParcelableExtra(Intent.EXTRA_STREAM));
        } else if (Intent.ACTION_PROCESS_TEXT.equals(action)) {
            CharSequence value = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
            incoming = value == null ? null : value.toString();
        } else if (Intent.ACTION_VIEW.equals(action) && intent.getData() != null) incoming = readUri(intent.getData());
        if (incoming != null && !incoming.trim().isEmpty()) {
            input.setText(incoming);
            analyzeInput();
        }
    }
    private void pasteClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null && cm.hasPrimaryClip()) {
            ClipData clip = cm.getPrimaryClip();
            if (clip != null && clip.getItemCount() > 0) {
                CharSequence value = clip.getItemAt(0).coerceToText(this);
                input.setText(value == null ? "" : value.toString());
                analyzeInput();
                return;
            }
        }
        toast("Clipboard kosong.");
    }
    private void pickFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"text/plain", "application/json", "text/json", "application/octet-stream"});
        startActivityForResult(i, PICK_TEXT);
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_TEXT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            String value = readUri(data.getData());
            input.setText(value == null ? "" : value);
            analyzeInput();
        }
    }
    private String readUri(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder out = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) out.append(line).append('\\n');
            return out.toString();
        } catch (Exception e) {
            toast("Tidak dapat membaca file: " + e.getMessage());
            return null;
        }
    }
    private void analyzeInput() {
        String raw = input.getText().toString().trim();
        parsedItems.clear();
        results.removeAllViews();
        if (raw.isEmpty()) { status.setText("Masukkan teks, JSON, atau URL terlebih dahulu."); return; }
        boolean jsonParsed = parseKnownJson(raw);
        if (!jsonParsed) parseUrls(raw);
        if (parsedItems.isEmpty()) {
            status.setText("Tidak ditemukan URL. Jika hanya kode verifikasi, launcher harus menyelesaikan pertukaran kode/tiket terlebih dahulu.");
            return;
        }
        status.setText("Ditemukan " + parsedItems.size() + " tautan. Periksa nama dan alamat sebelum membuka.");
        Button copyAll = makeButton("SALIN SEMUA TAUTAN");
        copyAll.setOnClickListener(v -> copyAll());
        results.addView(copyAll, new LinearLayout.LayoutParams(-1, dp(46)));
        for (int i = 0; i < parsedItems.size(); i++) addItemCard(parsedItems.get(i), i + 1);
    }
    private boolean parseKnownJson(String raw) {
        try {
            Object root = new org.json.JSONTokener(raw).nextValue();
            JSONArray array = null;
            if (root instanceof JSONArray) array = (JSONArray) root;
            else if (root instanceof JSONObject) {
                JSONObject obj = (JSONObject) root;
                if (obj.opt("arquivos") instanceof JSONArray) array = obj.optJSONArray("arquivos");
                else if (obj.opt("files") instanceof JSONArray) array = obj.optJSONArray("files");
            }
            if (array == null) return false;
            Set<String> seen = new LinkedHashSet<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.optJSONObject(i);
                if (item == null) continue;
                String name = first(item, "nome", "name", "file");
                String label = first(item, "rotulo", "label", "title");
                String size = first(item, "tam", "size");
                String url = first(item, "pagina", "url", "link", "download");
                if (url != null && isHttpUrl(url) && seen.add(url))
                    parsedItems.add(new LinkItem(label != null ? label : (name != null ? name : "File " + (i + 1)), name, size, url));
            }
            return true;
        } catch (JSONException | RuntimeException ignored) { return false; }
    }
    private String first(JSONObject obj, String... keys) {
        for (String key : keys) {
            Object value = obj.opt(key);
            if (value != null && value != JSONObject.NULL) {
                String s = String.valueOf(value).trim();
                if (!s.isEmpty()) return s;
            }
        }
        return null;
    }
    private void parseUrls(String raw) {
        Matcher matcher = URL_PATTERN.matcher(raw);
        Set<String> seen = new LinkedHashSet<>();
        int n = 1;
        while (matcher.find()) {
            String url = matcher.group().replaceAll("[),.;]+$", "");
            if (isHttpUrl(url) && seen.add(url)) {
                String label = url.contains("mediafire.com") ? "MediaFire link " + n : "URL " + n;
                parsedItems.add(new LinkItem(label, null, null, url));
                n++;
            }
        }
    }
    private boolean isHttpUrl(String value) {
        return value != null && (value.startsWith("https://") || value.startsWith("http://"));
    }
    private void addItemCard(LinkItem item, int number) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(1);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setBackgroundColor(0xFF2A1A13);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(9);
        results.addView(card, cardParams);
        TextView name = new TextView(this);
        name.setText(number + ". " + item.label);
        name.setTextColor(0xFFFFC27B);
        name.setTextSize(15);
        name.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        card.addView(name);
        if (item.name != null || item.size != null) {
            TextView detail = new TextView(this);
            detail.setText((item.name == null ? "" : item.name) + (item.name != null && item.size != null ? " • " : "") + (item.size == null ? "" : item.size));
            detail.setTextColor(0xFFD4C3B9);
            detail.setTextSize(12);
            card.addView(detail);
        }
        TextView url = new TextView(this);
        url.setText(item.url);
        url.setTextColor(0xFFB8D8FF);
        url.setTextSize(12);
        url.setPadding(0, dp(6), 0, dp(8));
        card.addView(url);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(0);
        Button copy = makeButton("Salin");
        copy.setOnClickListener(v -> copyText(item.url));
        Button open = makeButton("Buka link");
        open.setOnClickListener(v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(item.url))); }
            catch (Exception e) { toast("Tidak ada aplikasi untuk membuka tautan."); }
        });
        row.addView(copy, new LinearLayout.LayoutParams(0, dp(42), 1));
        LinearLayout.LayoutParams openParams = new LinearLayout.LayoutParams(0, dp(42), 1);
        openParams.leftMargin = dp(8);
        row.addView(open, openParams);
        card.addView(row);
    }
    private void copyAll() {
        StringBuilder all = new StringBuilder();
        for (LinkItem item : parsedItems) all.append(item.url).append('\\n');
        copyText(all.toString().trim());
    }
    private void copyText(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Storm links", text));
        toast("Tautan disalin.");
    }
    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }
    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + 0.5f); }
    private static class LinkItem {
        final String label, name, size, url;
        LinkItem(String label, String name, String size, String url) {
            this.label = label; this.name = name; this.size = size; this.url = url;
        }
    }
}
