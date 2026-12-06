package ro.cluj1313.notis;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.widget.RemoteViews;
import java.io.File;
import java.io.FileOutputStream;

/** Home-screen QR: one code, big enough to scan, no other data. */
public class QrWidget extends AppWidgetProvider {
    static File file(Context c) { return new File(c.getFilesDir(), "qrwidget.png"); }
    static void save(Context c, String name, byte[] png) {
        try { FileOutputStream o = new FileOutputStream(file(c)); o.write(png); o.close(); } catch (Exception ignored) {}
        c.getSharedPreferences("qr_widget", 0).edit().putString("name", name == null ? "" : name).apply();
        refresh(c);
    }
    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, QrWidget.class));
        if (ids != null && ids.length > 0) new QrWidget().onUpdate(c, m, ids);
    }
    static String pin(Context c) {
        refresh(c);
        if (Build.VERSION.SDK_INT < 26) return "saved";
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (!m.isRequestPinAppWidgetSupported()) return "saved";
        m.requestPinAppWidget(new ComponentName(c, QrWidget.class), null, null);
        return "ask";
    }
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        byte[] png = null;
        try { png = java.nio.file.Files.readAllBytes(file(c).toPath()); } catch (Exception ignored) {}
        String name = c.getSharedPreferences("qr_widget", 0).getString("name", "QR");
        for (int id : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.qr_widget);
            if (png != null && png.length > 32) v.setImageViewBitmap(R.id.q_img, BitmapFactory.decodeByteArray(png, 0, png.length));
            v.setTextViewText(R.id.q_name, name == null || name.isEmpty() ? "QR" : name);
            v.setOnClickPendingIntent(R.id.q_root, NotisWidget.openApp(c, 880000 + id, ""));
            m.updateAppWidget(id, v);
        }
    }
}
