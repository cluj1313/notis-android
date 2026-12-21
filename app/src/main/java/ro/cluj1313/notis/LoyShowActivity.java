package ro.cluj1313.notis;

import android.app.Activity;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;
import org.json.JSONObject;
import java.io.File;
import java.util.List;

/** Full-screen store code, bright, so a cashier can scan it. Tap anywhere to close. */
public class LoyShowActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String id = getIntent().getStringExtra("id");
        if (id == null || id.length() == 0) { finish(); return; }
        JSONObject row = null;
        List<JSONObject> rows = LoyWidget.rows(this);
        for (JSONObject r : rows) if (id.equals(r.optString("id"))) { row = r; break; }
        if (row == null) { finish(); return; }
        if (row.optInt("lock") == 1) {
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
            finish();
            return;
        }
        setContentView(R.layout.loy_show);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = 1f;
        getWindow().setAttributes(lp);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        TextView name = findViewById(R.id.loy_name);
        TextView code = findViewById(R.id.loy_code);
        ImageView img = findViewById(R.id.loy_img);
        name.setText(row.optString("n"));
        boolean qr = "qr".equals(row.optString("fmt"));
        code.setText(qr ? "" : row.optString("code"));
        File f = new File(new File(getFilesDir(), "loy"), id.replaceAll("[^A-Za-z0-9_-]", "") + ".png");
        if (f.isFile()) img.setImageBitmap(BitmapFactory.decodeFile(f.getAbsolutePath()));
        findViewById(R.id.loy_root).setOnClickListener(v -> finish());
    }
}
