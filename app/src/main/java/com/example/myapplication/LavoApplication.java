package com.example.myapplication;

import android.app.Application;

import com.example.myapplication.core.session.ThemePrefs;

/**
 * Application entry point. Chạy hoàn toàn trên SQLite cục bộ — không đồng bộ cloud.
 */
public class LavoApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Khôi phục chế độ giao diện (Sáng / Tối / Theo hệ thống) người dùng đã chọn.
        ThemePrefs.apply(this);
    }
}
