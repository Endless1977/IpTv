package nl.endless.tvscan;

import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.app.usage.StorageStats;
import android.app.usage.StorageStatsManager;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.FeatureInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Environment;
import android.os.PowerManager;
import android.os.Process;
import android.os.StatFs;
import android.os.SystemClock;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.provider.Settings;
import android.view.Display;
import android.webkit.WebView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Verzamelt alles wat een gewone app over het toestel mag uitlezen. Elk onderdeel staat in een eigen try, zodat één fout de rest niet stopt. */
@SuppressWarnings({"deprecation", "NewApi"})
public class Scanner {
    public interface Progress { void step(String what); }

    private final Context ctx;
    private final Display display;
    private final PackageManager pm;
    private final JSONObject out = new JSONObject();
    private final JSONArray errors = new JSONArray();
    final StringBuilder txt = new StringBuilder();
    final List<String> hints = new ArrayList<>();

    public Scanner(Context ctx, Display display) { this.ctx = ctx; this.display = display; this.pm = ctx.getPackageManager(); }

    public JSONObject run(Progress p) {
        part(p, "Toestel", this::device);
        part(p, "Processor en geheugen", this::cpuMem);
        part(p, "Opslag", this::storage);
        part(p, "Beeldscherm en HDR", this::display);
        part(p, "Video- en audioformaten", this::codecs);
        part(p, "Geluid (doorgeven naar versterker)", this::audio);
        part(p, "Netwerk", this::network);
        part(p, "Instellingen", this::settings);
        part(p, "Systeemfuncties", this::features);
        part(p, "Apps (dit duurt even)", this::apps);
        try { out.put("errors", errors); out.put("hints", new JSONArray(hints)); } catch (Exception ignored) {}
        return out;
    }

    interface Part { void run() throws Exception; }
    private void part(Progress p, String name, Part part) {
        p.step(name);
        try { part.run(); } catch (Throwable t) {
            try { errors.put(name + ": " + t); } catch (Exception ignored) {}
            line("(" + name + " kon niet volledig worden uitgelezen: " + t.getClass().getSimpleName() + ")");
        }
    }

