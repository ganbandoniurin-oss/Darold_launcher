package com.darold.musicringtone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {
    private static final int PICK_AUDIO = 41;
    private Uri selectedUri;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 32, 24, 24);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView title = new TextView(this);
        title.setText("Music Ringtone"); title.setTextSize(27); title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));
        TextView info = new TextView(this);
        info.setText("Выбери музыку и установи её как мелодию звонка, уведомления или будильника.");
        info.setTextSize(16); info.setPadding(0, 24, 0, 24);
        root.addView(info);
        Button pick = new Button(this); pick.setText("Выбрать музыку");
        root.addView(pick, new LinearLayout.LayoutParams(-1, -2));
        status = new TextView(this); status.setText("Музыка не выбрана"); status.setTextSize(15); status.setPadding(0, 20, 0, 20);
        root.addView(status);
        addTypeButton(root, "Установить как звонок", RingtoneManager.TYPE_RINGTONE);
        addTypeButton(root, "Установить как уведомление", RingtoneManager.TYPE_NOTIFICATION);
        addTypeButton(root, "Установить как будильник", RingtoneManager.TYPE_ALARM);
        pick.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { chooseAudio(); } });
        setContentView(root);
    }

    private void addTypeButton(LinearLayout root, String label, final int type) {
        Button b = new Button(this); b.setText(label);
        root.addView(b, new LinearLayout.LayoutParams(-1, -2));
        b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { applyRingtone(type); } });
    }

    private void chooseAudio() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("audio/*");
        try { startActivityForResult(Intent.createChooser(i, "Выбери аудиофайл"), PICK_AUDIO); }
        catch (Exception e) { Toast.makeText(this, "Не удалось открыть выбор файлов", Toast.LENGTH_LONG).show(); }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_AUDIO && resultCode == RESULT_OK && data != null) {
            selectedUri = data.getData();
            status.setText("Выбрана музыка. Теперь выбери, куда её установить.");
        }
    }

    private void applyRingtone(int type) {
        if (selectedUri == null) { Toast.makeText(this, "Сначала выбери музыку", Toast.LENGTH_SHORT).show(); return; }
        if (Build.VERSION.SDK_INT >= 23 && !Settings.System.canWrite(this)) {
            try { Intent s = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName())); startActivity(s); }
            catch (Exception e) { Toast.makeText(this, "Разреши изменение системных настроек", Toast.LENGTH_LONG).show(); }
            return;
        }
        try {
            Uri saved = saveAudio(selectedUri, type);
            RingtoneManager.setActualDefaultRingtoneUri(this, type, saved);
            Toast.makeText(this, "Мелодия успешно установлена", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось установить мелодию: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private Uri saveAudio(Uri source, int type) throws Exception {
        String name = "MyRingtone_" + System.currentTimeMillis() + ".mp3";
        String mime = "audio/mpeg";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Audio.Media.DISPLAY_NAME, name);
            values.put(MediaStore.Audio.Media.MIME_TYPE, mime);
            values.put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/Ringtones");
            values.put(MediaStore.Audio.Media.IS_RINGTONE, type == RingtoneManager.TYPE_RINGTONE ? 1 : 0);
            values.put(MediaStore.Audio.Media.IS_NOTIFICATION, type == RingtoneManager.TYPE_NOTIFICATION ? 1 : 0);
            values.put(MediaStore.Audio.Media.IS_ALARM, type == RingtoneManager.TYPE_ALARM ? 1 : 0);
            Uri dest = getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values);
            if (dest == null) throw new Exception("Не удалось создать аудиофайл");
            copy(source, dest);
            return dest;
        }
        File dir = new File(android.os.Environment.getExternalStorageDirectory(), "Ringtones");
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("Нет доступа к папке Ringtones");
        File file = new File(dir, name);
        InputStream in = getContentResolver().openInputStream(source);
        OutputStream out = new FileOutputStream(file);
        byte[] buffer = new byte[8192]; int n;
        while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        in.close(); out.close();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Audio.Media.DATA, file.getAbsolutePath());
        values.put(MediaStore.Audio.Media.TITLE, "My Ringtone");
        values.put(MediaStore.Audio.Media.MIME_TYPE, mime);
        values.put(MediaStore.Audio.Media.IS_RINGTONE, type == RingtoneManager.TYPE_RINGTONE ? 1 : 0);
        values.put(MediaStore.Audio.Media.IS_NOTIFICATION, type == RingtoneManager.TYPE_NOTIFICATION ? 1 : 0);
        values.put(MediaStore.Audio.Media.IS_ALARM, type == RingtoneManager.TYPE_ALARM ? 1 : 0);
        Uri result = getContentResolver().insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values);
        if (result == null) throw new Exception("Файл скопирован, но не добавлен в медиатеку");
        return result;
    }

    private void copy(Uri source, Uri dest) throws Exception {
        InputStream in = getContentResolver().openInputStream(source);
        OutputStream out = getContentResolver().openOutputStream(dest);
        if (in == null || out == null) throw new Exception("Не удалось открыть аудиофайл");
        byte[] buffer = new byte[8192]; int n;
        while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
        in.close(); out.close();
    }
}
