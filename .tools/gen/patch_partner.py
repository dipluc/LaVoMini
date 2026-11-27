"""Liên kết tài khoản khách ↔ hồ sơ đối tác theo SĐT; vào/ra không gian đối tác đúng người."""
import sys

root = sys.argv[1]  # .../java/com/example/myapplication

# ---------- SessionManager ----------
p = root + "/core/session/SessionManager.java"
s = open(p, encoding="utf-8").read()
if "KEY_HOME_CUSTOMER" not in s:
    s = s.replace('    private static final String KEY_USER_ID = "user_id";',
                  '    private static final String KEY_USER_ID = "user_id";\n'
                  '    /** Tài khoản khách "gốc" để quay về sau khi vào không gian đối tác. */\n'
                  '    private static final String KEY_HOME_CUSTOMER = "home_customer_id";', 1)
    s = s.replace('''        AppDatabaseHelper db = AppDatabaseHelper.getInstance(ctx);
        User current = db.getUser(getUserId(ctx));''', '''        AppDatabaseHelper db = AppDatabaseHelper.getInstance(ctx);
        if ("CUSTOMER".equals(targetDbRole)) {
            int home = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt(KEY_HOME_CUSTOMER, -1);
            User homeUser = home > 0 ? db.getUser(home) : null;
            if (homeUser != null && "CUSTOMER".equalsIgnoreCase(homeUser.role)) {
                setUserId(ctx, homeUser.id);
                return homeUser.id;
            }
        }
        User current = db.getUser(getUserId(ctx));''', 1)
    add = '''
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
'''
    i = s.rstrip().rfind("}")
    s = s[:i].rstrip() + "\n" + add
    open(p, "w", encoding="utf-8").write(s)
    print("session patched")

# ---------- AppDatabaseHelper ----------
p = root + "/core/database/AppDatabaseHelper.java"
s = open(p, encoding="utf-8").read()
if "findPartnerByPhone" not in s:
    add = '''
    // ===================== HỒ SƠ ĐỐI TÁC GẮN VỚI KHÁCH =====================

    private static String digits(String phone) {
        return phone == null ? "" : phone.replaceAll("[^0-9]", "");
    }

    /** Hồ sơ đối tác (SHIPPER/SHOP) có cùng số điện thoại, mới nhất trước; null nếu chưa đăng ký. */
    public User findPartnerByPhone(String role, String phone) {
        String key = digits(phone);
        if (key.isEmpty()) return null;
        for (User u : getUsersByRole(role)) {
            if (key.equals(digits(u.phone))) return u;
        }
        return null;
    }

    /**
     * Gửi hồ sơ đối tác: nếu đã có hồ sơ cùng SĐT thì cập nhật & đưa về CHỜ DUYỆT (không tạo trùng),
     * ngược lại tạo mới. Báo Admin và ghi nhật ký. Trả về id hồ sơ.
     */
    public long submitPartnerApplication(String role, String name, String phone, String address) {
        User existing = findPartnerByPhone(role, phone);
        long id;
        if (existing != null) {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("name", name);
            cv.put("default_address", address);
            cv.put("approval_status", "PENDING");
            db.update("users", cv, "id = ?", new String[]{String.valueOf(existing.id)});
            id = existing.id;
        } else {
            id = insertPendingPartner(role, name, phone, "", address);
        }
        User admin = getUserByRole("ADMIN");
        if (admin != null) {
            notifyUser(admin.id, "Hồ sơ " + ("SHIPPER".equals(role) ? "shipper" : "cửa hàng") + " mới chờ duyệt",
                    name + " · " + phone);
        }
        addAdminLog("PARTNER", "Nhận hồ sơ " + ("SHIPPER".equals(role) ? "shipper" : "cửa hàng") + ": " + name,
                existing != null ? "Gửi lại hồ sơ #" + id : "Hồ sơ mới #" + id);
        return id;
    }
}
'''
    i = s.rstrip().rfind("}")
    s = s[:i].rstrip() + "\n" + add
    open(p, "w", encoding="utf-8").write(s)
    print("db patched")