    // ---------------------------------------------------------------- helpers
    private void head(String s) { txt.append("\n== ").append(s).append(" ==\n"); }
    private void line(String s) { txt.append(s).append('\n'); }
    private void kv(String k, Object v) { txt.append(String.format(Locale.ROOT, "%-28s %s%n", k + ":", v)); }
    static String gb(long b) { return b <= 0 ? "?" : String.format(Locale.ROOT, b >= 1L << 30 ? "%.1f GB" : "%.0f MB", b >= 1L << 30 ? b / 1073741824.0 : b / 1048576.0); }
    private static String readFile(String path, int max) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new FileReader(path))) {
            String l; int n = 0; while ((l = r.readLine()) != null && n++ < max) sb.append(l).append('\n');
        } catch (Exception ignored) {}
        return sb.toString();
    }
    private static String date(long t) { return t <= 0 ? "" : new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date(t)); }

    // ---------------------------------------------------------------- onderdelen
    private void device() throws Exception {
        JSONObject d = new JSONObject();
        d.put("manufacturer", Build.MANUFACTURER).put("brand", Build.BRAND).put("model", Build.MODEL).put("device", Build.DEVICE)
         .put("product", Build.PRODUCT).put("board", Build.BOARD).put("hardware", Build.HARDWARE).put("fingerprint", Build.FINGERPRINT)
         .put("android", Build.VERSION.RELEASE).put("sdk", Build.VERSION.SDK_INT).put("kernel", System.getProperty("os.version"))
         .put("abis", new JSONArray(Arrays.asList(Build.SUPPORTED_ABIS))).put("uptimeHours", SystemClock.elapsedRealtime() / 3600000.0);
        if (Build.VERSION.SDK_INT >= 23) d.put("securityPatch", Build.VERSION.SECURITY_PATCH);
        String wv = "";
        try {
            if (Build.VERSION.SDK_INT >= 26) { PackageInfo w = WebView.getCurrentWebViewPackage(); if (w != null) wv = w.packageName + " " + w.versionName; }
            else wv = "com.google.android.webview " + pm.getPackageInfo("com.google.android.webview", 0).versionName;
        } catch (Throwable ignored) {}
        d.put("webview", wv);
        String gms = ""; try { gms = pm.getPackageInfo("com.google.android.gms", 0).versionName; } catch (Throwable ignored) {}
        d.put("playServices", gms);
        out.put("device", d);

        head("Toestel");
        kv("Merk / model", Build.MANUFACTURER + " " + Build.MODEL + " (" + Build.DEVICE + ")");
        kv("Android", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")" + (Build.VERSION.SDK_INT >= 23 ? ", beveiliging " + Build.VERSION.SECURITY_PATCH : ""));
        kv("Chip / platform", Build.HARDWARE + " / " + Build.BOARD);
        kv("WebView", wv.isEmpty() ? "?" : wv);
        kv("Play-services", gms.isEmpty() ? "niet aanwezig" : gms);
        kv("Aan sinds", String.format(Locale.ROOT, "%.1f uur", SystemClock.elapsedRealtime() / 3600000.0));
        if (Build.VERSION.SDK_INT <= 28) hints.add("Android " + Build.VERSION.RELEASE + " is oud: zet in Kijkdoos de Lichte modus aan (gaat automatisch).");
    }

    private void cpuMem() throws Exception {
        JSONObject c = new JSONObject();
        int cores = Runtime.getRuntime().availableProcessors();
        c.put("cores", cores);
        JSONArray freqs = new JSONArray();
        long maxF = 0;
        for (int i = 0; i < cores; i++) {
            String f = readFile("/sys/devices/system/cpu/cpu" + i + "/cpufreq/cpuinfo_max_freq", 1).trim();
            if (!f.isEmpty()) { long v = Long.parseLong(f) / 1000; freqs.put(v); maxF = Math.max(maxF, v); }
        }
        c.put("maxFreqMHz", freqs);
        String cpuinfo = readFile("/proc/cpuinfo", 200);
        String hw = ""; for (String l : cpuinfo.split("\n")) if (l.startsWith("Hardware") || l.startsWith("model name")) { hw = l.substring(l.indexOf(':') + 1).trim(); }
        c.put("cpuName", hw);
        out.put("cpu", c);

        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo(); am.getMemoryInfo(mi);
        JSONObject m = new JSONObject();
        m.put("total", mi.totalMem).put("available", mi.availMem).put("lowMemory", mi.lowMemory).put("threshold", mi.threshold)
         .put("lowRamDevice", am.isLowRamDevice()).put("memoryClassMB", am.getMemoryClass()).put("largeMemoryClassMB", am.getLargeMemoryClass())
         .put("meminfo", readFile("/proc/meminfo", 12));
        out.put("memory", m);

        head("Processor en geheugen");
        kv("Processor", (hw.isEmpty() ? "?" : hw) + ", " + cores + " kernen" + (maxF > 0 ? ", max " + maxF + " MHz" : ""));
        kv("Werkgeheugen (RAM)", gb(mi.totalMem) + " totaal, " + gb(mi.availMem) + " vrij" + (am.isLowRamDevice() ? " (Android ziet dit als 'weinig geheugen'-toestel)" : ""));
        kv("Geheugen per app", am.getMemoryClass() + " MB (groot: " + am.getLargeMemoryClass() + " MB)");
        if (mi.totalMem < 2.5 * 1073741824L) hints.add("Weinig werkgeheugen (" + gb(mi.totalMem) + "): elke app die op de achtergrond draait vertraagt de tv merkbaar — opruimen loont hier extra.");
    }

    private void storage() throws Exception {
        JSONArray vols = new JSONArray();
        StatFs s = new StatFs(Environment.getDataDirectory().getPath());
        long tot = s.getTotalBytes(), free = s.getAvailableBytes();
        vols.put(new JSONObject().put("name", "intern").put("path", Environment.getDataDirectory().getPath()).put("total", tot).put("free", free));
        head("Opslag");
        kv("Intern", gb(free) + " vrij van " + gb(tot) + String.format(Locale.ROOT, " (%.0f%% vrij)", 100.0 * free / Math.max(1, tot)));
        if (free < tot * 0.15 || free < 1.5 * 1073741824L) hints.add("Interne opslag bijna vol (" + gb(free) + " vrij): Android wordt traag onder ~15% vrij. Cache wissen of apps verwijderen helpt direct.");
        File[] dirs = ctx.getExternalFilesDirs(null);
        for (File f : dirs) {
            if (f == null) continue;
            try {
                StatFs e = new StatFs(f.getPath());
                boolean rem = Environment.isExternalStorageRemovable(f);
                vols.put(new JSONObject().put("name", rem ? "verwisselbaar" : "gedeeld").put("path", f.getPath()).put("total", e.getTotalBytes()).put("free", e.getAvailableBytes()));
                if (rem) kv("USB / SD", gb(e.getAvailableBytes()) + " vrij van " + gb(e.getTotalBytes()));
            } catch (Exception ignored) {}
        }
        if (Build.VERSION.SDK_INT >= 24) {
            StorageManager sm = (StorageManager) ctx.getSystemService(Context.STORAGE_SERVICE);
            for (StorageVolume v : sm.getStorageVolumes())
                vols.put(new JSONObject().put("volume", v.getDescription(ctx)).put("removable", v.isRemovable()).put("primary", v.isPrimary()).put("state", v.getState()));
        }
        out.put("storage", vols);
    }

    private void display() throws Exception {
        JSONObject d = new JSONObject();
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        display.getRealMetrics(dm);
        d.put("width", dm.widthPixels).put("height", dm.heightPixels).put("densityDpi", dm.densityDpi).put("refresh", display.getRefreshRate());
        JSONArray modes = new JSONArray(); String cur = "";
        if (Build.VERSION.SDK_INT >= 23) {
            Display.Mode m0 = display.getMode();
            cur = m0.getPhysicalWidth() + "x" + m0.getPhysicalHeight() + "@" + Math.round(m0.getRefreshRate());
            for (Display.Mode m : display.getSupportedModes()) modes.put(m.getPhysicalWidth() + "x" + m.getPhysicalHeight() + "@" + Math.round(m.getRefreshRate()));
        }
        d.put("currentMode", cur).put("modes", modes);
        JSONArray hdr = new JSONArray(); List<String> hdrN = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 24) {
            Display.HdrCapabilities hc = display.getHdrCapabilities();
            if (hc != null) for (int t : hc.getSupportedHdrTypes()) {
                String n = t == 1 ? "Dolby Vision" : t == 2 ? "HDR10" : t == 3 ? "HLG" : t == 4 ? "HDR10+" : "type " + t;
                hdr.put(n); hdrN.add(n);
            }
        }
        d.put("hdr", hdr);
        out.put("display", d);
        head("Beeldscherm");
        kv("Uitvoer nu", cur.isEmpty() ? dm.widthPixels + "x" + dm.heightPixels + " @" + Math.round(display.getRefreshRate()) + " Hz" : cur + " Hz");
        kv("Mogelijke standen", modes.length() == 0 ? "?" : modes.join(", ").replace("\"", ""));
        kv("HDR van scherm", hdrN.isEmpty() ? "geen (of niet gemeld)" : android.text.TextUtils.join(", ", hdrN));
        kv("Menu-resolutie (dpi)", dm.widthPixels + "x" + dm.heightPixels + " / " + dm.densityDpi);
    }

    private void codecs() throws Exception {
        MediaCodecList list = new MediaCodecList(MediaCodecList.ALL_CODECS);
        JSONArray arr = new JSONArray();
        Map<String, String> summary = new HashMap<>();
        for (MediaCodecInfo ci : list.getCodecInfos()) {
            if (ci.isEncoder()) continue;
            boolean hw;
            if (Build.VERSION.SDK_INT >= 29) hw = ci.isHardwareAccelerated();
            else { String n = ci.getName().toLowerCase(Locale.ROOT); hw = !(n.startsWith("omx.google.") || n.startsWith("c2.android.") || n.contains("ffmpeg") || n.contains(".sw.")); }
            for (String type : ci.getSupportedTypes()) {
                JSONObject c = new JSONObject().put("name", ci.getName()).put("type", type).put("hw", hw);
                try {
                    MediaCodecInfo.CodecCapabilities cap = ci.getCapabilitiesForType(type);
                    JSONArray pl = new JSONArray();
                    for (MediaCodecInfo.CodecProfileLevel p : cap.profileLevels) pl.put(p.profile + "/" + p.level);
                    c.put("profiles", pl);
                    MediaCodecInfo.VideoCapabilities vc = cap.getVideoCapabilities();
                    if (vc != null) {
                        c.put("maxW", vc.getSupportedWidths().getUpper()).put("maxH", vc.getSupportedHeights().getUpper())
                         .put("uhd30", vc.isSizeSupported(3840, 2160) && vc.areSizeAndRateSupported(3840, 2160, 30))
                         .put("uhd60", vc.isSizeSupported(3840, 2160) && vc.areSizeAndRateSupported(3840, 2160, 60))
                         .put("fhd60", vc.areSizeAndRateSupported(1920, 1080, 60));
                        boolean tenBit = false;
                        for (MediaCodecInfo.CodecProfileLevel p : cap.profileLevels) {
                            if (type.equals("video/hevc") && (p.profile == 2 || p.profile == 4096 || p.profile == 8192)) tenBit = true;
                            if (type.equals("video/x-vnd.on2.vp9") && p.profile >= 4) tenBit = true;
                            if (type.equals("video/av01") && p.profile >= 2) tenBit = true;
                        }
                        c.put("tenBitHdr", tenBit);
                        if (hw) {
                            String key = type.replace("video/", "");
                            String val = (vc.isSizeSupported(3840, 2160) ? (c.optBoolean("uhd60") ? "4K60" : "4K30") : vc.getSupportedHeights().getUpper() + "p") + (tenBit ? " + 10-bit/HDR" : "");
                            String old = summary.get(key);
                            if (old == null || val.length() > old.length()) summary.put(key, val);
                        }
                    }
                } catch (Exception ignored) {}
                arr.put(c);
            }
        }
        out.put("codecs", arr);
        head("Video die de tv in hardware afspeelt (licht en vloeiend)");
        String[][] names = {{"avc", "H.264"}, {"hevc", "H.265 / HEVC"}, {"x-vnd.on2.vp9", "VP9 (YouTube)"}, {"av01", "AV1"}, {"dolby-vision", "Dolby Vision"}, {"mpeg2", "MPEG-2"}, {"x-vnd.on2.vp8", "VP8"}};
        for (String[] n : names) kv(n[1], summary.containsKey(n[0]) ? summary.get(n[0]) : "nee (alleen software of niet)");
        if (!summary.containsKey("hevc")) hints.add("Geen HEVC in hardware: kies bij je IPTV-provider H.264-streams, anders hapert 4K/HEVC.");
        if (!summary.containsKey("av01")) hints.add("Geen AV1-hardware: YouTube kan op hoge resolutie zwaar zijn; dat is normaal voor dit toestel.");
    }

    private void audio() throws Exception {
        JSONArray arr = new JSONArray(); List<String> pass = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 23) {
            AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)) {
                JSONArray enc = new JSONArray();
                for (int e : d.getEncodings()) {
                    String n = e == 5 ? "AC3 (Dolby Digital)" : e == 6 ? "E-AC3 (DD+)" : e == 7 ? "DTS" : e == 8 ? "DTS-HD" : e == 14 ? "Dolby TrueHD" : e == 17 ? "AC4" : e == 18 ? "Dolby Atmos (E-AC3-JOC)" : null;
                    enc.put(n != null ? n : String.valueOf(e));
                    if (n != null && !pass.contains(n)) pass.add(n);
                }
                arr.put(new JSONObject().put("type", d.getType()).put("name", String.valueOf(d.getProductName())).put("encodings", enc));
            }
        }
        out.put("audioOutputs", arr);
        head("Geluid");
        kv("Doorgeven naar versterker", pass.isEmpty() ? "niets gemeld (alleen stereo/PCM)" : android.text.TextUtils.join(", ", pass));
    }

    private void network() throws Exception {
        JSONObject n = new JSONObject();
        String kind = "?"; int down = 0;
        ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (Build.VERSION.SDK_INT >= 23) {
            Network net = cm.getActiveNetwork();
            NetworkCapabilities nc = net == null ? null : cm.getNetworkCapabilities(net);
            if (nc != null) {
                kind = nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ? "kabel (ethernet)" : nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "wifi" : "anders";
                down = nc.getLinkDownstreamBandwidthKbps();
            }
        } else if (cm.getActiveNetworkInfo() != null) kind = cm.getActiveNetworkInfo().getTypeName();
        n.put("type", kind).put("downKbps", down);
        head("Netwerk");
        kv("Verbinding", kind);
        if (kind.equals("wifi")) {
            WifiManager wm = (WifiManager) ctx.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            WifiInfo wi = wm.getConnectionInfo();
            int freq = Build.VERSION.SDK_INT >= 21 ? wi.getFrequency() : 0;
            n.put("linkMbps", wi.getLinkSpeed()).put("freqMHz", freq).put("rssi", wi.getRssi());
            kv("Wifi", (freq > 4900 ? "5 GHz" : freq > 0 ? "2,4 GHz" : "?") + ", " + wi.getLinkSpeed() + " Mbit/s, signaal " + wi.getRssi() + " dBm");
            if (freq > 0 && freq < 4900) hints.add("Wifi op 2,4 GHz: kies het 5 GHz-netwerk van je router (of een kabel) voor stabielere 4K/IPTV.");
            if (wi.getRssi() < -70) hints.add("Zwak wifi-signaal (" + wi.getRssi() + " dBm): streams kunnen haperen. Kabel of dichter bij de router helpt.");
        }
        out.put("network", n);
    }

    private void settings() throws Exception {
        ContentResolver cr = ctx.getContentResolver();
        JSONObject s = new JSONObject();
        float wa = Settings.Global.getFloat(cr, Settings.Global.WINDOW_ANIMATION_SCALE, 1f);
        float ta = Settings.Global.getFloat(cr, Settings.Global.TRANSITION_ANIMATION_SCALE, 1f);
        float aa = Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        int dev = Settings.Global.getInt(cr, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0);
        int adb = Settings.Global.getInt(cr, Settings.Global.ADB_ENABLED, 0);
        String saver = Settings.Secure.getString(cr, "screensaver_components");
        int off = Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, -1);
        String ime = Settings.Secure.getString(cr, Settings.Secure.DEFAULT_INPUT_METHOD);
        s.put("windowAnim", wa).put("transitionAnim", ta).put("animatorAnim", aa).put("developerOptions", dev).put("adb", adb)
         .put("screensaver", saver).put("screenOffMs", off).put("keyboard", ime);
        if (Build.VERSION.SDK_INT >= 29) s.put("thermal", ((PowerManager) ctx.getSystemService(Context.POWER_SERVICE)).getCurrentThermalStatus());
        out.put("settings", s);
        head("Instellingen");
        kv("Animaties (venster/overgang/duur)", wa + " / " + ta + " / " + aa);
        kv("Ontwikkelaarsopties", dev == 1 ? "aan" : "uit");
        kv("USB/netwerk-foutopsporing (ADB)", adb == 1 ? "aan" : "uit");
        kv("Screensaver", saver == null ? "?" : saver);
        kv("Toetsenbord", ime == null ? "?" : ime);
        if (wa >= 1f || ta >= 1f || aa >= 1f) hints.add("Animaties staan op normaal: via Ontwikkelaarsopties alle drie op 0,5x zetten voelt de tv direct sneller.");
    }

    private void features() throws Exception {
        JSONArray arr = new JSONArray(); List<String> list = new ArrayList<>();
        for (FeatureInfo f : pm.getSystemAvailableFeatures()) if (f.name != null) list.add(f.name);
        Collections.sort(list); for (String f : list) arr.put(f);
        out.put("features", arr);
        head("Soort toestel");
        kv("Android TV (leanback)", list.contains("android.software.leanback") ? "ja" : "nee");
        kv("HDMI-CEC", list.contains("android.hardware.hdmi.cec") ? "ja" : "nee/onbekend");
        kv("Live-tv-tuner (TIF)", list.contains("android.software.live_tv") ? "ja" : "nee");
    }

    private boolean usageAccess() {
        try {
            AppOpsManager ao = (AppOpsManager) ctx.getSystemService(Context.APP_OPS_SERVICE);
            return ao.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.getPackageName()) == AppOpsManager.MODE_ALLOWED;
        } catch (Throwable t) { return false; }
    }

    private void apps() throws Exception {
        boolean usage = usageAccess();
        Map<String, UsageStats> used = new HashMap<>();
        if (usage) {
            UsageStatsManager um = (UsageStatsManager) ctx.getSystemService(Context.USAGE_STATS_SERVICE);
            long now = System.currentTimeMillis();
            List<UsageStats> l = um.queryUsageStats(UsageStatsManager.INTERVAL_BEST, now - 365L * 86400000L, now);
            if (l != null) for (UsageStats u : l) {
                UsageStats o = used.get(u.getPackageName());
                if (o == null || u.getLastTimeUsed() > o.getLastTimeUsed()) used.put(u.getPackageName(), u);
            }
        }
        StorageStatsManager ssm = Build.VERSION.SDK_INT >= 26 ? (StorageStatsManager) ctx.getSystemService(Context.STORAGE_STATS_SERVICE) : null;

        JSONArray arr = new JSONArray();
        List<ApplicationInfo> all = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        long now = System.currentTimeMillis();
        int user = 0, sys = 0, sysUpd = 0, disabled = 0, autostartUser = 0, unused90 = 0;
        List<String[]> big = new ArrayList<>(), unusedList = new ArrayList<>(), auto = new ArrayList<>();
        for (ApplicationInfo ai : all) {
            JSONObject a = new JSONObject();
            String pkg = ai.packageName;
            boolean isSys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0, upd = (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
            String label = String.valueOf(ai.loadLabel(pm));
            a.put("pkg", pkg).put("label", label).put("system", isSys).put("updatedSystem", upd).put("enabled", ai.enabled);
            if (isSys) sys++; else user++;
            if (upd) sysUpd++;
            if (!ai.enabled) disabled++;
            boolean boot = false; int perms = 0;
            try {
                PackageInfo pi = pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS);
                a.put("version", pi.versionName).put("installed", date(pi.firstInstallTime)).put("updated", date(pi.lastUpdateTime));
                if (pi.requestedPermissions != null) { perms = pi.requestedPermissions.length; for (String p : pi.requestedPermissions) if ("android.permission.RECEIVE_BOOT_COMPLETED".equals(p)) boot = true; }
            } catch (Throwable ignored) {}
            a.put("autostart", boot).put("permissions", perms);
            try { a.put("installer", pm.getInstallerPackageName(pkg)); } catch (Throwable ignored) {}
            boolean tvLaunch = false, launch = false;
            try { tvLaunch = Build.VERSION.SDK_INT >= 21 && pm.getLeanbackLaunchIntentForPackage(pkg) != null; launch = pm.getLaunchIntentForPackage(pkg) != null; } catch (Throwable ignored) {}
            a.put("tvApp", tvLaunch).put("launchable", tvLaunch || launch);
            long apk = 0; try { apk = new File(ai.sourceDir).length(); } catch (Throwable ignored) {}
            long data = -1, cache = -1, appB = apk;
            if (ssm != null && usage) {
                try {
                    StorageStats st = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, pkg, Process.myUserHandle());
                    appB = st.getAppBytes(); data = st.getDataBytes(); cache = st.getCacheBytes();
                } catch (Throwable ignored) {}
            }
            a.put("apkBytes", apk).put("appBytes", appB).put("dataBytes", data).put("cacheBytes", cache);
            UsageStats u = used.get(pkg);
            long last = u == null ? 0 : u.getLastTimeUsed();
            if (usage) a.put("lastUsed", date(last)).put("foregroundMin", u == null ? 0 : u.getTotalTimeInForeground() / 60000);
            arr.put(a);

            long total = appB + Math.max(0, data);
            if (!isSys || upd) big.add(new String[]{String.valueOf(total), label + " (" + pkg + ")" + (data >= 0 ? " — app " + gb(appB) + ", data " + gb(data) + ", cache " + gb(cache) : " — " + gb(apk))});
            if (boot && !isSys) { autostartUser++; auto.add(new String[]{label, pkg}); }
            if (usage && (tvLaunch || launch) && (last == 0 || now - last > 90L * 86400000L) && ai.enabled) {
                unused90++; unusedList.add(new String[]{label, pkg + (isSys ? " [vooraf geïnstalleerd]" : "")});
            }
        }
        out.put("apps", arr).put("usageAccess", usage);

        head("Apps");
        kv("Totaal", all.size() + " (" + user + " zelf geïnstalleerd, " + sys + " vooraf geïnstalleerd waarvan " + sysUpd + " bijgewerkt, " + disabled + " uitgeschakeld)");
        if (!usage) line("Let op: 'Gebruikstoegang' staat uit, dus groottes van gegevens/cache en 'laatst gebruikt' ontbreken. Zet het aan in TV-Scan en scan opnieuw.");
        Collections.sort(big, (x, y) -> Long.compare(Long.parseLong(y[0]), Long.parseLong(x[0])));
        line("\nGrootste apps:");
        for (int i = 0; i < Math.min(15, big.size()); i++) line(String.format(Locale.ROOT, "  %-9s %s", gb(Long.parseLong(big.get(i)[0])), big.get(i)[1]));
        line("\nZelf geïnstalleerde apps die automatisch opstarten (" + autostartUser + "):");
        for (String[] x : auto) line("  " + x[0] + " (" + x[1] + ")");
        if (usage) {
            line("\nApps met een icoon die 90+ dagen niet gebruikt zijn (" + unused90 + "):");
            for (String[] x : unusedList) line("  " + x[0] + " (" + x[1] + ")");
            if (unused90 > 0) hints.add(unused90 + " apps zijn al 90+ dagen niet gebruikt: kandidaten om te verwijderen of uit te schakelen.");
        }
        if (autostartUser > 5) hints.add(autostartUser + " zelf geïnstalleerde apps starten automatisch op: dat kost geheugen na elke herstart.");
    }
}
