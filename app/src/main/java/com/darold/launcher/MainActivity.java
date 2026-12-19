package com.darold.launcher;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private LauncherView launcherView;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(0);
        launcherView = new LauncherView();
        setContentView(launcherView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (launcherView != null) launcherView.loadApps();
    }

    private class LauncherView extends View {
        private final Paint p = new Paint(3);
        private final ArrayList<ResolveInfo> apps = new ArrayList<ResolveInfo>();
        private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        private final SimpleDateFormat dateFormat = new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault());
        private float scale, tileTop, tileHeight;
        private int width, height;

        LauncherView() {
            super(MainActivity.this);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            loadApps();
        }

        void loadApps() {
            apps.clear();
            Intent intent = new Intent(Intent.ACTION_MAIN, null);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> found = getPackageManager().queryIntentActivities(intent, 0);
            for (ResolveInfo info : found) {
                if (!info.activityInfo.packageName.equals(getPackageName())) apps.add(info);
            }
            invalidate();
        }

        protected void onDraw(Canvas c) {
            super.onDraw(c);
            width = getWidth(); height = getHeight();
            scale = width / 360.0f;
            c.drawColor(Color.rgb(8, 8, 8));
            p.setColor(Color.WHITE);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.3f * scale);
            p.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
            p.setTextSize(94 * scale);
            p.setTextAlign(Paint.Align.CENTER);
            c.drawText(timeFormat.format(new Date()), width / 2f, 142 * scale, p);

            p.setStyle(Paint.Style.FILL);
            p.setColor(0xff9a9a9a);
            p.setTextSize(12 * scale);
            c.drawText(dateFormat.format(new Date()).toUpperCase(Locale.getDefault()), width / 2f, 174 * scale, p);

            float margin = 18 * scale;
            float gap = 10 * scale;
            float tileW = (width - 2 * margin - gap) / 2f;
            tileTop = 214 * scale;
            tileHeight = 94 * scale;
            String[] names = {"PHONE", "MESSAGES", "CAMERA", "SETTINGS"};
            String[] symbols = {"☎", "✉", "◎", "⚙"};
            for (int i = 0; i < 4; i++) {
                int col = i % 2, row = i / 2;
                float left = margin + col * (tileW + gap);
                float top = tileTop + row * (tileHeight + gap);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xff171717);
                c.drawRoundRect(new RectF(left, top, left + tileW, top + tileHeight), 13 * scale, 13 * scale, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1 * scale);
                p.setColor(0xff414141);
                c.drawRoundRect(new RectF(left, top, left + tileW, top + tileHeight), 13 * scale, 13 * scale, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(0xffeeeeee);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTextSize(25 * scale);
                c.drawText(symbols[i], left + tileW / 2f, top + 43 * scale, p);
                p.setTextSize(10 * scale);
                p.setLetterSpacingCompat();
                c.drawText(names[i], left + tileW / 2f, top + 68 * scale, p);
            }

            float appTop = tileTop + 2 * (tileHeight + gap) + 22 * scale;
            p.setColor(0xffbdbdbd);
            p.setTextAlign(Paint.Align.LEFT);
            p.setTextSize(11 * scale);
            c.drawText("APPLICATIONS", margin, appTop, p);
            int count = Math.min(apps.size(), 6);
            float itemY = appTop + 30 * scale;
            for (int i = 0; i < count; i++) {
                ResolveInfo info = apps.get(i);
                p.setColor(0xff202020);
                c.drawRoundRect(new RectF(margin, itemY - 18 * scale, width - margin, itemY + 18 * scale), 8 * scale, 8 * scale, p);
                p.setColor(Color.WHITE);
                p.setTextSize(13 * scale);
                c.drawText(info.loadLabel(getPackageManager()).toString(), margin + 14 * scale, itemY + 4 * scale, p);
                itemY += 44 * scale;
            }
            p.setColor(0xff777777);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(9 * scale);
            c.drawText("DAROLD  •  MINIMAL HOME", width / 2f, height - 20 * scale, p);
        }

        public boolean onTouchEvent(MotionEvent e) {
            if (e.getAction() != MotionEvent.ACTION_UP) return true;
            float x = e.getX(), y = e.getY();
            float margin = 18 * scale, gap = 10 * scale;
            float tileW = (width - 2 * margin - gap) / 2f;
            if (y >= tileTop && y < tileTop + 2 * tileHeight + gap) {
                int col = x < width / 2f ? 0 : 1;
                int row = y < tileTop + tileHeight ? 0 : 1;
                int index = row * 2 + col;
                String action = index == 0 ? Intent.ACTION_DIAL :
                    index == 1 ? Intent.ACTION_MAIN :
                    index == 2 ? "android.media.action.IMAGE_CAPTURE" : android.provider.Settings.ACTION_SETTINGS;
                try {
                    Intent launch;
                    if (index == 1) {
                        launch = new Intent(Intent.ACTION_MAIN);
                        launch.addCategory(Intent.CATEGORY_APP_MESSAGING);
                    } else launch = new Intent(action);
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(launch);
                } catch (Exception ignored) { }
                return true;
            }
            float appTop = tileTop + 2 * (tileHeight + gap) + 22 * scale + 30 * scale;
            if (y >= appTop) {
                int index = (int)((y - appTop) / (44 * scale));
                if (index >= 0 && index < apps.size() && index < 6) {
                    ResolveInfo info = apps.get(index);
                    Intent launch = new Intent(Intent.ACTION_MAIN);
                    launch.addCategory(Intent.CATEGORY_LAUNCHER);
                    launch.setClassName(info.activityInfo.packageName, info.activityInfo.name);
                    try { startActivity(launch); } catch (Exception ignored) { }
                }
            }
            return true;
        }
    }
}
