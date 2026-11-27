package com.example.myapplication.core.session;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Lưu và áp dụng chế độ giao diện (Sáng / Tối / Theo hệ thống) cho toàn app.
 * Dùng AppCompatDelegate.setDefaultNightMode nên mọi Activity đều đổi theo.
 */
public final class ThemePrefs {

    private static final String PREF = "giathub_theme";
    private static final String KEY_MODE = "night_mode";

    public static final int MODE_SYSTEM = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;
    public static final int MODE_LIGHT = AppCompatDelegate.MODE_NIGHT_NO;
    public static final int MODE_DARK = AppCompatDelegate.MODE_NIGHT_YES;

    private ThemePrefs() {}

    /**
     * Đọc chế độ đã lưu. MẶC ĐỊNH là Sáng — bộ nhận diện Lavo Mini được thiết kế cho nền sáng,
     * người dùng muốn nền tối thì tự chọn trong màn "Giao diện".
     */
    public static int getMode(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .getInt(KEY_MODE, MODE_LIGHT);
    }

    /** Lưu chế độ và áp dụng ngay (các Activity đang mở sẽ tự tạo lại). */
    public static void setMode(Context ctx, int mode) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_MODE, mode).apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    /** Gọi 1 lần khi app khởi động để khôi phục lựa chọn của người dùng. */
    public static void apply(Context ctx) {
        AppCompatDelegate.setDefaultNightMode(getMode(ctx));
    }
}
