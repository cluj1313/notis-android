package ro.cluj1313.notis;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Store-card list. Tap a name to show the code large enough to scan. */
public class LoyWidget extends AppWidgetProvider {
    static JSONArray raw(Context c) {
        try { return new JSONArray(c.getSharedPreferences("loy_widget", 0).getString("rows", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }
    static List<JSONObject> rows(Context c) {
        List<JSONObject> o = new ArrayList<>();
        JSONArray a = raw(c);
        for (int i = 0; i < a.length(); i++) { JSONObject r = a.optJSONObject(i); if (r != null && r.optString("id").length() > 0) o.add(r); }
        return o;
    }
    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, LoyWidget.class));
        if (ids != null && ids.length > 0) new LoyWidget().onUpdate(c, m, ids);
        if (ids != null && ids.length > 0 && Build.VERSION.SDK_INT < 31) m.notifyAppWidgetViewDataChanged(ids, R.id.sw_list);
    }
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { for (int id : ids) draw(c, m, id); }
    static void draw(Context c, AppWidgetManager m, int id) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.sec_widget);
        try {
            Themes th = Themes.of("jad");
            v.setImageViewResource(R.id.sw_bg, th.bg);
            v.setInt(R.id.sw_bg, "setImageAlpha", 255);
            v.setInt(R.id.sw_line, "setColorFilter", th.line);
            v.setViewVisibility(R.id.sw_cfg, View.GONE);
            v.setTextColor(R.id.sw_title, th.title);
            v.setTextColor(R.id.sw_cnt, th.mut);
            v.setTextColor(R.id.sw_empty, th.mut);
            v.setTextViewTextSize(R.id.sw_title, TypedValue.COMPLEX_UNIT_SP, 16);
            List<JSONObject> items = rows(c);
            v.setTextViewText(R.id.sw_title, "🏷 " + c.getString(R.string.h_loy));
            v.setTextViewText(R.id.sw_cnt, items.isEmpty() ? "" : String.valueOf(items.size()));
            v.setTextViewText(R.id.sw_empty, c.getString(items.isEmpty() ? R.string.loy_empty : R.string.loy_empty));
            v.setOnClickPendingIntent(R.id.sw_title, NotisWidget.openApp(c, 740000 + id, ""));
            Intent svc = new Intent(c, WidgetService.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).putExtra("kind", "loy");
            svc.setData(Uri.parse("notis://widget/loy/" + id));
            if (Build.VERSION.SDK_INT >= 31) v.setRemoteAdapter(R.id.sw_list, WidgetService.loyItems(c));
            else v.setRemoteAdapter(R.id.sw_list, svc);
            v.setEmptyView(R.id.sw_list, R.id.sw_empty);
            int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            Intent t = new Intent(c, LoyShowActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NO_HISTORY)
                .setData(Uri.parse("notis://loy/" + id));
            v.setPendingIntentTemplate(R.id.sw_list, PendingIntent.getActivity(c, 741000 + id, t, fl));
        } catch (Exception ignored) {}
        try { m.updateAppWidget(id, v); if (Build.VERSION.SDK_INT < 31) m.notifyAppWidgetViewDataChanged(id, R.id.sw_list); } catch (Exception ignored) {}
    }
    static RemoteViews itemView(Context c, List<JSONObject> rows, int p) {
        RemoteViews it = new RemoteViews(c.getPackageName(), R.layout.sec_item);
        if (p < 0 || p >= rows.size()) return it;
        JSONObject r = rows.get(p);
        Themes th = Themes.of("jad");
        it.setViewVisibility(R.id.si_box, View.GONE);
        it.setTextViewText(R.id.si_text, (r.optInt("lock") == 1 ? "🔒 " : "") + r.optString("n"));
        it.setTextColor(R.id.si_text, th.text);
        it.setTextViewTextSize(R.id.si_text, TypedValue.COMPLEX_UNIT_SP, 15);
        it.setTextViewText(R.id.si_meta, r.optInt("lock") == 1 ? "" : ("qr".equals(r.optString("fmt")) ? "QR" : "▮▮▮"));
        it.setTextColor(R.id.si_meta, th.mut);
        it.setOnClickFillInIntent(R.id.si_row, new Intent().putExtra("id", r.optString("id")));
        return it;
    }
}
