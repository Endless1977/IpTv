package nl.endless.tvscan;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** TV-Scan: leest het toestel uit en schrijft een rapport (txt + json) naar de USB-stick. */
@SuppressWarnings("deprecation")
public class MainActivity extends Activity {
    private static final int PICK_FOLDER = 7;
    private TextView status, report;
    private Button scanBtn;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean busy;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.rgb(8, 13, 28));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(28); root.setPadding(p, dp(20), p, p);
        sv.addView(root);

        TextView title = new TextView(this);
        title.setText("TV-Scan");
        title.setTextColor(Color.rgb(255, 179, 71)); title.setTextSize(30); title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);
        TextView sub = new TextView(this);
        sub.setText("Leest je tv uit en zet een rapport op de USB-stick. Er wordt niets veranderd of verstuurd.");
        sub.setTextColor(Color.rgb(170, 185, 215)); sub.setTextSize(16);
        root.addView(sub);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL); row.setPadding(0, dp(16), 0, dp(10));
        scanBtn = button("Scan starten", true, v -> scan());
        row.addView(scanBtn);
        row.addView(button("Gebruikstoegang geven", false, v -> openUsageAccess()));
        row.addView(button("Map op USB kiezen…", false, v -> pickFolder()));
        root.addView(row);

        status = new TextView(this);
        status.setTextColor(Color.WHITE); status.setTextSize(18);
        root.addView(status);
        report = new TextView(this);
        report.setTextColor(Color.rgb(210, 220, 240)); report.setTextSize(13); report.setTypeface(Typeface.MONOSPACE);
        report.setPadding(0, dp(14), 0, 0);
        root.addView(report);
        setContentView(sv);
        scanBtn.requestFocus();
        // Vanaf de pc (TV-Scan-PC) gestart: meteen scannen
        if (getIntent() != null && getIntent().getBooleanExtra("autoscan", false)) { ui.postDelayed(this::scan, 600); }
        status.setText(usbDirs().isEmpty()
                ? "⚠ Geen USB-stick gevonden. Steek hem in en druk op 'Scan starten' (anders wordt het rapport op de tv zelf bewaard)."
                : "USB-stick gevonden. Druk op 'Scan starten'.");
    }

    private Button button(String text, boolean primary, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(text); b.setAllCaps(false); b.setTextSize(16);
        b.setTextColor(primary ? Color.rgb(26, 10, 0) : Color.WHITE);
        GradientDrawable bg = new GradientDrawable(); bg.setCornerRadius(dp(10));
        bg.setColor(primary ? Color.rgb(255, 138, 31) : Color.rgb(20, 32, 57));
        bg.setStroke(dp(2), Color.rgb(47, 125, 255));
        b.setBackground(bg); b.setPadding(dp(18), dp(10), dp(18), dp(10));
        b.setFocusable(true);
        b.setOnFocusChangeListener((v, has) -> { v.setScaleX(has ? 1.08f : 1f); v.setScaleY(has ? 1.08f : 1f); bg.setStroke(dp(has ? 4 : 2), has ? Color.WHITE : Color.rgb(47, 125, 255)); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(14), 0); b.setLayoutParams(lp); b.setGravity(Gravity.CENTER);
        b.setOnClickListener(l);
        return b;
    }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void openUsageAccess() {
        try { startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); }
        catch (Throwable t) {
            status.setText("Deze tv heeft geen scherm voor 'Gebruikstoegang'. Geen probleem: de scan werkt ook zonder, alleen zonder app-groottes en 'laatst gebruikt'.\n"
                    + "Via een pc kan het wel: adb shell appops set nl.endless.tvscan GET_USAGE_STATS allow");
        }
    }

    private void pickFolder() {
        try { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_FOLDER); }
        catch (Throwable t) { status.setText("Deze tv heeft geen mappenkiezer. Het rapport komt dan automatisch in de map Android/data/nl.endless.tvscan/files op de stick."); }
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == PICK_FOLDER && res == RESULT_OK && data != null && data.getData() != null) {
            Uri tree = data.getData();
            try { getContentResolver().takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION); } catch (Throwable ignored) {}
            prefs().edit().putString("tree", tree.toString()).apply();
            status.setText("Map gekozen. Het rapport wordt daar (ook) neergezet.");
        }
    }
    private SharedPreferences prefs() { return getSharedPreferences("tvscan", MODE_PRIVATE); }

    /** Mappen op verwisselbare opslag (USB/SD) waar deze app zonder toestemming mag schrijven. */
    private List<File> usbDirs() {
        List<File> out = new ArrayList<>();
        File[] dirs = getExternalFilesDirs(null);
        for (File f : dirs) {
            try { if (f != null && Environment.isExternalStorageRemovable(f)) out.add(f); } catch (Throwable ignored) {}
        }
        return out;
    }

    private void scan() {
        if (busy) return; busy = true;
        scanBtn.setEnabled(false); report.setText("");
        new Thread(() -> {
            Scanner sc = new Scanner(this, getWindowManager().getDefaultDisplay());
            JSONObject json = sc.run(what -> ui.post(() -> status.setText("Bezig: " + what + "…")));
            String stamp = new SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.ROOT).format(new Date());
            String base = ("tvscan_" + Build.MANUFACTURER + "_" + Build.MODEL + "_" + stamp).replaceAll("[^A-Za-z0-9._-]+", "-");
            StringBuilder t = new StringBuilder();
            t.append("TV-SCAN RAPPORT — ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append(" — ").append(stamp).append('\n');
            t.append("Geef dit bestand (en het .json-bestand) aan Claude voor advies.\n");
            if (!sc.hints.isEmpty()) {
                t.append("\n== Eerste bevindingen ==\n");
                for (String h : sc.hints) t.append("• ").append(h).append('\n');
            }
            t.append(sc.txt);
            String txt = t.toString();
            String js; try { js = json.toString(1); } catch (Exception e) { js = json.toString(); }

            List<String> saved = new ArrayList<>();
            for (File d : usbDirs()) if (write(new File(d, base + ".txt"), txt) && write(new File(d, base + ".json"), js)) saved.add("USB: " + d.getAbsolutePath());
            String tree = prefs().getString("tree", null);
            if (tree != null && writeTree(Uri.parse(tree), base, txt, js)) saved.add("gekozen map op USB");
            // altijd ook op de tv zelf, zodat de pc het via netwerk-foutopsporing kan ophalen
            File own = getExternalFilesDir(null);
            if (own != null && write(new File(own, base + ".txt"), txt) && write(new File(own, base + ".json"), js)) saved.add("tv zelf: " + own.getAbsolutePath());
            final String msg = saved.isEmpty() ? "⚠ Opslaan is niet gelukt. Het rapport staat hieronder op het scherm."
                    : "✓ Klaar! Opgeslagen als " + base + ".txt / .json\n   " + android.text.TextUtils.join("\n   ", saved)
                      + "\nOp je pc staat het in de map Android/data/nl.endless.tvscan/files op de stick (als je geen map koos)."
                      + "\nTip: kopieer de bestanden vóór je TV-Scan verwijdert — Android ruimt die map dan op.";
            ui.post(() -> { status.setText(msg); report.setText(txt); scanBtn.setEnabled(true); scanBtn.requestFocus(); busy = false; });
        }).start();
    }

    private boolean write(File f, String s) {
        try (OutputStream o = new FileOutputStream(f)) { o.write(s.getBytes(StandardCharsets.UTF_8)); return true; } catch (Throwable t) { return false; }
    }
    private boolean writeTree(Uri tree, String base, String txt, String js) {
        try {
            Uri dir = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
            Uri a = DocumentsContract.createDocument(getContentResolver(), dir, "text/plain", base + ".txt");
            Uri b = DocumentsContract.createDocument(getContentResolver(), dir, "application/json", base + ".json");
            try (OutputStream o = getContentResolver().openOutputStream(a)) { o.write(txt.getBytes(StandardCharsets.UTF_8)); }
            try (OutputStream o = getContentResolver().openOutputStream(b)) { o.write(js.getBytes(StandardCharsets.UTF_8)); }
            return true;
        } catch (Throwable t) { return false; }
    }
}
