package ro.cluj1313.notis;

import android.content.Intent;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.JavascriptInterface;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** window.NotisNative inside the WebView */
final class Bridge {
    private final Context ctx;
    Bridge(Context c) { ctx = c.getApplicationContext(); }

    /** Quick record share: writes cache/cam/rec-<ts>.<ext> and opens the share sheet with a one-off read grant (CamProvider). */
    @JavascriptInterface public boolean shareAudio(String b64, String ext, String title) { if (!MainActivity.trusted || b64 == null || b64.isEmpty()) return false;
        String e = ext == null ? "" : ext.toLowerCase(java.util.Locale.ROOT); if (!(e.equals("m4a") || e.equals("webm") || e.equals("ogg"))) return false;
        final android.app.Activity a = MainActivity.cur; final Context c = a != null ? a : ctx;
        try { File d = new File(ctx.getCacheDir(), "cam"); d.mkdirs();
            File[] old = d.listFiles(); if (old != null) for (File o : old) if (o.getName().startsWith("rec-") && System.currentTimeMillis() - o.lastModified() > 3600000L) o.delete();
            String n = "rec-" + System.currentTimeMillis() + "." + e; if (CamProvider.safe(n) == null) return false;
            byte[] b = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
            try (FileOutputStream os = new FileOutputStream(new File(d, n))) { os.write(b); }
            Uri u = Uri.parse("content://" + ctx.getPackageName() + ".cam/" + n);
            Intent s = new Intent(Intent.ACTION_SEND).setType(CamProvider.type(n)).putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (title != null && title.length() > 0) s.putExtra(Intent.EXTRA_SUBJECT, title);
            s.setClipData(android.content.ClipData.newRawUri(n, u));
            Intent go = Intent.createChooser(s, title).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); if (a == null) go.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            final Intent fg = go; if (a != null) a.runOnUiThread(() -> { try { a.startActivity(fg); } catch (Exception ignored) {} }); else c.startActivity(fg);
            return true;
        } catch (Exception ex) { return false; }
    }
    /** v189: backup share: writes cache/cam/<notis-backup-*.json> and opens the system share sheet (WhatsApp etc.) with a one-off read grant. Content never logged. */
    @JavascriptInterface public boolean shareFile(String name, String content, String title) { if (!MainActivity.trusted || name == null || content == null) return false;
        String n = name.replaceAll("[^0-9A-Za-z_.-]", "-"); if (CamProvider.safe(n) == null || !n.endsWith(".json")) return false;
        final android.app.Activity a = MainActivity.cur; final Context c = a != null ? a : ctx;
        try { File d = new File(ctx.getCacheDir(), "cam"); d.mkdirs();
            File[] old = d.listFiles(); if (old != null) for (File o : old) if (o.getName().startsWith("notis-backup-") && System.currentTimeMillis() - o.lastModified() > 3600000L) o.delete();
            try (FileOutputStream os = new FileOutputStream(new File(d, n))) { os.write(content.getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
            Uri u = Uri.parse("content://" + ctx.getPackageName() + ".cam/" + n);
            Intent s = new Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (title != null && title.length() > 0) { s.putExtra(Intent.EXTRA_SUBJECT, title); s.putExtra(Intent.EXTRA_TITLE, title); }
            s.setClipData(android.content.ClipData.newRawUri(n, u));
            Intent go = Intent.createChooser(s, title).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); if (a == null) go.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            final Intent fg = go; if (a != null) a.runOnUiThread(() -> { try { a.startActivity(fg); } catch (Exception ignored) {} }); else c.startActivity(fg);
            return true;
        } catch (Exception ex) { return false; }
    }
    /** v230: Parole 📤 — share one (already decrypted by the user's request) JPEG through the system share sheet. Temp file cache/cam/pwshare-<ts>.jpg, one-off read grant (CamProvider); older pwshare files are wiped on every call and by shareClean() when the vault locks. Content never logged. */
    @JavascriptInterface public boolean shareImage(String b64, String title, String text) { if (!MainActivity.trusted || b64 == null || b64.isEmpty() || b64.length() > 20000000) return false;
        final android.app.Activity a = MainActivity.cur; final Context c = a != null ? a : ctx;
        try { File d = new File(ctx.getCacheDir(), "cam"); d.mkdirs(); wipeShare(300000L);
            String n = "pwshare-" + System.currentTimeMillis() + ".jpg"; if (CamProvider.safe(n) == null) return false;
            byte[] b = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
            try (FileOutputStream os = new FileOutputStream(new File(d, n))) { os.write(b); }
            Uri u = Uri.parse("content://" + ctx.getPackageName() + ".cam/" + n);
            Intent s = new Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (title != null && title.length() > 0) s.putExtra(Intent.EXTRA_SUBJECT, title);
            if (text != null && text.length() > 0) s.putExtra(Intent.EXTRA_TEXT, text);
            s.setClipData(android.content.ClipData.newRawUri(n, u));
            Intent go = Intent.createChooser(s, title).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); if (a == null) go.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            final Intent fg = go; if (a != null) a.runOnUiThread(() -> { try { a.startActivity(fg); } catch (Exception ignored) {} }); else c.startActivity(fg);
            return true;
        } catch (Exception ex) { return false; }
    }
    /** v230: text share that always shows the system chooser (shareText prefers WhatsApp directly — not wanted for vault entries). */
    @JavascriptInterface public boolean shareTextChooser(String text, String title) { if (!MainActivity.trusted || text == null || text.isEmpty() || text.length() > 20000) return false;
        final android.app.Activity a = MainActivity.cur; final Context c = a != null ? a : ctx;
        try { Intent s = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
            if (title != null && title.length() > 0) s.putExtra(Intent.EXTRA_SUBJECT, title);
            final Intent go = Intent.createChooser(s, title); if (a == null) go.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            if (a != null) a.runOnUiThread(() -> { try { a.startActivity(go); } catch (Exception ignored) {} }); else c.startActivity(go);
            return true;
        } catch (Exception ex) { return false; }
    }
    @JavascriptInterface public void shareClean() { if (!MainActivity.trusted) return; wipeShare(120000L); }
    private void wipeShare(long minAge) { try { File[] old = new File(ctx.getCacheDir(), "cam").listFiles(); if (old != null) for (File o : old) if (o.getName().startsWith("pwshare-") && System.currentTimeMillis() - o.lastModified() > minAge) o.delete(); } catch (Exception ignored) {} }
    @JavascriptInterface public void shareText(String text, String title) { if (!MainActivity.trusted || text == null) return;
        final android.app.Activity a = MainActivity.cur; final Context c = a != null ? a : ctx;
        Intent s = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
        if (title != null && title.length() > 0) s.putExtra(Intent.EXTRA_SUBJECT, title);
        Intent go = null;
        for (String pk : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
            Intent w = new Intent(s).setPackage(pk);
            if (w.resolveActivity(ctx.getPackageManager()) != null) { go = w; break; }
        }
        if (go == null) go = Intent.createChooser(s, title);
        if (a == null) go.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        final Intent fin = go;
        Runnable r = () -> { try { c.startActivity(fin); } catch (Exception e) { try { Intent ch = Intent.createChooser(s, title); if (a == null) ch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(ch); } catch (Exception ignored) {} } };
        if (a != null) a.runOnUiThread(r); else r.run();
    }
    /* 2.3.3: launcher icon choice via activity-alias (one enabled at a time) */
    /* 2.4.9: Setări › Sunet alarmă */
    @JavascriptInterface public String listAlarmSounds() { if (!MainActivity.trusted) return "{}"; return AlarmSound.list(ctx); }
    @JavascriptInterface public void setAlarmSound(String k, String name) { if (!MainActivity.trusted || k == null) return; if (!(k.equals("default") || k.startsWith("b:") || k.startsWith("u:"))) return; AlarmSound.set(ctx, k, name == null ? "" : name); }
    @JavascriptInterface public void previewAlarmSound(String k) { if (!MainActivity.trusted) return; if (k == null || k.isEmpty()) AlarmSound.stop(); else AlarmSound.play(ctx, k, false, 8000, true); }
    /* 2.18.0: Volum alarmă (0..100, default 60), Sună și în modul silențios (default off), Test, and what native already rang */
    @JavascriptInterface public int alarmVol() { if (!MainActivity.trusted) return 60; return AlarmSound.vol(ctx); }
    @JavascriptInterface public void setAlarmVol(int v) { if (!MainActivity.trusted) return; AlarmSound.setVol(ctx, v); }
    @JavascriptInterface public boolean alarmSilent() { if (!MainActivity.trusted) return false; return AlarmSound.silentOk(ctx); }
    @JavascriptInterface public void setAlarmSilent(boolean on) { if (!MainActivity.trusted) return; AlarmSound.setSilentOk(ctx, on); }
    @JavascriptInterface public void testAlarm() { if (!MainActivity.trusted) return; AlarmSound.play(ctx, null, false, 6000, true); }
    @JavascriptInterface public int ringMode() { if (!MainActivity.trusted) return 0; return AlarmSound.mode(ctx); }
    @JavascriptInterface public String alarmHandled(String nid) { if (!MainActivity.trusted || nid == null) return "{}";
        String f = Store.get(ctx, "fired_" + nid), z = Store.get(ctx, "snz_" + nid); long zs = 0; if (z != null) try { int k = z.indexOf('\n'); zs = Long.parseLong(k < 0 ? z : z.substring(0, k)); } catch (Exception ignored) {}
        return "{\"fired\":" + (f == null ? "0" : f.replaceAll("[^0-9]", "")) + ",\"snz\":" + zs + "}"; }
    @JavascriptInterface public void ringStart() { if (!MainActivity.trusted) return; AlarmSound.play(ctx, null, true, 180000); }
    @JavascriptInterface public void ringStop() { if (!MainActivity.trusted) return; AlarmSound.stop(); }
    @JavascriptInterface public boolean pickPhoneAlarmSound() { MainActivity m = MainActivity.cur; if (!MainActivity.trusted || m == null) return false; m.runOnUiThread(m::pickAlarmSound); return true; }
    @JavascriptInterface public boolean pickAlarmFile() { MainActivity m = MainActivity.cur; if (!MainActivity.trusted || m == null) return false; m.runOnUiThread(m::pickAlarmFile); return true; }
    @JavascriptInterface public String iconGet() { if (!MainActivity.trusted) return ""; return IconSwitch.get(ctx); }
    @JavascriptInterface public boolean iconSet(String k) { if (!MainActivity.trusted) return false; return IconSwitch.set(ctx, k); }
    /* 2.5.6: biometric unlock for PIN prompts (never for the creator menu) */
    /* v174: loyalty card shown to the cashier: full brightness while shown, then back to the system value (-1) */
    @JavascriptInterface public void bright(float v) { final MainActivity m = MainActivity.cur; if (!MainActivity.trusted || m == null) return; final float x = (v < 0 || v > 1) ? -1f : v; m.runOnUiThread(() -> { android.view.WindowManager.LayoutParams lp = m.getWindow().getAttributes(); lp.screenBrightness = x; m.getWindow().setAttributes(lp); }); }
    @JavascriptInterface public void secure(boolean on) { final MainActivity m = MainActivity.cur; if (!MainActivity.trusted || m == null) return; m.runOnUiThread(() -> { if (on) m.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE); else m.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE); }); }
    private static final android.os.Handler CLIPH = new android.os.Handler(android.os.Looper.getMainLooper());
    private static final Runnable CLIPR = () -> clipWipe();
    private static Context CLIPC;
    private static void clipWipe() { try { android.content.ClipboardManager cm = (android.content.ClipboardManager) CLIPC.getSystemService(Context.CLIPBOARD_SERVICE); if (cm == null) return; if (Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip(); else cm.setPrimaryClip(android.content.ClipData.newPlainText("", "")); } catch (Throwable t) {} }
    @JavascriptInterface public boolean clipSet(String text, boolean sens, int ms) { if (!MainActivity.trusted || text == null || text.length() > 4096) return false;
        CLIPC = ctx.getApplicationContext(); final int d = Math.max(0, Math.min(ms, 600000));
        CLIPH.post(() -> { try { android.content.ClipboardManager cm = (android.content.ClipboardManager) CLIPC.getSystemService(Context.CLIPBOARD_SERVICE); if (cm == null) return;
            android.content.ClipData cd = android.content.ClipData.newPlainText("Notis", text);
            if (sens) { android.os.PersistableBundle b = new android.os.PersistableBundle(); b.putBoolean(Build.VERSION.SDK_INT >= 33 ? android.content.ClipDescription.EXTRA_IS_SENSITIVE : "android.content.extra.IS_SENSITIVE", true); cd.getDescription().setExtras(b); }
            cm.setPrimaryClip(cd); CLIPH.removeCallbacks(CLIPR); if (d > 0) CLIPH.postDelayed(CLIPR, d); } catch (Throwable t) {} });
        return true; }
    @JavascriptInterface public void clipClear() { if (!MainActivity.trusted) return; CLIPC = ctx.getApplicationContext(); CLIPH.removeCallbacks(CLIPR); CLIPH.post(Bridge::clipWipe); }
    @JavascriptInterface public boolean bioAvail() { if (!MainActivity.trusted) return false; return BioLock.avail(ctx); }
    @JavascriptInterface public boolean bioHas(String k) { if (!MainActivity.trusted) return false; return BioLock.has(ctx, k); }
    @JavascriptInterface public void bioSave(String k, String pin) { if (!MainActivity.trusted) return; BioLock.save(ctx, k, pin); }
    /* 2.16.2: same as bioSave but reports a status; the old void bioSave made JS always see "Eroare" */
    @JavascriptInterface public String bioSaveR(String k, String pin) { if (!MainActivity.trusted) return "untrusted"; return BioLock.save(ctx, k, pin); }
    @JavascriptInterface public int bioWhy() { if (!MainActivity.trusted) return -3; return BioLock.why(ctx); }
    @JavascriptInterface public void bioDel(String k) { if (!MainActivity.trusted) return; BioLock.del(ctx, k); }
    @JavascriptInterface public void bioClear() { if (!MainActivity.trusted) return; BioLock.clear(ctx); }
    @JavascriptInterface public boolean bioAuth(String k, String title, String neg) { final MainActivity m = MainActivity.cur; if (!MainActivity.trusted || m == null || !BioLock.has(ctx, k)) return false; m.runOnUiThread(() -> BioLock.auth(m, k, title, neg)); return true; }
    /* 2.5.1 */
    @JavascriptInterface public void updCheck() { final MainActivity m = MainActivity.cur; if (!MainActivity.trusted || m == null) return; m.runOnUiThread(() -> { Store.sp(m).edit().putLong("updChk", 0).commit(); Updater.check(m, true); }); }
    @JavascriptInterface public void newsSet(boolean on, String lang) { if (!MainActivity.trusted) return; NewsReceiver.set(ctx, on, lang); }
    @JavascriptInterface public void newsSeen(String id) { if (!MainActivity.trusted) return; NewsReceiver.seen(ctx, id); }
    @JavascriptInterface public boolean isNative() { if (!MainActivity.trusted) return false; return true; }
    @JavascriptInterface public void leave() { if (!MainActivity.trusted) return; final MainActivity m = MainActivity.cur; if (m == null) return; m.runOnUiThread(() -> { if (android.os.Build.VERSION.SDK_INT >= 21) m.finishAndRemoveTask(); else m.finishAffinity(); }); }
    @JavascriptInterface public String pinQr(String name, String b64) { if (!MainActivity.trusted || b64 == null || b64.length() > 2500000) return "";
        byte[] png; try { png = Base64.decode(b64, Base64.DEFAULT); } catch (Exception e) { return ""; }
        if (png == null || png.length < 32) return "";
        QrWidget.save(ctx, name == null ? "QR" : name, png);
        if (android.os.Build.VERSION.SDK_INT >= 26 && android.appwidget.AppWidgetManager.getInstance(ctx).isRequestPinAppWidgetSupported()) {
            final MainActivity m = MainActivity.cur; if (m != null) m.runOnUiThread(() -> QrWidget.pin(m)); return "ask"; }
        return "saved";
    }
    /* store cards for the home-screen list; kept after the vault locks so a cashier can scan */
    @JavascriptInterface public void saveLoy(String json) { if (!MainActivity.trusted || json == null || json.length() > 4000000) return;
        try {
            JSONArray a = new JSONObject(json).optJSONArray("rows"); if (a == null) a = new JSONArray();
            File dir = new File(ctx.getFilesDir(), "loy"); if (!dir.isDirectory() && !dir.mkdirs()) return;
            JSONArray slim = new JSONArray(); java.util.HashSet<String> keep = new java.util.HashSet<>();
            for (int i = 0; i < a.length() && i < 40; i++) {
                JSONObject r = a.optJSONObject(i); if (r == null) continue;
                String id = r.optString("id").replaceAll("[^A-Za-z0-9_\\-]", ""); if (id.length() == 0) continue;
                boolean locked = r.optInt("lock") == 1;
                String png = r.optString("png");
                if (!locked && png.length() > 0 && png.length() < 200000) {
                    byte[] b = Base64.decode(png, Base64.DEFAULT);
                    if (b != null && b.length > 32) { FileOutputStream o = new FileOutputStream(new File(dir, id + ".png")); o.write(b); o.close(); }
                    keep.add(id);
                } else if (!locked) keep.add(id);
                JSONObject s = new JSONObject().put("id", id).put("n", r.optString("n").length() > 40 ? r.optString("n").substring(0, 40) : r.optString("n")).put("cat", r.optString("cat")).put("lock", locked ? 1 : 0);
                if (!locked) s.put("code", r.optString("code")).put("fmt", r.optString("fmt"));
                slim.put(s);
            }
            File[] old = dir.listFiles();
            if (old != null) for (File f : old) { String n = f.getName(); if (n.endsWith(".png") && !keep.contains(n.substring(0, n.length() - 4))) f.delete(); }
            ctx.getSharedPreferences("loy_widget", 0).edit().putString("rows", slim.toString()).commit();
            LoyWidget.refresh(ctx);
        } catch (Exception ignored) {}
    }
    @JavascriptInterface public String version() { if (!MainActivity.trusted) return ""; try { return ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0).versionName; } catch (Exception e) { return ""; } }
    /* 2.22.0: install source for the anonymous counter (apk|play) */
    @JavascriptInterface public boolean isPlay() { return BuildConfig.PLAY; }

    /* 2.5.0: display settings mirrored in native prefs (committed to disk at once) so app updates can't roll them back */
    private static final java.util.Set<String> UIK = new java.util.HashSet<>(java.util.Arrays.asList("ns_nrowpad", "ns_sidemg", "ns_bgk", "ns_cardop", "ns_cardcol", "ns_bg", "ns_bgcol", "ns_theme", "ns_tabst", "ns_newssize", "ns_tabcol", "ns_font", "ns_ssaver", "ns_ssspd", "ns_tipoff", "ns_tipseen", "ns_tipi", "ns_labels"));
    private android.content.SharedPreferences ui() { return ctx.getApplicationContext().getSharedPreferences("notis_ui", Context.MODE_PRIVATE); }
    @JavascriptInterface public void prefSet(String k, String v) { if (!MainActivity.trusted || k == null || !UIK.contains(k)) return; if (v != null && v.length() > 20000) return;
        android.content.SharedPreferences.Editor e = ui().edit(); if (v == null) e.remove(k); else e.putString(k, v); e.commit(); }
    @JavascriptInterface public String prefGetAll() { if (!MainActivity.trusted) return "{}";
        org.json.JSONObject o = new org.json.JSONObject(); for (java.util.Map.Entry<String, ?> en : ui().getAll().entrySet()) if (UIK.contains(en.getKey()) && en.getValue() instanceof String) try { o.put(en.getKey(), en.getValue()); } catch (Exception ignored) {}
        return o.toString(); }
    @JavascriptInterface public void saveSnapshot(String json) { if (!MainActivity.trusted) return;
        Store.saveSnapshot(ctx, json);
        NotisWidget.refreshAll(ctx);
        Scheduler.rescheduleAll(ctx);
    }
    /** 2.2.3: alarm permissions. ask=true: request notifications / open the exact-alarm or notification settings when missing.
     *  returns "ok", "notif" (notifications blocked) or "exact" (exact alarms denied) */
    @JavascriptInterface public String alarmPerms(boolean ask) { if (!MainActivity.trusted) return "";
        String st = MainActivity.alarmState(ctx);
        if (ask && !st.equals("ok") && MainActivity.cur != null) MainActivity.cur.fixAlarmPerms(st);
        return st;
    }
    @JavascriptInterface public boolean isXiaomi() { String m = (android.os.Build.MANUFACTURER + " " + android.os.Build.BRAND).toLowerCase(); return m.contains("xiaomi") || m.contains("redmi") || m.contains("poco"); }
    /** Xiaomi/HyperOS "Autostart" screen (alarms of apps without it may be dropped when the app is closed); falls back to app details */
    @JavascriptInterface public boolean openUri(String u) { if (!MainActivity.trusted || u == null) return false;
        return MainActivity.openExt(MainActivity.cur != null ? MainActivity.cur : ctx, u); }
    @JavascriptInterface public boolean openAutostart() { if (!MainActivity.trusted) return false;
        android.content.Intent i = new android.content.Intent().setClassName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        try { ctx.startActivity(i); return true; } catch (Exception e) {
            try { ctx.startActivity(new android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + ctx.getPackageName())).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); return true; } catch (Exception e2) { return false; } }
    }
    @JavascriptInterface public void setLang(String l) { if (!MainActivity.trusted) return;
        if (Tr.setLang(ctx, l)) { AlarmReceiver.channel(ctx); NotisWidget.refreshAll(ctx); }
    }
    /* v144 CRM import from phone contacts: asks READ_CONTACTS only now; result (JSON array or null) goes to window.__contacts */
    @JavascriptInterface public String contactsPick() { if (!MainActivity.trusted) return "err:untrusted";
        MainActivity a = MainActivity.cur; if (a == null) return "err:noactivity";
        if (ctx.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) { a.askContacts(); return "perm"; }
        a.contactsDeliver(); return "ok";
    }
    /* v146 CRM search in the phone agenda without importing: filtered lookup (name or number), max lim contacts; "perm" if not granted (never prompts) */
    @JavascriptInterface public String contactsSearch(String q, int lim) { if (!MainActivity.trusted) return "err:untrusted";
        if (ctx.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) return "perm";
        return Contacts.search(ctx, q, lim);
    }
    /* asks READ_CONTACTS for the agenda search; result goes to window.__ctPerm(true|false) */
    @JavascriptInterface public String contactsAsk() { if (!MainActivity.trusted) return "err:untrusted";
        MainActivity a = MainActivity.cur; if (a == null) return "err:noactivity";
        if (ctx.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED) return "ok";
        a.askContactsQ(); return "perm";
    }
    /* native recorder fallback (when WebView getUserMedia fails): "ok" | "perm" | "err:..." ; stop returns base64 AAC/m4a */
    @JavascriptInterface public String recStart() { if (!MainActivity.trusted) return "err:untrusted";
        if (ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            MainActivity a = MainActivity.cur; if (a == null) return "err:noactivity"; a.askMicForBridge(); return "perm"; }
        return NativeRec.start(new File(ctx.getCacheDir(), "rec.m4a"));
    }
    /* v115 dictation: "ok" | "perm" (result to window.__sttPerm) | "err:..." */
    @JavascriptInterface public String sttStart(final String lang) { if (!MainActivity.trusted) return "err:untrusted";
        final MainActivity a = MainActivity.cur; if (a == null) return "err:noactivity";
        if (ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) { a.askMicForStt(); return "perm"; }
        a.runOnUiThread(() -> NativeStt.start(a, lang)); return "ok";
    }
    @JavascriptInterface public void sttStop() { if (!MainActivity.trusted) return; MainActivity a = MainActivity.cur; if (a != null) a.runOnUiThread(NativeStt::stop); }
    @JavascriptInterface public String recStop() { if (!MainActivity.trusted) return ""; return NativeRec.stop(); }
    @JavascriptInterface public void recCancel() { if (!MainActivity.trusted) return; NativeRec.cancel(); }
    /* 2.2.0 system TTS in the app language */
    @JavascriptInterface public int ttsState() { if (!MainActivity.trusted) return -1; return NativeTts.state(ctx); }
    @JavascriptInterface public String ttsVoices(String lang) { if (!MainActivity.trusted) return "[]"; return NativeTts.voices(ctx, lang); }
    @JavascriptInterface public boolean ttsSpeak(String text, String voice, String lang, float rate, float pitch, String id) { if (!MainActivity.trusted) return false; return NativeTts.speak(ctx, text, voice, lang, rate, pitch, id); }
    @JavascriptInterface public void ttsStop() { if (!MainActivity.trusted) return; NativeTts.stop(); }
    @JavascriptInterface public boolean ttsInstall() { if (!MainActivity.trusted) return false; return NativeTts.openInstall(ctx); }
    @JavascriptInterface public String peekPending() { if (!MainActivity.trusted) return ""; return Store.peekPending(ctx); }
    @JavascriptInterface public void ackPending(int k) { if (!MainActivity.trusted) return; Store.ackPending(ctx, k); NotisWidget.refreshAll(ctx); Scheduler.rescheduleAll(ctx); }

    /* v57 automatic backups (before updates / migrations), private storage that survives app updates */
    @JavascriptInterface public boolean autoBackup(String id, String json) { if (!MainActivity.trusted) return false; return AutoBackup.write(ctx.getFilesDir(), id, json); }
    @JavascriptInterface public void autoBackupDone() { if (MainActivity.trusted) MainActivity.backupDone(); }
    @JavascriptInterface public String autoBackups() { if (!MainActivity.trusted) return "[]"; return AutoBackup.index(ctx.getFilesDir()); }
    @JavascriptInterface public String autoBackupGet(String id) { if (!MainActivity.trusted) return ""; return AutoBackup.read(ctx.getFilesDir(), id); }

    /* v208 silent weekly backup files (Downloads/Notis on Android 10+); write runs off the UI thread, result via weeklyState() */
    static volatile String WK_STATE = "";
    @JavascriptInterface public boolean weeklyWrite(final String name, final String json) { if (!MainActivity.trusted || !WeeklyBackup.validName(name) || json == null) return false;
        final Context c = ctx.getApplicationContext(); WK_STATE = "busy:" + name;
        new Thread(() -> { boolean ok = WeeklyBackup.write(c, name, json); WK_STATE = (ok ? "ok:" : "fail:") + name; }, "notis-weekly").start(); return true; }
    @JavascriptInterface public String weeklyState() { if (!MainActivity.trusted) return ""; return WK_STATE; }
    @JavascriptInterface public String weeklyList() { if (!MainActivity.trusted) return "{}"; return WeeklyBackup.index(ctx); }
    @JavascriptInterface public String weeklyGet(String name) { if (!MainActivity.trusted) return ""; return WeeklyBackup.read(ctx, name); }

    /** backup export: writes the JSON file into Downloads */
    @JavascriptInterface public boolean saveFile(String name, String content) { if (!MainActivity.trusted) return false;
        try {
            String safe = name.replaceAll("[^A-Za-z0-9._ -]", "_");
            byte[] data = content.getBytes(StandardCharsets.UTF_8);
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, safe);
                v.put(MediaStore.Downloads.MIME_TYPE, "application/json");
                v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri u = ctx.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (u == null) return false;
                try (OutputStream o = ctx.getContentResolver().openOutputStream(u)) { if (o == null) return false; o.write(data); }
                return true;
            } else {
                File d = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (!d.exists() && !d.mkdirs()) d = ctx.getExternalFilesDir(null);
                try (FileOutputStream o = new FileOutputStream(new File(d, safe))) { o.write(data); }
                return true;
            }
        } catch (Exception e) { return false; }
    }
}
