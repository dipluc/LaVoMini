"""Bổ sung API Admin cho AppDatabaseHelper và sửa đối soát COD gộp nhầm đơn chuyển khoản."""
import sys

p = sys.argv[1]
s = open(p, encoding="utf-8").read()

# 1) COD chỉ tính đơn KHÔNG phải chuyển khoản.
NOT_TRANSFER = " AND IFNULL(payment_method,'') NOT LIKE 'Chuyển khoản%'"
old_sum = '''"WHERE status='COMPLETED' AND payment_status='UNPAID'", null);'''
if old_sum in s:
    s = s.replace(old_sum, '''"WHERE status='COMPLETED' AND payment_status='UNPAID'" +
                        "''' + NOT_TRANSFER + '''", null);''')
old_settle = '''"status='COMPLETED' AND payment_status='UNPAID'", null);'''
if old_settle in s:
    s = s.replace(old_settle, '''"status='COMPLETED' AND payment_status='UNPAID'" +
                        "''' + NOT_TRANSFER + '''", null);''')
old_ship = '''"IFNULL(SUM(CASE WHEN payment_status='UNPAID' THEN total_price ELSE 0 END),0) " +'''
if old_ship in s:
    s = s.replace(old_ship, '''"IFNULL(SUM(CASE WHEN payment_status='UNPAID' AND IFNULL(payment_method,'') NOT LIKE 'Chuyển khoản%' THEN total_price ELSE 0 END),0) " +''')

if "getUsersByRole(" in s and "addAdminLog" in s:
    open(p, "w", encoding="utf-8").write(s)
    print("cod fixed; admin api already present")
    sys.exit(0)

add = '''
    // ===================== ADMIN =====================

    /** Tất cả tài khoản theo vai trò (null = mọi vai trò), mới nhất trước. */
    public List<User> getUsersByRole(String role) {
        List<User> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = role == null
                ? db.rawQuery("SELECT id FROM users ORDER BY id DESC", null)
                : db.rawQuery("SELECT id FROM users WHERE role = ? ORDER BY id DESC", new String[]{role});
        List<Integer> ids = new ArrayList<>();
        while (c.moveToNext()) ids.add(c.getInt(0));
        c.close();
        for (int id : ids) {
            User u = getUser(id);
            if (u != null) list.add(u);
        }
        return list;
    }

    /** Đổi trạng thái thanh toán của một đơn (PAID / UNPAID / REJECTED). */
    public boolean setOrderPaymentStatus(int orderId, String status) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("payment_status", status);
        return db.update("orders", cv, "id = ?", new String[]{String.valueOf(orderId)}) > 0;
    }

    /** Đơn chuyển khoản đang chờ Admin xác minh (chưa ghi nhận tiền). */
    public List<Order> getPendingTransferOrders() {
        List<Order> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM orders WHERE payment_status = 'UNPAID' " +
                "AND IFNULL(payment_method,'') LIKE 'Chuyển khoản%' ORDER BY id DESC", null);
        while (c.moveToNext()) list.add(cursorToOrder(c));
        c.close();
        return list;
    }

    /** Gửi thông báo cho một tài khoản (dùng khi Admin thao tác). */
    public void notifyUser(int userId, String title, String content) {
        if (userId <= 0) return;
        insertNotification(getWritableDatabase(), userId, title, content, "SYSTEM", 0, "Vừa xong");
    }

    private void ensureAdminLogs(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS admin_logs (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "category TEXT, " +   // ACCOUNT, ORDER, PAYMENT, PARTNER, SUPPORT, CONFIG
                "action TEXT, " +
                "detail TEXT, " +
                "created_at TEXT" +
                ")");
    }

    /** Ghi một dòng nhật ký thao tác của Admin. */
    public void addAdminLog(String category, String action, String detail) {
        SQLiteDatabase db = getWritableDatabase();
        ensureAdminLogs(db);
        ContentValues cv = new ContentValues();
        cv.put("category", category);
        cv.put("action", action);
        cv.put("detail", detail == null ? "" : detail);
        cv.put("created_at", new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date()));
        db.insert("admin_logs", null, cv);
    }

    /** Nhật ký Admin, mới nhất trước. Mỗi phần tử: {category, action, detail, created_at}. */
    public List<String[]> getAdminLogs(String category) {
        SQLiteDatabase db = getWritableDatabase();
        ensureAdminLogs(db);
        List<String[]> list = new ArrayList<>();
        Cursor c = category == null
                ? db.rawQuery("SELECT category, action, detail, created_at FROM admin_logs ORDER BY id DESC LIMIT 100", null)
                : db.rawQuery("SELECT category, action, detail, created_at FROM admin_logs WHERE category = ? ORDER BY id DESC LIMIT 100",
                new String[]{category});
        while (c.moveToNext()) {
            list.add(new String[]{c.getString(0), c.getString(1), c.getString(2), c.getString(3)});
        }
        c.close();
        return list;
    }
}
'''
i = s.rstrip().rfind("}")
s = s[:i].rstrip() + "\n" + add
open(p, "w", encoding="utf-8").write(s)
print("patched")
