package com.example.myapplication.core.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.myapplication.core.security.PasswordHasher;

import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * AppDatabaseHelper - Cơ sở dữ liệu SQLite chính thống cho Lavo Mini.
 * Quản lý toàn bộ bảng Users, Shops, Orders, Notifications và Services.
 * Tự động bơm full dữ liệu thực tế (mock data) ngay lần đầu khởi chạy.
 */
public class AppDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "giathub_aosach.db";
    private static final int DATABASE_VERSION = 8;

    private static AppDatabaseHelper instance;

    public static synchronized AppDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new AppDatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private AppDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 1. Bảng Người dùng (Users)
        db.execSQL("CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "role TEXT, " +
                "name TEXT, " +
                "phone TEXT, " +
                "email TEXT, " +
                "default_address TEXT, " +
                "wallet_balance INTEGER, " +
                "rating REAL, " +
                "total_orders INTEGER, " +
                "approval_status TEXT, " + // APPROVED / PENDING / REJECTED (đối tác chờ duyệt)
                "username TEXT, " +
                "password_hash TEXT" +
                ")");

        // 2. Bảng Cửa hàng / Tiệm giặt đối tác (Shops)
        db.execSQL("CREATE TABLE shops (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT, " +
                "address TEXT, " +
                "phone TEXT, " +
                "rating REAL, " +
                "review_count INTEGER, " +
                "price_per_kg INTEGER, " +
                "distance_km REAL, " +
                "status TEXT, " +
                "latitude REAL, " +
                "longitude REAL, " +
                "services_list TEXT" +
                ")");

        // 3. Bảng Đơn giặt (Orders)
        db.execSQL("CREATE TABLE orders (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "order_code TEXT, " +
                "user_id INTEGER, " +
                "shop_id INTEGER, " +
                "shop_name TEXT, " +
                "service_type TEXT, " +
                "weight_kg REAL, " +
                "status TEXT, " + // RUNNING, COMPLETED, CANCELLED
                "status_label TEXT, " +
                "pickup_address TEXT, " +
                "delivery_address TEXT, " +
                "total_price INTEGER, " +
                "delivery_fee INTEGER, " +
                "payment_method TEXT, " +
                "payment_status TEXT, " +
                "shipper_name TEXT, " +
                "shipper_phone TEXT, " +
                "shipper_vehicle TEXT, " +
                "created_at TEXT, " +
                "estimated_delivery TEXT" +
                ")");

        // 4. Bảng Thông báo (Notifications)
        db.execSQL("CREATE TABLE notifications (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id INTEGER, " +
                "title TEXT, " +
                "content TEXT, " +
                "type TEXT, " +
                "is_read INTEGER, " +
                "created_at TEXT" +
                ")");

        // 5. Bảng Dịch vụ & Gói giặt (Services & Plans)
        db.execSQL("CREATE TABLE services (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT, " +
                "description TEXT, " +
                "price INTEGER, " +
                "unit TEXT, " +
                "icon_name TEXT" +
                ")");

        createSupportTicketsTable(db);
        ensureReviewsTable(db);

        // Bộ dữ liệu TỐI THIỂU để kiểm thử: đúng 1 bản ghi mỗi loại (1 user/vai trò).
        seedInitialData(db);
        ensureAuthSchema(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        if (!db.isReadOnly()) {
            ensureAuthSchema(db);
            ensureOrderStage(db);
            ensureShipperPresence(db);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 7) {
            try {
                db.execSQL("ALTER TABLE users ADD COLUMN approval_status TEXT");
            } catch (Exception ignore) {
            }
        }

        // v8: dọn sạch toàn bộ SQLite, chỉ giữ dữ liệu diepnguyen, admin, shop ticonht@gmail.com
        // và người dùng có tài khoản shipper mbbabk.user@gmail.com.
        if (oldVersion < 8) {
            createSupportTicketsTable(db);
            ensureReviewsTable(db);
            ensureAdminLogs(db);
            authSchemaEnsured = false;
            ensureAuthSchema(db);
            for (String t : new String[]{
                    "users", "shops", "orders", "notifications", "services",
                    "support_tickets", "reviews", "admin_logs", "otp_codes"}) {
                try {
                    db.execSQL("DELETE FROM " + t);
                    db.execSQL("DELETE FROM sqlite_sequence WHERE name = '" + t + "'");
                } catch (Exception ignore) {
                }
            }
            seedInitialData(db);
            authSchemaEnsured = false;
            ensureAuthSchema(db);
        }

        db.execSQL("UPDATE users SET approval_status = 'APPROVED' WHERE approval_status IS NULL");
    }

    private void createSupportTicketsTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS support_tickets (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "ticket_code TEXT, " +
                "user_id INTEGER, " +
                "sender_role TEXT, " +
                "sender_name TEXT, " +
                "sender_phone TEXT, " +
                "order_code TEXT, " +
                "category TEXT, " +
                "title TEXT, " +
                "content TEXT, " +
                "status TEXT, " +
                "admin_reply TEXT, " +
                "created_at TEXT, " +
                "updated_at TEXT" +
                ")");
    }

    private void seedSupportTickets(SQLiteDatabase db) {
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM support_tickets", null);
        boolean empty = true;
        if (c.moveToFirst()) {
            empty = c.getInt(0) == 0;
        }
        c.close();
        if (!empty) return;

        insertSupportTicketRow(db, "KN-0008", 1, "CUSTOMER", "Nguyễn Minh Anh", "0912 345 678",
                "GH-202611-001", "Khiếu nại", "Đồ bị hư hại · Rách cổ tay áo sơ mi",
                "Áo sơ mi trắng có vết rách ở cổ tay sau khi nhận lại. Nhờ Admin kiểm tra ảnh bàn giao giúp tôi.",
                SupportTicket.STATUS_NEW, "", "Hôm nay 09:15", "Hôm nay 09:15");
        insertSupportTicketRow(db, "HT-0012", 2, "SHIPPER", "Trần Quốc Huy", "0908 123 456",
                "GH-202611-003", "Sự cố chuyến", "Khách chưa nghe máy tại điểm nhận đồ",
                "Đã tới 12 Nguyễn Gia Trí, gọi khách 2 lần trong 8 phút nhưng chưa liên hệ được.",
                SupportTicket.STATUS_NEW, "", "Hôm nay 10:05", "Hôm nay 10:05");
        insertSupportTicketRow(db, "HT-0009", 3, "SHOP", "Chủ tiệm Giặt Sạch 24h", "028 3899 9999",
                "GH-202611-002", "Hỗ trợ đối tác", "Cập nhật giờ đóng cửa dịp cuối tuần",
                "Tiệm xin điều chỉnh khung giờ nhận đơn tối thứ 7 đến 22:00 và kiểm tra đối soát kỳ này.",
                SupportTicket.STATUS_IN_PROGRESS, "Admin đang đối chiếu lịch hoạt động và phản hồi trong ngày.",
                "Hôm qua 16:40", "Hôm nay 08:20");
        insertSupportTicketRow(db, "KN-0005", 5, "STAFF", "Lê Thu Hà", "0907 222 333",
                "GH-202611-004", "Sự cố cửa hàng", "Xác nhận đổi túi giặt bị mờ tem mã",
                "Túi đồ GH-202611-004 bị nhòe tem nhãn khi vận chuyển, nhân viên đã đối chiếu lại đầy đủ món.",
                SupportTicket.STATUS_RESOLVED, "Đã ghi nhận ảnh kiểm đếm bổ sung và hoàn tất bàn giao cho khách.",
                "23/11 14:10", "23/11 15:30");
    }

    private long insertSupportTicketRow(SQLiteDatabase db, String code, int userId, String role,
                                        String name, String phone, String orderCode, String category,
                                        String title, String content, String status, String adminReply,
                                        String createdAt, String updatedAt) {
        ContentValues cv = new ContentValues();
        cv.put("ticket_code", code);
        cv.put("user_id", userId);
        cv.put("sender_role", role);
        cv.put("sender_name", name);
        cv.put("sender_phone", phone);
        cv.put("order_code", orderCode);
        cv.put("category", category);
        cv.put("title", title);
        cv.put("content", content);
        cv.put("status", status);
        cv.put("admin_reply", adminReply);
        cv.put("created_at", createdAt);
        cv.put("updated_at", updatedAt);
        return db.insert("support_tickets", null, cv);
    }

    /** Adds operational demo records when upgrading an existing v1 database. */
    private void seedOperationalData(SQLiteDatabase db) {
        insertUser(db, "STAFF", "Lê Thu Hà", "0907 222 333", "thuha@lavomini.vn",
                "12 Nguyễn Gia Trí, Phường 25, Bình Thạnh", 3200000, 4.8, 486);
        insertUser(db, "STAFF", "Phạm Minh Khoa", "0906 444 555", "minhkhoa@lavomini.vn",
                "48 Ung Văn Khiêm, Phường 25, Bình Thạnh", 2800000, 4.7, 391);

        insertOrder(db, "GH-202611-009", 1, 5, "Eco Laundry Ung Văn Khiêm", "Giặt sấy đồ thể thao",
                3.2, "RUNNING", "Shop đang kiểm tra đồ",
                "12 Nguyễn Gia Trí, P. 25, Bình Thạnh", "12 Nguyễn Gia Trí, P. 25, Bình Thạnh",
                58000, 16000, "Ví Lavo Mini", "PAID",
                "Chưa phân công", "", "", "24/11 13:20", "25/11, 18:00 - 20:00");
        insertOrder(db, "GH-202611-010", 1, 4, "Wash & Dry Landmark", "Giặt khô áo vest cao cấp",
                1.0, "COMPLETED", "Đã hoàn thành",
                "12 Nguyễn Gia Trí, P. 25, Bình Thạnh", "12 Nguyễn Gia Trí, P. 25, Bình Thạnh",
                60000, 25000, "Chuyển khoản QR", "PAID",
                "Lê Hoàng Long", "0918 333 444", "VinFast Klara S (59-S1 999.88)",
                "10/11 09:00", "10/11 17:00");
        insertNotification(db, 1, "Đã cập nhật trạng thái đơn GH-202611-009",
                "Shop đang kiểm tra và phân loại đồ trước khi giặt.", "ORDER", 0, "Hôm nay 13:30");
    }

    /**
     * Bộ dữ liệu sạch: chỉ giữ data của diepnguyen, admin,
     * shop ticonht@gmail.com và người dùng có tài khoản shipper mbbabk.user@gmail.com.
     */
    private void seedInitialData(SQLiteDatabase db) {
        final String HOME = "613 Âu Cơ, P. 10, Tân Bình, TP.HCM";

        // 1. Khách hàng: diepnguyen
        insertUserWithCredentials(db, "CUSTOMER", "diepnguyen", PasswordHasher.hash("diepnguyen123"),
                "Điệp Nguyễn", "0384825881", "thanhdiepcom0@gmail.com",
                HOME, 250000, 5.0, 0);

        // 2. Quản trị viên: admin
        insertUserWithCredentials(db, "ADMIN", "admin", PasswordHasher.hash("admin123"),
                "Quản Trị Viên Hệ Thống", "0901000001", "admin@lavomini.vn",
                "Văn phòng Lavo Mini, Tân Bình", 0, 5.0, 0);

        // 3. Shop: ticonht@gmail.com
        insertUserWithCredentials(db, "SHOP", "ticonht", PasswordHasher.hash("123456"),
                "Chủ tiệm Giặt Sạch 24h", "02838999999", "ticonht@gmail.com",
                "601 Âu Cơ, P. 10, Tân Bình, TP.HCM", 0, 5.0, 0);

        // 4. Người dùng có tài khoản shipper: mbbabk.user@gmail.com (gắn cùng SĐT 0908123456)
        insertUserWithCredentials(db, "CUSTOMER", "mbbabk.user", PasswordHasher.hash("123456"),
                "Người dùng MB", "0908123456", "mbbabk.user@gmail.com",
                HOME, 200000, 5.0, 0);
        insertUserWithCredentials(db, "SHIPPER", "mbbabk.shipper", PasswordHasher.hash("123456"),
                "Shipper MB", "0908123456", "mbbabk.user@gmail.com",
                "P. 10, Tân Bình, TP.HCM", 0, 5.0, 0);

        // Cửa hàng của ticonht@gmail.com để đặt đơn
        insertShop(db, "Giặt Sạch 24h", "601 Âu Cơ, P. 10, Tân Bình, TP.HCM", "02838999999",
                5.0, 0, 18000, 0.3, "OPEN", 10.79480, 106.72050,
                "Giặt sấy, Giặt hấp, Chăn ga, Giao nhận Lavo Mini");

        // Dịch vụ cơ bản của tiệm
        insertService(db, "Giặt sấy thông thường",
                "Phù hợp quần áo mặc hàng ngày, đồ thể thao, cotton", 18000, "/ kg", "gh_washing_machine_1");
    }

    private void insertUserWithCredentials(SQLiteDatabase db, String role, String username, String passwordHash,
                                           String name, String phone, String email,
                                           String address, int balance, double rating, int totalOrders) {
        ContentValues cv = new ContentValues();
        cv.put("role", role);
        cv.put("username", username);
        cv.put("password_hash", passwordHash);
        cv.put("name", name);
        cv.put("phone", phone);
        cv.put("email", email);
        cv.put("default_address", address);
        cv.put("wallet_balance", balance);
        cv.put("rating", rating);
        cv.put("total_orders", totalOrders);
        cv.put("approval_status", "APPROVED");
        db.insert("users", null, cv);
    }

    private void insertUser(SQLiteDatabase db, String role, String name, String phone, String email,
                            String address, int balance, double rating, int totalOrders) {
        ContentValues cv = new ContentValues();
        cv.put("role", role);
        cv.put("name", name);
        cv.put("phone", phone);
        cv.put("email", email);
        cv.put("default_address", address);
        cv.put("wallet_balance", balance);
        cv.put("rating", rating);
        cv.put("total_orders", totalOrders);
        cv.put("approval_status", "APPROVED"); // tài khoản seed luôn đã duyệt
        db.insert("users", null, cv);
    }

    /** Đăng ký đối tác mới (shipper/shop) ở trạng thái CHỜ DUYỆT. Trả về id user mới. */
    public long insertPendingPartner(String role, String name, String phone,
                                     String email, String address) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("role", role);
        cv.put("name", name);
        cv.put("phone", phone);
        cv.put("email", email);
        cv.put("default_address", address);
        cv.put("wallet_balance", 0);
        cv.put("rating", 0.0);
        cv.put("total_orders", 0);
        cv.put("approval_status", "PENDING");
        return db.insert("users", null, cv);
    }

    /** Danh sách đối tác (shipper/shop) đang chờ duyệt, mới nhất trước. */
    public List<User> getPendingPartners() {
        List<User> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM users WHERE approval_status = 'PENDING' "
                        + "AND role IN ('SHIPPER','SHOP') ORDER BY id DESC", null);
        while (c.moveToNext()) list.add(userFromCursor(c));
        c.close();
        return list;
    }

    public int countPendingPartners() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM users WHERE approval_status = 'PENDING' "
                        + "AND role IN ('SHIPPER','SHOP')", null);
        int n = 0;
        if (c.moveToFirst()) n = c.getInt(0);
        c.close();
        return n;
    }

    /** Trạng thái duyệt của user ('APPROVED' nếu trống/không có). */
    public String getApprovalStatus(int userId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT approval_status FROM users WHERE id = ?",
                new String[]{String.valueOf(userId)});
        String s = "APPROVED";
        if (c.moveToFirst()) {
            String v = c.getString(0);
            if (v != null && !v.isEmpty()) s = v;
        }
        c.close();
        return s;
    }

    public boolean setUserApproval(int userId, String status) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("approval_status", status);
        return db.update("users", cv, "id = ?",
                new String[]{String.valueOf(userId)}) > 0;
    }

    private void insertShop(SQLiteDatabase db, String name, String address, String phone,
                            double rating, int reviews, int price, double dist, String status,
                            double lat, double lon, String services) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("address", address);
        cv.put("phone", phone);
        cv.put("rating", rating);
        cv.put("review_count", reviews);
        cv.put("price_per_kg", price);
        cv.put("distance_km", dist);
        cv.put("status", status);
        cv.put("latitude", lat);
        cv.put("longitude", lon);
        cv.put("services_list", services);
        db.insert("shops", null, cv);
    }

    private void insertOrder(SQLiteDatabase db, String code, int userId, int shopId, String shopName,
                             String serviceType, double weight, String status, String statusLabel,
                             String pickup, String delivery, int price, int deliveryFee,
                             String payMethod, String payStatus, String shipperName,
                             String shipperPhone, String shipperVehicle, String created, String estDelivery) {
        ContentValues cv = new ContentValues();
        cv.put("order_code", code);
        cv.put("user_id", userId);
        cv.put("shop_id", shopId);
        cv.put("shop_name", shopName);
        cv.put("service_type", serviceType);
        cv.put("weight_kg", weight);
        cv.put("status", status);
        cv.put("status_label", statusLabel);
        cv.put("pickup_address", pickup);
        cv.put("delivery_address", delivery);
        cv.put("total_price", price);
        cv.put("delivery_fee", deliveryFee);
        cv.put("payment_method", payMethod);
        cv.put("payment_status", payStatus);
        cv.put("shipper_name", shipperName);
        cv.put("shipper_phone", shipperPhone);
        cv.put("shipper_vehicle", shipperVehicle);
        cv.put("created_at", created);
        cv.put("estimated_delivery", estDelivery);
        db.insert("orders", null, cv);
    }

    private void insertNotification(SQLiteDatabase db, int userId, String title, String content,
                                    String type, int isRead, String createdAt) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", userId);
        cv.put("title", title);
        cv.put("content", content);
        cv.put("type", type);
        cv.put("is_read", isRead);
        // Luôn lưu thời điểm thật (epoch ms) để hiển thị "x phút trước" chính xác.
        cv.put("created_at", String.valueOf(System.currentTimeMillis()));
        db.insert("notifications", null, cv);
    }

    private void insertService(SQLiteDatabase db, String name, String desc, int price, String unit, String icon) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("description", desc);
        cv.put("price", price);
        cv.put("unit", unit);
        cv.put("icon_name", icon);
        db.insert("services", null, cv);
    }

    // ==========================================
    // QUERIES CHO TOÀN BỘ APP
    // ==========================================

    public User getUser(int userId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM users WHERE id = ?", new String[]{String.valueOf(userId)});
        User user = c.moveToFirst() ? userFromCursor(c) : null;
        c.close();
        return user;
    }

    /** First seeded account of a role (CUSTOMER, SHIPPER, SHOP, STAFF, ADMIN). */
    public User getUserByRole(String role) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM users WHERE role = ? ORDER BY id ASC LIMIT 1",
                new String[]{role});
        User user = c.moveToFirst() ? userFromCursor(c) : null;
        c.close();
        return user;
    }

    /** Builds a User from the cursor at its current row (users.* columns). */
    private User userFromCursor(Cursor c) {
        int uIdx = c.getColumnIndex("username");
        int pIdx = c.getColumnIndex("password_hash");
        String username = (uIdx >= 0 && !c.isNull(uIdx)) ? c.getString(uIdx) : "";
        String passwordHash = (pIdx >= 0 && !c.isNull(pIdx)) ? c.getString(pIdx) : "";
        return new User(
                c.getInt(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("role")),
                c.getString(c.getColumnIndexOrThrow("name")),
                c.getString(c.getColumnIndexOrThrow("phone")),
                c.getString(c.getColumnIndexOrThrow("email")),
                c.getString(c.getColumnIndexOrThrow("default_address")),
                c.getInt(c.getColumnIndexOrThrow("wallet_balance")),
                c.getDouble(c.getColumnIndexOrThrow("rating")),
                c.getInt(c.getColumnIndexOrThrow("total_orders")),
                username,
                passwordHash
        );
    }

    /** Seeded account whose username matches (case-insensitive, trimmed), or null. */
    public User getUserByUsername(String username) {
        if (username == null) return null;
        String needle = username.trim();
        if (needle.isEmpty()) return null;
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM users WHERE username = ? COLLATE NOCASE ORDER BY id ASC LIMIT 1",
                new String[]{needle});
        User user = c.moveToFirst() ? userFromCursor(c) : null;
        c.close();
        return user;
    }

    /** Seeded account whose email matches (case-insensitive, trimmed), or null. */
    public User getUserByEmail(String email) {
        if (email == null) return null;
        String needle = email.trim();
        if (needle.isEmpty()) return null;
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM users WHERE email = ? COLLATE NOCASE ORDER BY id ASC LIMIT 1",
                new String[]{needle});
        User user = c.moveToFirst() ? userFromCursor(c) : null;
        c.close();
        return user;
    }

    /** Seeded account whose phone matches (digits only), or null. */
    public User getUserByPhone(String phone) {
        if (phone == null) return null;
        String needle = normalizePhoneDigits(phone);
        if (needle.length() < 8) return null;
        String tail = needle.substring(Math.max(0, needle.length() - 9));
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM users ORDER BY id ASC", null);
        User matched = null;
        while (c.moveToNext()) {
            String rowPhone = normalizePhoneDigits(c.getString(c.getColumnIndexOrThrow("phone")));
            if (rowPhone.isEmpty()) continue;
            if (rowPhone.equals(needle) || (tail.length() >= 9 && rowPhone.endsWith(tail))) {
                matched = userFromCursor(c);
                break;
            }
        }
        c.close();
        return matched;
    }

    private static String normalizePhoneDigits(String phone) {
        if (phone == null) return "";
        String d = phone.replaceAll("\\D", "");
        if (d.startsWith("84") && d.length() >= 11) {
            d = "0" + d.substring(2);
        }
        return d;
    }

    public List<Shop> getAllShops() {
        List<Shop> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM shops ORDER BY distance_km ASC", null);
        while (c.moveToNext()) {
            list.add(new Shop(
                    c.getInt(c.getColumnIndexOrThrow("id")),
                    c.getString(c.getColumnIndexOrThrow("name")),
                    c.getString(c.getColumnIndexOrThrow("address")),
                    c.getString(c.getColumnIndexOrThrow("phone")),
                    c.getDouble(c.getColumnIndexOrThrow("rating")),
                    c.getInt(c.getColumnIndexOrThrow("review_count")),
                    c.getInt(c.getColumnIndexOrThrow("price_per_kg")),
                    c.getDouble(c.getColumnIndexOrThrow("distance_km")),
                    c.getString(c.getColumnIndexOrThrow("status")),
                    c.getDouble(c.getColumnIndexOrThrow("latitude")),
                    c.getDouble(c.getColumnIndexOrThrow("longitude")),
                    c.getString(c.getColumnIndexOrThrow("services_list"))
            ));
        }
        c.close();
        return list;
    }

    /**
     * Tiệm đang mở gần nhất để nhận đơn. shops đã sắp theo distance_km tăng dần,
     * nên tiệm OPEN đầu tiên chính là tiệm gần nhất. Trả null nếu không có tiệm nào mở.
     */
    public Shop getNearestOpenShop() {
        for (Shop s : getAllShops()) {
            if (s.status != null && "OPEN".equalsIgnoreCase(s.status.trim())) {
                return s;
            }
        }
        return null;
    }

    public Shop getShopById(int shopId) {
        if (shopId <= 0) return null;
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM shops WHERE id = ? LIMIT 1", new String[]{String.valueOf(shopId)});
        Shop shop = null;
        if (c.moveToFirst()) {
            shop = new Shop(
                    c.getInt(c.getColumnIndexOrThrow("id")),
                    c.getString(c.getColumnIndexOrThrow("name")),
                    c.getString(c.getColumnIndexOrThrow("address")),
                    c.getString(c.getColumnIndexOrThrow("phone")),
                    c.getDouble(c.getColumnIndexOrThrow("rating")),
                    c.getInt(c.getColumnIndexOrThrow("review_count")),
                    c.getInt(c.getColumnIndexOrThrow("price_per_kg")),
                    c.getDouble(c.getColumnIndexOrThrow("distance_km")),
                    c.getString(c.getColumnIndexOrThrow("status")),
                    c.getDouble(c.getColumnIndexOrThrow("latitude")),
                    c.getDouble(c.getColumnIndexOrThrow("longitude")),
                    c.getString(c.getColumnIndexOrThrow("services_list"))
            );
        }
        c.close();
        return shop;
    }

    public List<Order> getOrdersByStatus(String status) {
        return getOrdersByUserAndStatus(-1, status);
    }

    public List<Order> getOrdersByUserAndStatus(int userId, String status) {
        List<Order> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String selection;
        String[] args;
        if (userId > 0) {
            selection = "user_id = ? AND status = ?";
            args = new String[]{String.valueOf(userId), status};
        } else {
            selection = "status = ?";
            args = new String[]{status};
        }
        Cursor c = db.rawQuery("SELECT * FROM orders WHERE " + selection + " ORDER BY id DESC", args);
        while (c.moveToNext()) {
            list.add(cursorToOrder(c));
        }
        c.close();
        return list;
    }

    public List<Order> getAllOrders() {
        List<Order> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM orders ORDER BY id DESC", null);
        while (c.moveToNext()) {
            list.add(cursorToOrder(c));
        }
        c.close();
        return list;
    }

    private Order cursorToOrder(Cursor c) {
        Order o = new Order(
                c.getInt(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("order_code")),
                c.getInt(c.getColumnIndexOrThrow("user_id")),
                c.getInt(c.getColumnIndexOrThrow("shop_id")),
                c.getString(c.getColumnIndexOrThrow("shop_name")),
                c.getString(c.getColumnIndexOrThrow("service_type")),
                c.getDouble(c.getColumnIndexOrThrow("weight_kg")),
                c.getString(c.getColumnIndexOrThrow("status")),
                c.getString(c.getColumnIndexOrThrow("status_label")),
                c.getString(c.getColumnIndexOrThrow("pickup_address")),
                c.getString(c.getColumnIndexOrThrow("delivery_address")),
                c.getInt(c.getColumnIndexOrThrow("total_price")),
                c.getInt(c.getColumnIndexOrThrow("delivery_fee")),
                c.getString(c.getColumnIndexOrThrow("payment_method")),
                c.getString(c.getColumnIndexOrThrow("payment_status")),
                c.getString(c.getColumnIndexOrThrow("shipper_name")),
                c.getString(c.getColumnIndexOrThrow("shipper_phone")),
                c.getString(c.getColumnIndexOrThrow("shipper_vehicle")),
                c.getString(c.getColumnIndexOrThrow("created_at")),
                c.getString(c.getColumnIndexOrThrow("estimated_delivery"))
        );
        int si = c.getColumnIndex("stage");
        String stage = si >= 0 ? c.getString(si) : null;
        o.stage = (stage == null || stage.isEmpty()) ? OrderFlow.fromLegacy(o.status, o.statusLabel) : stage;
        return o;
    }

    public List<NotificationItem> getAllNotifications() {
        return getNotificationsForUser(-1);
    }

    public List<NotificationItem> getNotificationsForUser(int userId) {
        List<NotificationItem> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String query;
        String[] args;
        if (userId > 0) {
            query = "SELECT * FROM notifications WHERE user_id = ? ORDER BY id DESC";
            args = new String[]{String.valueOf(userId)};
        } else {
            query = "SELECT * FROM notifications ORDER BY id DESC";
            args = null;
        }
        Cursor c = db.rawQuery(query, args);
        while (c.moveToNext()) {
            list.add(new NotificationItem(
                    c.getInt(c.getColumnIndexOrThrow("id")),
                    c.getInt(c.getColumnIndexOrThrow("user_id")),
                    c.getString(c.getColumnIndexOrThrow("title")),
                    c.getString(c.getColumnIndexOrThrow("content")),
                    c.getString(c.getColumnIndexOrThrow("type")),
                    c.getInt(c.getColumnIndexOrThrow("is_read")) == 1,
                    c.getString(c.getColumnIndexOrThrow("created_at"))
            ));
        }
        c.close();
        return list;
    }

    /**
     * Tạo và lưu một đơn hàng mới vào cơ sở dữ liệu SQLite.
     */
    public long insertNewOrder(int userId, String shopName, String serviceType, double weightKg,
                              int totalPrice, int deliveryFee, String pickupAddr, String deliveryAddr,
                              String paymentMethod, String shipperName, String shipperPhone, String shipperVehicle) {
        return insertNewOrder(userId, -1, shopName, serviceType, weightKg, totalPrice, deliveryFee, pickupAddr, deliveryAddr, paymentMethod, shipperName, shipperPhone, shipperVehicle);
    }

    public long insertNewOrder(int userId, int shopId, String shopName, String serviceType, double weightKg,
                              int totalPrice, int deliveryFee, String pickupAddr, String deliveryAddr,
                              String paymentMethod, String shipperName, String shipperPhone, String shipperVehicle) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        String orderCode = "GH-" + (System.currentTimeMillis() % 1000000);
        cv.put("order_code", orderCode);
        cv.put("user_id", userId);
        if (shopId > 0) {
            cv.put("shop_id", shopId);
        } else {
            Cursor shopCursor = db.rawQuery("SELECT id FROM shops WHERE name = ? LIMIT 1", new String[]{shopName});
            try { cv.put("shop_id", shopCursor.moveToFirst() ? shopCursor.getInt(0) : 0); }
            finally { shopCursor.close(); }
        }
        cv.put("shop_name", shopName);
        cv.put("service_type", serviceType);
        cv.put("weight_kg", weightKg);
        cv.put("status", "PENDING");
        cv.put("status_label", OrderFlow.label(OrderFlow.NEW));
        cv.put("stage", OrderFlow.NEW);
        cv.put("pickup_address", pickupAddr);
        cv.put("delivery_address", deliveryAddr);
        cv.put("total_price", totalPrice);
        cv.put("delivery_fee", deliveryFee);
        cv.put("payment_method", paymentMethod);
        cv.put("payment_status", "UNPAID");
        cv.put("shipper_name", shipperName);
        cv.put("shipper_phone", shipperPhone);
        cv.put("shipper_vehicle", shipperVehicle);
        cv.put("created_at", new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date()));
        cv.put("estimated_delivery", "Theo lịch đã chọn");
        long id = db.insert("orders", null, cv);

        // Thêm tự động một thông báo tương ứng
        ContentValues notifCv = new ContentValues();
        notifCv.put("user_id", userId);
        notifCv.put("title", "Đơn hàng " + orderCode + " đã được tạo thành công");
        notifCv.put("content", "Cửa hàng đang kiểm tra và xác nhận lịch lấy, trả đồ.");
        notifCv.put("type", "ORDER");
        notifCv.put("is_read", 0);
        notifCv.put("created_at", String.valueOf(System.currentTimeMillis()));
        db.insert("notifications", null, notifCv);

        return id;
    }

    /** Đơn đang giao của một shipper (RUNNING + đã gán đúng tên shipper). */
    public Order getActiveTripForShipper(String shipperName) {
        if (shipperName == null || shipperName.isEmpty()) return null;
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM orders WHERE status = 'RUNNING' AND shipper_name = ? ORDER BY id ASC LIMIT 1",
                new String[]{shipperName});
        Order o = c.moveToFirst() ? cursorToOrder(c) : null;
        c.close();
        return o;
    }

    /** Số liệu tổng hợp của một shipper, tính từ các đơn đã hoàn tất. */
    public static class ShipperStats {
        public int completedTrips;   // số chuyến đã hoàn tất
        public int earnings;         // thu nhập = tổng phí giao nhận các đơn đã xong
        public int codHeld;          // COD đang giữ = tổng tiền mặt thu hộ chưa đối soát
        public int activeTrips;      // số chuyến đang chạy (RUNNING) được gán
    }

    /** Tổng hợp số liệu thật của shipper (theo tên đã gán trên đơn). */
    public ShipperStats getShipperStats(String shipperName) {
        ShipperStats s = new ShipperStats();
        if (shipperName == null || shipperName.isEmpty()) return s;
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT COUNT(*), IFNULL(SUM(delivery_fee),0), " +
                        "IFNULL(SUM(CASE WHEN payment_status='UNPAID' AND IFNULL(payment_method,'') NOT LIKE 'Chuyển khoản%' THEN total_price ELSE 0 END),0) " +
                        "FROM orders WHERE status='COMPLETED' AND shipper_name=?",
                new String[]{shipperName});
        if (c.moveToFirst()) {
            s.completedTrips = c.getInt(0);
            s.earnings = c.getInt(1);
            s.codHeld = c.getInt(2);
        }
        c.close();
        Cursor a = db.rawQuery(
                "SELECT COUNT(*) FROM orders WHERE status='RUNNING' AND shipper_name=?",
                new String[]{shipperName});
        if (a.moveToFirst()) s.activeTrips = a.getInt(0);
        a.close();
        return s;
    }

    /** Đơn đang được xử lý tại tiệm (RUNNING). Mô hình 1 tiệm: lấy đơn RUNNING đầu tiên. */
    public Order getActiveShopOrder() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM orders WHERE status = 'RUNNING' ORDER BY id ASC LIMIT 1", null);
        Order o = c.moveToFirst() ? cursorToOrder(c) : null;
        c.close();
        return o;
    }

    /** Tổng COD shipper đang giữ, chờ admin nhận bàn giao (đơn COMPLETED + chưa thanh toán). */
    public int sumUnsettledCod() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT IFNULL(SUM(total_price),0) FROM orders " +
                        "WHERE status='COMPLETED' AND payment_status='UNPAID'" +
                        " AND IFNULL(payment_method,'') NOT LIKE 'Chuyển khoản%'", null);
        int v = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return v;
    }

    /** Admin xác nhận đã nhận COD: đánh dấu các đơn COD đã bàn giao là PAID. Trả về số đơn. */
    public int settleAllCod() {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("payment_status", "PAID");
        return db.update("orders", cv,
                "status='COMPLETED' AND payment_status='UNPAID'" +
                        " AND IFNULL(payment_method,'') NOT LIKE 'Chuyển khoản%'", null);
    }

    /** Một đơn theo id (null nếu không có). */
    public Order getOrderById(int id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM orders WHERE id = ? LIMIT 1",
                new String[]{String.valueOf(id)});
        Order o = c.moveToFirst() ? cursorToOrder(c) : null;
        c.close();
        return o;
    }

    /**
     * Cập nhật trạng thái đơn hàng (RUNNING, COMPLETED, CANCELLED).
     */
    public boolean updateOrderStatus(int orderId, String status, String statusLabel) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("status", status);
        cv.put("status_label", statusLabel);
        cv.put("stage", OrderFlow.fromLegacy(status, statusLabel));
        int rows = db.update("orders", cv, "id = ?", new String[]{String.valueOf(orderId)});
        return rows > 0;
    }

    /**
     * Đánh dấu thông báo đã đọc.
     */
    public boolean markNotificationRead(int notifId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_read", 1);
        int rows = db.update("notifications", cv, "id = ?", new String[]{String.valueOf(notifId)});
        return rows > 0;
    }

    /**
     * Đánh dấu tất cả thông báo của người dùng đã đọc.
     */
    public boolean markAllNotificationsRead(int userId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_read", 1);
        int rows;
        if (userId > 0) {
            rows = db.update("notifications", cv, "user_id = ?", new String[]{String.valueOf(userId)});
        } else {
            rows = db.update("notifications", cv, null, null);
        }
        return rows > 0;
    }

    /**
     * Cập nhật thông tin hồ sơ người dùng.
     */
    public boolean updateUserProfile(int userId, String name, String phone, String email) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        if (name != null && !name.trim().isEmpty()) {
            cv.put("name", name.trim());
        }
        if (phone != null && !phone.trim().isEmpty()) {
            cv.put("phone", phone.trim());
        }
        if (email != null && !email.trim().isEmpty()) {
            cv.put("email", email.trim());
        }
        if (cv.size() == 0) return false;
        int rows = db.update("users", cv, "id = ?", new String[]{String.valueOf(userId)});
        return rows > 0;
    }

    /**
     * Cập nhật địa chỉ mặc định của người dùng.
     */
    public boolean updateUserDefaultAddress(int userId, String address) {
        if (address == null || address.trim().isEmpty()) return false;
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("default_address", address.trim());
        int rows = db.update("users", cv, "id = ?", new String[]{String.valueOf(userId)});
        return rows > 0;
    }

    // ==========================================
    // QUẢN LÝ TIN NHẮN HỖ TRỢ / KHIẾU NẠI -> ADMIN
    // ==========================================

    /**
     * Gửi tin nhắn hỗ trợ / sự cố / khiếu nại từ bất kỳ vai trò nào (CUSTOMER, SHIPPER, SHOP, STAFF, AUTH)
     * tới hộp thư Admin và tạo thông báo tức thời cho tài khoản Admin.
     */
    public long submitSupportTicket(int senderUserId, String senderRole, String senderName,
                                    String senderPhone, String orderCode, String category,
                                    String title, String content) {
        SQLiteDatabase db = getWritableDatabase();
        String role = (senderRole == null || senderRole.trim().isEmpty())
                ? "CUSTOMER" : senderRole.trim().toUpperCase(Locale.ROOT);
        String name = (senderName == null || senderName.trim().isEmpty())
                ? SupportTicket.roleLabelOf(role) : senderName.trim();
        String phone = senderPhone == null ? "" : senderPhone.trim();
        String order = orderCode == null ? "" : orderCode.trim();
        String cat = (category == null || category.trim().isEmpty()) ? "Hỗ trợ" : category.trim();
        String safeTitle = (title == null || title.trim().isEmpty()) ? cat : title.trim();
        String safeContent = content == null ? "" : content.trim();
        String now = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date());
        String prefix = cat.toLowerCase(Locale.ROOT).contains("khiếu") ? "KN-" : "HT-";
        String ticketCode = prefix + String.format(Locale.US, "%04d", (System.currentTimeMillis() % 9000) + 1000);

        long id = insertSupportTicketRow(db, ticketCode, senderUserId, role, name, phone,
                order, cat, safeTitle, safeContent, SupportTicket.STATUS_NEW, "", now, now);

        // Tạo thông báo gửi thẳng đến tài khoản Admin
        int adminId = findFirstUserIdByRole(db, "ADMIN");
        if (adminId > 0) {
            String notifTitle = "[" + SupportTicket.roleLabelOf(role) + "] " + safeTitle;
            String notifContent = (order.isEmpty() ? "" : (order + " · ")) + name
                    + (phone.isEmpty() ? "" : (" (" + phone + ")"))
                    + ": " + safeContent;
            insertNotification(db, adminId, notifTitle, notifContent, "SUPPORT", 0, "Vừa xong");
        }
        return id;
    }

    private int findFirstUserIdByRole(SQLiteDatabase db, String role) {
        Cursor c = db.rawQuery("SELECT id FROM users WHERE role = ? ORDER BY id ASC LIMIT 1",
                new String[]{role});
        int id = -1;
        if (c.moveToFirst()) {
            id = c.getInt(0);
        }
        c.close();
        return id;
    }

    public List<SupportTicket> getAllSupportTickets() {
        return getSupportTicketsByStatus(null);
    }

    public List<SupportTicket> getSupportTicketsByStatus(String status) {
        List<SupportTicket> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c;
        if (status == null || status.trim().isEmpty() || "ALL".equalsIgnoreCase(status)) {
            c = db.rawQuery("SELECT * FROM support_tickets ORDER BY id DESC", null);
        } else {
            c = db.rawQuery("SELECT * FROM support_tickets WHERE status = ? ORDER BY id DESC",
                    new String[]{status.trim().toUpperCase(Locale.ROOT)});
        }
        while (c.moveToNext()) {
            list.add(cursorToSupportTicket(c));
        }
        c.close();
        return list;
    }

    public List<SupportTicket> getSupportTicketsByUser(int userId) {
        List<SupportTicket> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM support_tickets WHERE user_id = ? ORDER BY id DESC",
                new String[]{String.valueOf(userId)});
        while (c.moveToNext()) {
            list.add(cursorToSupportTicket(c));
        }
        c.close();
        return list;
    }

    public SupportTicket getSupportTicketById(int ticketId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM support_tickets WHERE id = ?",
                new String[]{String.valueOf(ticketId)});
        SupportTicket ticket = null;
        if (c.moveToFirst()) {
            ticket = cursorToSupportTicket(c);
        }
        c.close();
        return ticket;
    }

    public int countSupportTicketsByStatus(String status) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c;
        if (status == null || status.trim().isEmpty() || "ALL".equalsIgnoreCase(status)) {
            c = db.rawQuery("SELECT COUNT(*) FROM support_tickets", null);
        } else {
            c = db.rawQuery("SELECT COUNT(*) FROM support_tickets WHERE status = ?",
                    new String[]{status.trim().toUpperCase(Locale.ROOT)});
        }
        int count = 0;
        if (c.moveToFirst()) {
            count = c.getInt(0);
        }
        c.close();
        return count;
    }

    public int countOpenSupportTickets() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM support_tickets WHERE status != ?",
                new String[]{SupportTicket.STATUS_RESOLVED});
        int count = 0;
        if (c.moveToFirst()) {
            count = c.getInt(0);
        }
        c.close();
        return count;
    }

    /**
     * Admin cập nhật trạng thái và phản hồi cho tin nhắn hỗ trợ/khiếu nại,
     * đồng thời gửi thông báo ngược lại cho người gửi (nếu có userId).
     */
    public boolean replySupportTicket(int ticketId, String newStatus, String adminReply) {
        SQLiteDatabase db = getWritableDatabase();
        SupportTicket existing = getSupportTicketById(ticketId);
        if (existing == null) return false;

        String status = (newStatus == null || newStatus.trim().isEmpty())
                ? SupportTicket.STATUS_IN_PROGRESS
                : newStatus.trim().toUpperCase(Locale.ROOT);
        String reply = adminReply == null ? "" : adminReply.trim();
        String now = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date());

        ContentValues cv = new ContentValues();
        cv.put("status", status);
        cv.put("admin_reply", reply);
        cv.put("updated_at", now);
        int rows = db.update("support_tickets", cv, "id = ?", new String[]{String.valueOf(ticketId)});

        if (rows > 0 && existing.userId > 0) {
            String notifTitle = "Admin đã phản hồi " + existing.ticketCode;
            String notifContent = !reply.isEmpty()
                    ? reply
                    : ("Yêu cầu \"" + existing.title + "\" đã được cập nhật trạng thái: "
                    + SupportTicket.statusLabelOf(status));
            insertNotification(db, existing.userId, notifTitle, notifContent, "SYSTEM", 0, "Vừa xong");
        }
        return rows > 0;
    }

    private SupportTicket cursorToSupportTicket(Cursor c) {
        return new SupportTicket(
                c.getInt(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("ticket_code")),
                c.getInt(c.getColumnIndexOrThrow("user_id")),
                c.getString(c.getColumnIndexOrThrow("sender_role")),
                c.getString(c.getColumnIndexOrThrow("sender_name")),
                c.getString(c.getColumnIndexOrThrow("sender_phone")),
                c.getString(c.getColumnIndexOrThrow("order_code")),
                c.getString(c.getColumnIndexOrThrow("category")),
                c.getString(c.getColumnIndexOrThrow("title")),
                c.getString(c.getColumnIndexOrThrow("content")),
                c.getString(c.getColumnIndexOrThrow("status")),
                c.getString(c.getColumnIndexOrThrow("admin_reply")),
                c.getString(c.getColumnIndexOrThrow("created_at")),
                c.getString(c.getColumnIndexOrThrow("updated_at"))
        );
    }

    // ===================== ĐÁNH GIÁ (reviews) =====================

    private void ensureReviewsTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS reviews (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "order_id INTEGER, " +
                "order_code TEXT, " +
                "user_id INTEGER, " +
                "customer_name TEXT, " +
                "shop_name TEXT, " +
                "shipper_name TEXT, " +
                "shop_stars INTEGER, " +
                "shipper_stars INTEGER, " +
                "tags TEXT, " +
                "comment TEXT, " +
                "photo_count INTEGER, " +
                "photo_uris TEXT, " +
                "shop_reply TEXT, " +
                "shop_reply_at TEXT, " +
                "created_at TEXT" +
                ")");
        String[] extraCols = {
                "ALTER TABLE reviews ADD COLUMN customer_name TEXT",
                "ALTER TABLE reviews ADD COLUMN photo_uris TEXT",
                "ALTER TABLE reviews ADD COLUMN shop_reply TEXT",
                "ALTER TABLE reviews ADD COLUMN shop_reply_at TEXT"
        };
        for (String sql : extraCols) {
            try {
                db.execSQL(sql);
            } catch (Exception ignore) {
                // cột đã tồn tại
            }
        }
    }

    /** Lấy đơn cụ thể theo id (nếu có) hoặc đơn gần nhất phù hợp để đánh giá. */
    public Order getOrderToReview(int userId, int preferredOrderId) {
        if (preferredOrderId > 0) {
            Order target = getOrderById(preferredOrderId);
            if (target != null && (userId <= 0 || target.userId == userId)) {
                return target;
            }
        }
        return getLatestOrderToReview(userId);
    }

    /** Đơn gần nhất của khách để đánh giá: ưu tiên đơn đã hoàn tất chưa đánh giá. */
    public Order getLatestOrderToReview(int userId) {
        List<Order> done = getOrdersByUserAndStatus(userId, "COMPLETED");
        for (Order o : done) {
            if (!hasReviewForOrder(o.id)) return o;
        }
        if (!done.isEmpty()) return done.get(0);
        Order latestUnreviewed = null;
        Order latest = null;
        for (Order o : getAllOrders()) {
            if (o.userId == userId) {
                if (latest == null || o.id > latest.id) latest = o;
                if (!hasReviewForOrder(o.id) && (latestUnreviewed == null || o.id > latestUnreviewed.id)) {
                    latestUnreviewed = o;
                }
            }
        }
        return latestUnreviewed != null ? latestUnreviewed : latest;
    }

    public boolean hasReviewForOrder(int orderId) {
        SQLiteDatabase db = getWritableDatabase();
        ensureReviewsTable(db);
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM reviews WHERE order_id = ?",
                new String[]{String.valueOf(orderId)});
        boolean has = c.moveToFirst() && c.getInt(0) > 0;
        c.close();
        return has;
    }

    public Review getReviewByOrderId(int orderId) {
        if (orderId <= 0) return null;
        SQLiteDatabase db = getWritableDatabase();
        ensureReviewsTable(db);
        Cursor c = db.rawQuery(
                "SELECT r.*, o.service_type, o.weight_kg FROM reviews r " +
                        "LEFT JOIN orders o ON r.order_id = o.id WHERE r.order_id = ? LIMIT 1",
                new String[]{String.valueOf(orderId)});
        Review review = c.moveToFirst() ? cursorToReview(c) : null;
        c.close();
        return review;
    }

    /** Overload giữ tương thích với các caller không truyền danh sách ảnh. */
    public long insertReview(Order order, int userId, int shopStars, int shipperStars,
                             String tags, String comment, int photoCount, String createdAt) {
        return insertReview(order, userId, shopStars, shipperStars, tags, comment, photoCount, "", createdAt);
    }

    /**
     * Lưu đánh giá, cập nhật điểm trung bình + số lượt đánh giá của tiệm VÀ của shipper,
     * đồng thời gửi thông báo cho Shop và Shipper.
     */
    public long insertReview(Order order, int userId, int shopStars, int shipperStars,
                             String tags, String comment, int photoCount, String photoUris, String createdAt) {
        SQLiteDatabase db = getWritableDatabase();
        ensureReviewsTable(db);

        User customer = getUser(userId);
        String customerName = (customer != null && customer.name != null && !customer.name.trim().isEmpty())
                ? customer.name.trim() : "Khách hàng";

        ContentValues cv = new ContentValues();
        cv.put("order_id", order != null ? order.id : 0);
        cv.put("order_code", order != null ? order.orderCode : "");
        cv.put("user_id", userId);
        cv.put("customer_name", customerName);
        cv.put("shop_name", order != null ? order.shopName : "");
        cv.put("shipper_name", order != null ? order.shipperName : "");
        cv.put("shop_stars", shopStars);
        cv.put("shipper_stars", shipperStars);
        cv.put("tags", tags == null ? "" : tags);
        cv.put("comment", comment == null ? "" : comment);
        cv.put("photo_count", photoCount);
        cv.put("photo_uris", photoUris == null ? "" : photoUris);
        cv.put("shop_reply", "");
        cv.put("shop_reply_at", "");
        cv.put("created_at", createdAt);
        long id = db.insert("reviews", null, cv);

        if (id > 0 && order != null && order.shopName != null && !order.shopName.trim().isEmpty()) {
            Cursor c = db.rawQuery("SELECT id, rating, review_count FROM shops WHERE name = ? LIMIT 1",
                    new String[]{order.shopName});
            if (c.moveToFirst()) {
                int shopId = c.getInt(0);
                double rating = c.getDouble(1);
                int count = c.getInt(2);
                double newRating = (rating * count + shopStars) / (count + 1);
                ContentValues sv = new ContentValues();
                sv.put("rating", Math.round(newRating * 10) / 10.0);
                sv.put("review_count", count + 1);
                db.update("shops", sv, "id = ?", new String[]{String.valueOf(shopId)});
            }
            c.close();

            int shopUserId = findFirstUserIdByRole(db, "SHOP");
            if (shopUserId > 0) {
                String msg = customerName + " vừa đánh giá " + shopStars + "★"
                        + (comment != null && !comment.trim().isEmpty() ? ": \"" + comment.trim() + "\"" : "");
                insertNotification(db, shopUserId,
                        "Đánh giá mới cho " + order.shopName + " (" + order.orderCode + ")",
                        msg, "REVIEW", 0, "Vừa xong");
            }
        }

        if (id > 0 && order != null && order.shipperName != null
                && !order.shipperName.trim().isEmpty()
                && !"Chưa phân công".equalsIgnoreCase(order.shipperName.trim())) {
            String shipName = order.shipperName.trim();
            Cursor sc = db.rawQuery(
                    "SELECT AVG(shipper_stars) FROM reviews WHERE shipper_name = ? AND shipper_stars > 0",
                    new String[]{shipName});
            if (sc.moveToFirst()) {
                double avgShip = sc.getDouble(0);
                ContentValues uv = new ContentValues();
                uv.put("rating", Math.round(avgShip * 10) / 10.0);
                db.update("users", uv, "role = 'SHIPPER' AND name = ?", new String[]{shipName});
            }
            sc.close();

            Cursor su = db.rawQuery(
                    "SELECT id FROM users WHERE role = 'SHIPPER' AND name = ? ORDER BY id ASC LIMIT 1",
                    new String[]{shipName});
            if (su.moveToFirst()) {
                int shipperUserId = su.getInt(0);
                String msg = customerName + " chấm " + shipperStars + "★ cho chuyến giao nhận"
                        + (comment != null && !comment.trim().isEmpty() ? ": \"" + comment.trim() + "\"" : ".");
                insertNotification(db, shipperUserId,
                        "Bạn nhận được đánh giá " + shipperStars + "★ (" + order.orderCode + ")",
                        msg, "REVIEW", 0, "Vừa xong");
            }
            su.close();
        }
        return id;
    }

    /** Danh sách đánh giá của một tiệm giặt (hoặc tất cả nếu shopName rỗng), mới nhất trước. */
    public List<Review> getReviewsForShop(String shopName) {
        List<Review> list = new ArrayList<>();
        SQLiteDatabase db = getWritableDatabase();
        ensureReviewsTable(db);
        Cursor c;
        if (shopName == null || shopName.trim().isEmpty()) {
            c = db.rawQuery(
                    "SELECT r.*, o.service_type, o.weight_kg FROM reviews r " +
                            "LEFT JOIN orders o ON r.order_id = o.id ORDER BY r.id DESC",
                    null);
        } else {
            c = db.rawQuery(
                    "SELECT r.*, o.service_type, o.weight_kg FROM reviews r " +
                            "LEFT JOIN orders o ON r.order_id = o.id " +
                            "WHERE r.shop_name = ? ORDER BY r.id DESC",
                    new String[]{shopName.trim()});
        }
        while (c.moveToNext()) list.add(cursorToReview(c));
        c.close();
        return list;
    }

    /** Danh sách đánh giá mà một Shipper nhận được, mới nhất trước. */
    public List<Review> getReviewsForShipper(String shipperName) {
        List<Review> list = new ArrayList<>();
        if (shipperName == null || shipperName.trim().isEmpty()) return list;
        SQLiteDatabase db = getWritableDatabase();
        ensureReviewsTable(db);
        Cursor c = db.rawQuery(
                "SELECT r.*, o.service_type, o.weight_kg FROM reviews r " +
                        "LEFT JOIN orders o ON r.order_id = o.id " +
                        "WHERE r.shipper_name = ? AND r.shipper_stars > 0 ORDER BY r.id DESC",
                new String[]{shipperName.trim()});
        while (c.moveToNext()) list.add(cursorToReview(c));
        c.close();
        return list;
    }

    /** Chủ tiệm phản hồi công khai một đánh giá và gửi thông báo cho khách hàng. */
    public boolean replyToShopReview(int reviewId, String replyText) {
        String clean = replyText == null ? "" : replyText.trim();
        if (reviewId <= 0 || clean.isEmpty()) return false;
        SQLiteDatabase db = getWritableDatabase();
        ensureReviewsTable(db);
        String now = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date());
        ContentValues cv = new ContentValues();
        cv.put("shop_reply", clean);
        cv.put("shop_reply_at", now);
        int rows = db.update("reviews", cv, "id = ?", new String[]{String.valueOf(reviewId)});
        if (rows > 0) {
            Cursor c = db.rawQuery("SELECT user_id, shop_name, order_code FROM reviews WHERE id = ?",
                    new String[]{String.valueOf(reviewId)});
            if (c.moveToFirst()) {
                int customerId = c.getInt(0);
                String shopName = c.getString(1);
                String orderCode = c.getString(2);
                if (customerId > 0) {
                    insertNotification(db, customerId,
                            (shopName != null && !shopName.isEmpty() ? shopName : "Cửa hàng")
                                    + " đã phản hồi đánh giá " + (orderCode != null ? orderCode : ""),
                            clean, "REVIEW", 0, "Vừa xong");
                }
            }
            c.close();
        }
        return rows > 0;
    }

    private Review cursorToReview(Cursor c) {
        Review r = new Review();
        r.id = c.getInt(c.getColumnIndexOrThrow("id"));
        r.orderId = c.getInt(c.getColumnIndexOrThrow("order_id"));
        r.orderCode = c.getString(c.getColumnIndexOrThrow("order_code"));
        r.userId = c.getInt(c.getColumnIndexOrThrow("user_id"));
        int custIdx = c.getColumnIndex("customer_name");
        r.customerName = custIdx >= 0 ? c.getString(custIdx) : null;
        if (r.customerName == null || r.customerName.trim().isEmpty()) {
            User u = r.userId > 0 ? getUser(r.userId) : null;
            r.customerName = u != null ? u.name : "Khách hàng";
        }
        r.shopName = c.getString(c.getColumnIndexOrThrow("shop_name"));
        r.shipperName = c.getString(c.getColumnIndexOrThrow("shipper_name"));
        r.shopStars = c.getInt(c.getColumnIndexOrThrow("shop_stars"));
        r.shipperStars = c.getInt(c.getColumnIndexOrThrow("shipper_stars"));
        r.tags = c.getString(c.getColumnIndexOrThrow("tags"));
        r.comment = c.getString(c.getColumnIndexOrThrow("comment"));
        r.photoCount = c.getInt(c.getColumnIndexOrThrow("photo_count"));
        int uriIdx = c.getColumnIndex("photo_uris");
        r.photoUris = uriIdx >= 0 ? c.getString(uriIdx) : "";
        int replyIdx = c.getColumnIndex("shop_reply");
        r.shopReply = replyIdx >= 0 ? c.getString(replyIdx) : "";
        int replyAtIdx = c.getColumnIndex("shop_reply_at");
        r.shopReplyAt = replyAtIdx >= 0 ? c.getString(replyAtIdx) : "";
        r.createdAt = c.getString(c.getColumnIndexOrThrow("created_at"));

        int svcIdx = c.getColumnIndex("service_type");
        int wIdx = c.getColumnIndex("weight_kg");
        if (svcIdx >= 0) {
            String svc = c.getString(svcIdx);
            double w = wIdx >= 0 ? c.getDouble(wIdx) : 0;
            if (svc != null && !svc.trim().isEmpty()) {
                r.serviceSummary = w > 0
                        ? String.format(Locale.US, "%s · %.1f kg", svc, w).replace('.', ',')
                        : svc;
            }
        }
        return r;
    }

    // ===================== BỔ SUNG KHIẾU NẠI =====================

    /**
     * Khách gửi thêm thông tin cho một yêu cầu: nối vào nội dung, đánh dấu đang xử lý
     * (nếu đã đóng thì mở lại) và báo cho Admin.
     */
    public boolean appendSupportTicketNote(int ticketId, String note, int attachCount) {
        SupportTicket t = getSupportTicketById(ticketId);
        if (t == null) return false;
        String clean = note == null ? "" : note.trim();
        if (clean.isEmpty() && attachCount <= 0) return false;
        String now = new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date());
        StringBuilder add = new StringBuilder();
        add.append("\n\n[Bổ sung ").append(now).append("] ");
        if (!clean.isEmpty()) add.append(clean);
        if (attachCount > 0) add.append(clean.isEmpty() ? "" : " ").append("(kèm ").append(attachCount).append(" ảnh/tài liệu)");

        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("content", (t.content == null ? "" : t.content) + add);
        if (SupportTicket.STATUS_RESOLVED.equals(t.status)) cv.put("status", SupportTicket.STATUS_IN_PROGRESS);
        cv.put("updated_at", now);
        int rows = db.update("support_tickets", cv, "id = ?", new String[]{String.valueOf(ticketId)});
        if (rows > 0) {
            int adminId = findFirstUserIdByRole(db, "ADMIN");
            if (adminId > 0) {
                insertNotification(db, adminId, "Khách bổ sung " + t.ticketCode,
                        clean.isEmpty() ? "Đính kèm thêm " + attachCount + " ảnh/tài liệu." : clean,
                        "SUPPORT", 0, "Vừa xong");
            }
        }
        return rows > 0;
    }

    /** Khiếu nại mới nhất của khách (bỏ qua tin nhắn hỗ trợ chung). */
    public SupportTicket getLatestComplaintByUser(int userId) {
        for (SupportTicket t : getSupportTicketsByUser(userId)) {
            if (t.category != null && t.category.toLowerCase(Locale.ROOT).contains("khiếu")) return t;
        }
        return null;
    }

    /** Tất cả đơn của một khách, mới nhất trước. */
    public List<Order> getOrdersByUser(int userId) {
        List<Order> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM orders WHERE user_id = ? ORDER BY id DESC",
                new String[]{String.valueOf(userId)});
        while (c.moveToNext()) list.add(cursorToOrder(c));
        c.close();
        return list;
    }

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

    /** Đơn đang mở mà chưa có shipper (để Admin điều phối). */
    public Order getOrderNeedingShipper() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM orders WHERE status IN ('PENDING','RUNNING') " +
                "AND (shipper_name IS NULL OR shipper_name = '' OR shipper_name = 'Chưa phân công') ORDER BY id ASC LIMIT 1", null);
        Order o = c.moveToFirst() ? cursorToOrder(c) : null;
        c.close();
        return o;
    }

    /** Gán shipper cho đơn. */
    public boolean assignShipper(int orderId, String name, String phone) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("shipper_name", name);
        cv.put("shipper_phone", phone);
        return db.update("orders", cv, "id = ?", new String[]{String.valueOf(orderId)}) > 0;
    }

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

    // ===================== TÀI KHOẢN THẬT, MẬT KHẨU & OTP =====================

    public static final int OTP_VALID = 1;
    public static final int OTP_INVALID = 0;
    public static final int OTP_EXPIRED = -1;

    private boolean authSchemaEnsured = false;

    private void ensureAuthSchema(SQLiteDatabase db) {
        if (authSchemaEnsured) return;
        authSchemaEnsured = true;
        try {
            db.execSQL("ALTER TABLE users ADD COLUMN username TEXT");
        } catch (Exception ignore) {
        }
        try {
            db.execSQL("ALTER TABLE users ADD COLUMN password_hash TEXT");
        } catch (Exception ignore) {
        }
        db.execSQL("CREATE TABLE IF NOT EXISTS otp_codes (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "target TEXT, " +
                "channel TEXT, " +
                "purpose TEXT, " +
                "code TEXT, " +
                "expires_at INTEGER, " +
                "used INTEGER DEFAULT 0" +
                ")");

        backfillDefaultCredentials(db);
        ensureTestUserDiepNguyen(db);
    }

    private void backfillDefaultCredentials(SQLiteDatabase db) {
        String defaultPass = PasswordHasher.hash("123456");

        Cursor c = db.rawQuery("SELECT id, email, username, password_hash FROM users", null);
        while (c.moveToNext()) {
            int id = c.getInt(0);
            String email = c.getString(1);
            String username = c.getString(2);
            String passHash = c.getString(3);
            if (username == null || username.trim().isEmpty()) {
                String derived = deriveUsername(email, id);
                ContentValues cv = new ContentValues();
                cv.put("username", derived);
                db.update("users", cv, "id = ?", new String[]{String.valueOf(id)});
            }
            if (passHash == null || passHash.trim().isEmpty()) {
                ContentValues cv = new ContentValues();
                cv.put("password_hash", defaultPass);
                db.update("users", cv, "id = ?", new String[]{String.valueOf(id)});
            }
        }
        c.close();
    }

    private static String deriveUsername(String email, int id) {
        if (email != null && email.contains("@")) {
            String prefix = email.substring(0, email.indexOf('@')).replaceAll("[^a-zA-Z0-9._]", "");
            if (!prefix.isEmpty()) return prefix.toLowerCase(Locale.ROOT);
        }
        return "user" + id;
    }

    private void ensureTestUserDiepNguyen(SQLiteDatabase db) {
        Cursor c = db.rawQuery(
                "SELECT id, password_hash FROM users WHERE username = 'diepnguyen' COLLATE NOCASE OR email = 'thanhdiepcom0@gmail.com' COLLATE NOCASE LIMIT 1",
                null);
        if (c.moveToFirst()) {
            int id = c.getInt(0);
            String existingHash = c.getString(1);
            c.close();
            if (existingHash == null || existingHash.trim().isEmpty()) {
                ContentValues cv = new ContentValues();
                cv.put("username", "diepnguyen");
                cv.put("password_hash", PasswordHasher.hash("diepnguyen123"));
                db.update("users", cv, "id = ?", new String[]{String.valueOf(id)});
            }
            return;
        }
        c.close();

        ContentValues cv = new ContentValues();
        cv.put("role", "CUSTOMER");
        cv.put("username", "diepnguyen");
        cv.put("password_hash", PasswordHasher.hash("diepnguyen123"));
        cv.put("name", "Điệp Nguyễn");
        cv.put("phone", "0384825881");
        cv.put("email", "thanhdiepcom0@gmail.com");
        cv.put("default_address", "613 Âu Cơ, P. 10, Tân Bình, TP.HCM");
        cv.put("wallet_balance", 250000);
        cv.put("rating", 5.0);
        cv.put("total_orders", 0);
        cv.put("approval_status", "APPROVED");
        db.insert("users", null, cv);
    }

    /** Tìm tài khoản theo tên đăng nhập, email hoặc số điện thoại. */
    public User getUserByLoginIdentifier(String identifier) {
        if (identifier == null) return null;
        String q = identifier.trim();
        if (q.isEmpty()) return null;
        User u = getUserByUsername(q);
        if (u != null) return u;
        u = getUserByEmail(q);
        if (u != null) return u;
        return getUserByPhone(q);
    }

    /** Xác thực đăng nhập bằng username/email/SĐT và mật khẩu thật. */
    public User authenticate(String identifier, String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) return null;
        User user = getUserByLoginIdentifier(identifier);
        if (user == null) return null;
        return PasswordHasher.verify(rawPassword, user.passwordHash) ? user : null;
    }

    /**
     * Đăng ký tài khoản mới. Trả về:
     * >0: id user mới; -1: trùng username; -2: trùng email; -3: trùng SĐT.
     */
    public long registerUser(String username, String name, String phone, String email,
                             String rawPassword, String role, String address) {
        String cleanUsername = username == null ? "" : username.trim();
        String cleanEmail = email == null ? "" : email.trim();
        String cleanPhone = phone == null ? "" : phone.trim();
        String normalizedRole = role == null || role.trim().isEmpty() ? "CUSTOMER" : role.trim().toUpperCase(Locale.ROOT);

        if (!cleanUsername.isEmpty() && getUserByUsername(cleanUsername) != null) return -1;
        if (!cleanEmail.isEmpty() && getUserByEmail(cleanEmail) != null) return -2;
        if (!cleanPhone.isEmpty() && getUserByPhone(cleanPhone) != null) return -3;

        SQLiteDatabase db = getWritableDatabase();
        String approval = ("SHIPPER".equals(normalizedRole) || "SHOP".equals(normalizedRole))
                ? "PENDING" : "APPROVED";

        ContentValues cv = new ContentValues();
        cv.put("role", normalizedRole);
        cv.put("username", cleanUsername);
        cv.put("password_hash", PasswordHasher.hash(rawPassword));
        cv.put("name", name == null ? "" : name.trim());
        cv.put("phone", cleanPhone);
        cv.put("email", cleanEmail);
        cv.put("default_address", address == null ? "" : address.trim());
        cv.put("wallet_balance", 0);
        cv.put("rating", 5.0);
        cv.put("total_orders", 0);
        cv.put("approval_status", approval);

        long id = db.insert("users", null, cv);
        if (id > 0 && "PENDING".equals(approval)) {
            User admin = getUserByRole("ADMIN");
            if (admin != null) {
                notifyUser(admin.id,
                        "Hồ sơ " + ("SHIPPER".equals(normalizedRole) ? "shipper" : "cửa hàng") + " mới chờ duyệt",
                        name + " · " + cleanPhone);
            }
            addAdminLog("PARTNER", "Đăng ký đối tác mới: " + name, "Tài khoản #" + id + " (" + normalizedRole + ")");
        }
        return id;
    }

    /** Cập nhật mật khẩu mới cho người dùng (và đồng bộ hồ sơ đối tác gắn cùng email nếu có). */
    public boolean updatePassword(int userId, String newRawPassword) {
        if (userId <= 0 || newRawPassword == null || newRawPassword.isEmpty()) return false;
        SQLiteDatabase db = getWritableDatabase();
        String hash = PasswordHasher.hash(newRawPassword);
        ContentValues cv = new ContentValues();
        cv.put("password_hash", hash);
        int updated = db.update("users", cv, "id = ?", new String[]{String.valueOf(userId)});
        User u = getUser(userId);
        if (u != null && u.email != null && !u.email.trim().isEmpty()) {
            db.update("users", cv, "email = ? COLLATE NOCASE", new String[]{u.email.trim()});
        }
        return updated > 0;
    }

    /** Sinh mã OTP 6 chữ số ngẫu nhiên có thời hạn ttlSeconds, lưu vào bảng otp_codes. */
    public String createOtp(String target, String channel, String purpose, int ttlSeconds) {
        String cleanTarget = normalizeOtpTarget(target);
        String cleanPurpose = purpose == null ? "LOGIN" : purpose.trim().toUpperCase(Locale.ROOT);
        String cleanChannel = channel == null ? "LOCAL" : channel.trim().toUpperCase(Locale.ROOT);
        int codeNum = new SecureRandom().nextInt(900000) + 100000;
        String code = String.valueOf(codeNum);
        long expiresAt = System.currentTimeMillis() + (ttlSeconds * 1000L);

        SQLiteDatabase db = getWritableDatabase();
        ContentValues invalidate = new ContentValues();
        invalidate.put("used", 1);
        db.update("otp_codes", invalidate, "target = ? AND purpose = ? AND used = 0",
                new String[]{cleanTarget, cleanPurpose});

        ContentValues cv = new ContentValues();
        cv.put("target", cleanTarget);
        cv.put("channel", cleanChannel);
        cv.put("purpose", cleanPurpose);
        cv.put("code", code);
        cv.put("expires_at", expiresAt);
        cv.put("used", 0);
        db.insert("otp_codes", null, cv);
        return code;
    }

    /** Xác minh mã OTP. Trả về OTP_VALID (1), OTP_EXPIRED (-1), hoặc OTP_INVALID (0). */
    public int verifyOtp(String target, String purpose, String code) {
        String cleanTarget = normalizeOtpTarget(target);
        String cleanPurpose = purpose == null ? "LOGIN" : purpose.trim().toUpperCase(Locale.ROOT);
        String cleanCode = code == null ? "" : code.trim();
        if (cleanTarget.isEmpty() || cleanCode.isEmpty()) return OTP_INVALID;

        SQLiteDatabase db = getWritableDatabase();
        Cursor c = db.rawQuery(
                "SELECT id, code, expires_at FROM otp_codes WHERE target = ? AND purpose = ? AND used = 0 ORDER BY id DESC LIMIT 1",
                new String[]{cleanTarget, cleanPurpose});
        if (!c.moveToFirst()) {
            c.close();
            return OTP_INVALID;
        }
        int id = c.getInt(0);
        String storedCode = c.getString(1);
        long expiresAt = c.getLong(2);
        c.close();

        if (!cleanCode.equals(storedCode)) {
            return OTP_INVALID;
        }
        if (System.currentTimeMillis() > expiresAt) {
            return OTP_EXPIRED;
        }
        ContentValues cv = new ContentValues();
        cv.put("used", 1);
        db.update("otp_codes", cv, "id = ?", new String[]{String.valueOf(id)});
        return OTP_VALID;
    }

    private static String normalizeOtpTarget(String target) {
        if (target == null) return "";
        String t = target.trim();
        if (t.contains("@")) return t.toLowerCase(Locale.ROOT);
        String d = normalizePhoneDigits(t);
        return d.length() >= 8 ? d : t.toLowerCase(Locale.ROOT);
    }

    // ===================== LUỒNG XỬ LÝ ĐƠN (OrderFlow) =====================

    private void ensureOrderStage(SQLiteDatabase db) {
        try {
            db.execSQL("ALTER TABLE orders ADD COLUMN stage TEXT");
        } catch (Exception ignore) {
            // cột đã có
        }
        Cursor c = db.rawQuery("SELECT id, status, status_label FROM orders WHERE stage IS NULL OR stage = ''", null);
        List<Object[]> rows = new ArrayList<>();
        while (c.moveToNext()) rows.add(new Object[]{c.getInt(0), c.getString(1), c.getString(2)});
        c.close();
        for (Object[] r : rows) {
            String stage = OrderFlow.fromLegacy((String) r[1], (String) r[2]);
            ContentValues cv = new ContentValues();
            cv.put("stage", stage);
            cv.put("status_label", OrderFlow.label(stage));
            db.update("orders", cv, "id = ?", new String[]{String.valueOf(r[0])});
        }
    }

    /** Kết quả chuyển bước. */
    public static final class AdvanceResult {
        public final boolean ok;
        public final String message;
        AdvanceResult(boolean ok, String message) { this.ok = ok; this.message = message; }
    }

    /**
     * Chuyển đơn sang bước {@code toStage} nếu vai trò được phép và đúng thứ tự.
     * Cập nhật status/status_label/stage và báo cho khách.
     */
    public AdvanceResult advanceOrder(int orderId, String toStage, String role) {
        Order o = getOrderById(orderId);
        if (o == null) return new AdvanceResult(false, "Không tìm thấy đơn");
        if (toStage.equals(o.stage)) return new AdvanceResult(true, OrderFlow.label(toStage));
        if (!OrderFlow.canMove(o.stage, toStage, role)) {
            return new AdvanceResult(false, "Đơn " + o.orderCode + " đang ở bước \"" + OrderFlow.shortLabel(o.stage)
                    + "\" — chưa thể chuyển sang \"" + OrderFlow.shortLabel(toStage) + "\"");
        }
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("stage", toStage);
        cv.put("status", OrderFlow.statusOf(toStage));
        cv.put("status_label", OrderFlow.label(toStage));
        db.update("orders", cv, "id = ?", new String[]{String.valueOf(orderId)});
        notifyUser(o.userId, "Đơn " + o.orderCode + " · " + OrderFlow.shortLabel(toStage), OrderFlow.label(toStage));
        if (OrderFlow.ACCEPTED.equals(toStage) && !hasShipper(o)) {
            Dispatch d = dispatchShipper(o.id, null);
            if (d != null) {
                return new AdvanceResult(true, "Đã nhận đơn · giao chuyến cho " + d.shipper.name
                        + (d.km >= 0 ? String.format(Locale.US, " (%.1f km)", d.km).replace('.', ',') : ""));
            }
            return new AdvanceResult(true, "Đã nhận đơn · chưa có shipper trực tuyến, đã mời tất cả shipper");
        }
        return new AdvanceResult(true, OrderFlow.label(toStage));
    }

    /**
     * Đơn phù hợp nhất để thực hiện bước {@code toStage}: đơn đang mở, đứng trước bước đó
     * và gần nó nhất (cũ nhất trước). Lọc theo tiệm (shopId > 0) hoặc shipper (tên khác null).
     */
    public Order findOrderForStep(String toStage, int shopId, String shipperName) {
        int target = OrderFlow.index(toStage);
        Order best = null;
        int bestIdx = -1;
        for (Order o : getAllOrders()) {
            if (OrderFlow.isClosed(o.stage)) continue;
            if (shopId > 0 && o.shopId != shopId) continue;
            if (shipperName != null && !shipperName.equals(o.shipperName)) continue;
            int i = OrderFlow.index(o.stage);
            if (i < 0 || i >= target) continue;
            if (i > bestIdx || (i == bestIdx && best != null && o.id < best.id)) {
                best = o;
                bestIdx = i;
            }
        }
        return best;
    }

    /** Tiệm của tài khoản chủ tiệm (khớp số điện thoại); null nếu không xác định. */
    public Shop getShopOfOwner(int userId) {
        User u = getUser(userId);
        if (u == null || u.phone == null) return null;
        String key = u.phone.replaceAll("[^0-9]", "");
        if (key.isEmpty()) return null;
        Shop found = null;
        for (Shop s : getAllShops()) {
            if (s.phone != null && key.equals(s.phone.replaceAll("[^0-9]", ""))) {
                if (found != null) return null; // nhiều tiệm trùng số → không đoán
                found = s;
            }
        }
        return found;
    }

    // ===================== ĐIỀU PHỐI SHIPPER =====================

    /** Shipper được coi là "đang bật app" nếu bật Trực tuyến và có tín hiệu trong 15 phút. */
    public static final long ONLINE_WINDOW_MS = 15 * 60 * 1000L;
    /** Mỗi chuyến đang chạy được tính như xa thêm 1,5 km (ưu tiên người rảnh). */
    private static final double BUSY_PENALTY_KM = 1.5;

    private void ensureShipperPresence(SQLiteDatabase db) {
        for (String col : new String[]{"is_online INTEGER DEFAULT 0", "last_seen INTEGER DEFAULT 0",
                "last_lat REAL", "last_lng REAL"}) {
            try { db.execSQL("ALTER TABLE users ADD COLUMN " + col); } catch (Exception ignore) { /* đã có */ }
        }
        // Chỉ giữ shipper THẬT trên đơn đang mở: tên không thuộc tài khoản shipper nào thì gỡ.
        try {
            db.execSQL("UPDATE orders SET shipper_name = '', shipper_phone = '' " +
                    "WHERE IFNULL(stage,'') NOT IN ('DONE','REJECTED','CANCELLED') " +
                    "AND IFNULL(shipper_name,'') <> '' " +
                    "AND shipper_name NOT IN (SELECT name FROM users WHERE role = 'SHIPPER')");
        } catch (Exception ignore) { /* cột stage chưa có ở lần mở đầu */ }
    }

    /** Shipper bật/tắt nhận chuyến; ghi nhận thời điểm và vị trí (nếu có). */
    public void setShipperPresence(int userId, boolean online, Double lat, Double lng) {
        ContentValues cv = new ContentValues();
        cv.put("is_online", online ? 1 : 0);
        cv.put("last_seen", System.currentTimeMillis());
        if (lat != null && lng != null) {
            cv.put("last_lat", lat);
            cv.put("last_lng", lng);
        }
        getWritableDatabase().update("users", cv, "id = ?", new String[]{String.valueOf(userId)});
    }

    /** Thông tin một shipper so với một điểm (thường là tiệm). */
    public static final class ShipperCandidate {
        public User shipper;
        public double km;
        public boolean online;
        public int activeTrips;
        public boolean approxLocation;
    }

    /** Kết quả điều phối. */
    public static final class Dispatch {
        public final User shipper;
        public final double km;
        public final boolean online;
        Dispatch(User u, double km, boolean online) { this.shipper = u; this.km = km; this.online = online; }
    }

    private static boolean hasShipper(Order o) {
        return o.shipperName != null && !o.shipperName.trim().isEmpty() && !"Chưa phân công".equals(o.shipperName.trim());
    }

    private static double haversineKm(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1), dLng = Math.toRadians(lng2 - lng1);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }

    /** Toạ độ tiệm của đơn (mốc demo nếu không có). */
    private double[] shopPoint(int shopId) {
        Shop sh = getShopById(shopId);
        if (sh != null && (sh.latitude != 0 || sh.longitude != 0)) return new double[]{sh.latitude, sh.longitude};
        return new double[]{10.79480, 106.72050};
    }

    /** Đánh giá mọi shipper đã duyệt so với tiệm của đơn. */
    public List<ShipperCandidate> rankShippers(int shopId) {
        double[] p = shopPoint(shopId);
        long now = System.currentTimeMillis();
        List<ShipperCandidate> out = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery("SELECT id, IFNULL(is_online,0), IFNULL(last_seen,0), last_lat, last_lng, approval_status " +
                "FROM users WHERE role = 'SHIPPER'", null);
        List<Object[]> raw = new ArrayList<>();
        while (c.moveToNext()) {
            raw.add(new Object[]{c.getInt(0), c.getInt(1), c.getLong(2),
                    c.isNull(3) ? null : c.getDouble(3), c.isNull(4) ? null : c.getDouble(4), c.getString(5)});
        }
        c.close();
        for (Object[] r : raw) {
            String approval = (String) r[5];
            if (approval != null && !"APPROVED".equals(approval)) continue;
            User u = getUser((Integer) r[0]);
            if (u == null) continue;
            ShipperCandidate cand = new ShipperCandidate();
            cand.shipper = u;
            cand.online = (Integer) r[1] == 1 && now - (Long) r[2] <= ONLINE_WINDOW_MS;
            if (r[3] != null && r[4] != null) {
                cand.km = haversineKm(p[0], p[1], (Double) r[3], (Double) r[4]);
            } else {
                cand.km = -1; // chưa có GPS thật
            }
            Cursor t = db.rawQuery("SELECT COUNT(*) FROM orders WHERE shipper_name = ? AND status = 'RUNNING'",
                    new String[]{u.name});
            cand.activeTrips = t.moveToFirst() ? t.getInt(0) : 0;
            t.close();
            out.add(cand);
        }
        // Trực tuyến trước; rồi tới khoảng cách có tính độ bận.
        // Trực tuyến trước; có GPS trước; rồi gần nhất (tính cả độ bận).
        out.sort((a, b) -> {
            if (a.online != b.online) return a.online ? -1 : 1;
            boolean ga = a.km >= 0, gb = b.km >= 0;
            if (ga != gb) return ga ? -1 : 1;
            return Double.compare(a.km + a.activeTrips * BUSY_PENALTY_KM, b.km + b.activeTrips * BUSY_PENALTY_KM);
        });
        return out;
    }

    /**
     * Chọn shipper phù hợp nhất cho đơn và gửi chuyến:
     * ưu tiên đang bật app, gần tiệm nhất, ít chuyến đang chạy. {@code excludeName} để tìm người khác.
     */
    public Dispatch dispatchShipper(int orderId, String excludeName) {
        Order o = getOrderById(orderId);
        if (o == null) return null;
        List<ShipperCandidate> ranked = rankShippers(o.shopId);
        ShipperCandidate pick = null;
        for (ShipperCandidate c : ranked) {
            if (!c.online) continue;
            if (excludeName != null && excludeName.equals(c.shipper.name)) continue;
            pick = c;
            break;
        }
        if (pick == null) {
            // Không ai trực tuyến: để trống, mời mọi shipper đã duyệt — ai mở app nhận trước.
            if (hasShipper(o)) assignShipper(o.id, "", "");
            for (ShipperCandidate c : ranked) {
                notifyUser(c.shipper.id, "Có chuyến lấy đồ chờ nhận · " + o.orderCode,
                        "Lấy tại " + o.pickupAddress + " → mang tới " + o.shopName + ". Bật Trực tuyến để nhận chuyến.");
            }
            return null;
        }
        assignShipper(o.id, pick.shipper.name, pick.shipper.phone == null ? "" : pick.shipper.phone);
        String km = pick.km >= 0 ? " Tiệm cách bạn ~" + String.format(Locale.US, "%.1f", pick.km).replace('.', ',') + " km." : "";
        notifyUser(pick.shipper.id, "Chuyến lấy đồ mới · " + o.orderCode,
                "Lấy tại " + o.pickupAddress + " → mang tới " + o.shopName + "." + km + " Mở app để nhận chuyến.");
        notifyUser(o.userId, "Đã có shipper cho đơn " + o.orderCode,
                pick.shipper.name + (pick.shipper.phone != null ? " · " + pick.shipper.phone : "") + " sẽ đến lấy đồ.");
        return new Dispatch(pick.shipper, pick.km, pick.online);
    }

    /** Thông tin shipper đang được gán cho đơn (null nếu chưa có). */
    public ShipperCandidate assignedShipperInfo(Order o) {
        if (!hasShipper(o)) return null;
        for (ShipperCandidate c : rankShippers(o.shopId)) {
            if (o.shipperName.equals(c.shipper.name)) return c;
        }
        ShipperCandidate c = new ShipperCandidate();
        c.shipper = new User(0, "SHIPPER", o.shipperName, o.shipperPhone, "", "", 0, 0, 0);
        c.km = -1;
        return c;
    }

    /** Shipper có đang bật nhận chuyến không (cờ đã lưu, chưa xét thời gian). */
    public boolean isShipperOnlineFlag(int userId) {
        Cursor c = getReadableDatabase().rawQuery("SELECT IFNULL(is_online,0) FROM users WHERE id = ?",
                new String[]{String.valueOf(userId)});
        boolean on = c.moveToFirst() && c.getInt(0) == 1;
        c.close();
        return on;
    }
}
