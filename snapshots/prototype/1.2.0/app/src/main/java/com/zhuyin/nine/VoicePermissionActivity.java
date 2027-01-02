package com.zhuyin.nine;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

public final class VoicePermissionActivity extends Activity {
    @Override public void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            finish();
        } else if (savedState == null) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        }
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request != 1) return;
        boolean granted = results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED;
        String prompt = granted ? "已允許使用麥克風。回到輸入欄位後再按「語音」。"
                : "若要使用語音，可在 Android 應用程式權限中開啟麥克風。";
        Toast.makeText(this, prompt, Toast.LENGTH_LONG).show();
        finish();
    }
}
