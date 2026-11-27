package com.example.myapplication.core.session;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;

/**
 * SessionManager — lưu vai trò & userId người dùng hiện tại sau đăng nhập / đăng ký.
 * Dùng để phân quyền và đồng bộ dữ liệu: CUSTOMER / SHIPPER / SHOP / STAFF / ADMIN.
 */
public final class SessionManager {
    private static final String PREF = "giathub_session";
    private static final String KEY_ROLE = "role";
    private static final String KEY_USER_ID = "user_id";
    /** Tài khoản khách "gốc" để quay về sau khi vào không gian đối tác. */
    private static final String KEY_HOME_CUSTOMER = "home_customer_id";

    private SessionManager() {}

    public static void setRole(Context ctx, String role) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().putString(KEY_ROLE, role.toUpperCase()).apply();
    }

    public static String getRole(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .getString(KEY_ROLE, "CUSTOMER");
    }

    public static void setUserId(Context ctx, int userId) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit().putInt(KEY_USER_ID, userId).apply();
    }

    public static int getUserId(Context ctx) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .getInt(KEY_USER_ID, -1);
    }

    /** Kiểm tra có tài khoản khách gốc (khi chuyển từ Khách -> Đối tác) hay không. */
    public static boolean hasHomeCustomer(Context ctx) {
        int home = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(KEY_HOME_CUSTOMER, -1);
        if (home <= 0) return false;
        User homeUser = AppDatabaseHelper.getInstance(ctx).getUser(home);
        return homeUser != null && "CUSTOMER".equalsIgnoreCase(homeUser.role);
    }

    /**
     * Đồng bộ user_id trong session khớp với vai trò đang chọn.
     * Tuyệt đối KHÔNG tự đăng nhập vào tài khoản CUSTOMER của người khác (như Diep) sau khi đã đăng xuất
     * hoặc khi đang đăng nhập bằng tài khoản đối tác độc lập.
     */
    public static int syncUserForRole(Context ctx, String role) {
        String normalized = role == null ? "CUSTOMER" : role.toUpperCase();
        setRole(ctx, normalized);

        String targetDbRole = normalized;
        if ("AUTH".equals(normalized) || "ECO".equals(normalized)) {
            targetDbRole = "CUSTOMER";
        }

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(ctx);
        if ("CUSTOMER".equals(targetDbRole)) {
            int home = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(KEY_HOME_CUSTOMER, -1);
            User homeUser = home > 0 ? db.getUser(home) : null;
            if (homeUser != null && "CUSTOMER".equalsIgnoreCase(homeUser.role)) {
                setUserId(ctx, homeUser.id);
                return homeUser.id;
            }
            User current = db.getUser(getUserId(ctx));
            if (current != null && "CUSTOMER".equalsIgnoreCase(current.role)) {
                return current.id;
            }
            setUserId(ctx, -1);
            return -1;
        }
        User current = db.getUser(getUserId(ctx));
        if (current != null && targetDbRole.equalsIgnoreCase(current.role)) {
            return current.id;
        }
        return getUserId(ctx);
    }

    /**
     * Trả về user_id của tài khoản CUSTOMER hiện tại (nếu đang đăng nhập đúng vai trò Khách
     * hoặc có tài khoản Khách gốc). Trả về -1 nếu chưa đăng nhập để không tự nhảy về tài khoản người khác.
     */
    public static int ensureCustomerSession(Context ctx) {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(ctx);
        int currentId = getUserId(ctx);
        User current = currentId > 0 ? db.getUser(currentId) : null;
        if (current != null && "CUSTOMER".equalsIgnoreCase(current.role)) {
            return current.id;
        }
        int home = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(KEY_HOME_CUSTOMER, -1);
        User homeUser = home > 0 ? db.getUser(home) : null;
        if (homeUser != null && "CUSTOMER".equalsIgnoreCase(homeUser.role)) {
            setUserId(ctx, homeUser.id);
            setRole(ctx, "CUSTOMER");
            return homeUser.id;
        }
        return -1;
    }

    public static void setProfileExtra(Context ctx, int userId, String gender, String dob, String language) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit()
                .putString("gender_" + userId, gender)
                .putString("dob_" + userId, dob)
                .putString("lang_" + userId, language)
                .apply();
    }

    public static String getGender(Context ctx, int userId) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .getString("gender_" + userId, "");
    }

    public static String getDob(Context ctx, int userId) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .getString("dob_" + userId, "");
    }

    public static String getLanguage(Context ctx, int userId) {
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .getString("lang_" + userId, "Tiếng Việt");
    }

    public static boolean isRole(Context ctx, String... allowed) {
        String cur = getRole(ctx);
        for (String a : allowed) {
            if (cur.equalsIgnoreCase(a)) return true;
        }
        return false;
    }

    public static void clear(Context ctx) {
        SharedPreferences p = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        p.edit().clear().apply();
    }

    /** Chuyển phiên sang tài khoản đối tác ĐÃ DUYỆT của chính người dùng, nhớ tài khoản khách gốc. */
    public static void enterPartner(Context ctx, User partner) {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(ctx);
        User current = db.getUser(getUserId(ctx));
        if (current != null && "CUSTOMER".equalsIgnoreCase(current.role)) {
            ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt(KEY_HOME_CUSTOMER, current.id).apply();
        }
        setUserId(ctx, partner.id);
        setRole(ctx, partner.role);
    }
}
