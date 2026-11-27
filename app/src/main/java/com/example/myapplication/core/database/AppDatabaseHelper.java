package com.example.myapplication.core.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.myapplication.core.geo.GeoCenter;
import com.example.myapplication.core.security.PasswordHasher;

import org.json.JSONArray;
import org.json.JSONObject;

import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * AppDatabaseHelper - Cơ sở dữ liệu SQLite chính thống cho Lavo Mini.
 * Quản lý toàn bộ bảng Users, Shops, Orders, Notifications và Services.
 * Tự động bơm full dữ liệu thực tế (mock data) ngay lần đầu khởi chạy.
 */
public class AppDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "giathub_aosach.db";
    private static final int DATABASE_VERSION = 16;
    private static final String[] SYNC_TABLES = {
            "users", "shops", "orders", "notifications", "services",
            "support_tickets", "reviews", "admin_logs", "otp_codes"
    };
    public static final String[] FIRESTORE_TABLES = {
            "users", "shops", "orders", "notifications", "services",
            "support_tickets", "reviews", "admin_logs"
    };

    private static AppDatabaseHelper instance;
    private final Context appContext;
    private volatile Runnable mutationListener;
    private volatile boolean isApplyingRemoteSync = false;
    private volatile boolean allTablesEnsured = false;

    public static int getSchemaVersion() {
        return DATABASE_VERSION;
    }

    public void setMutationListener(Runnable listener) {
        this.mutationListener = listener;
    }

    public void notifyLocalMutation() {
        if (isApplyingRemoteSync) return;
        Runnable listener = this.mutationListener;
        if (listener != null) {
            listener.run();
        }
    }

    public static synchronized AppDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new AppDatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private AppDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.appContext = context.getApplicationContext();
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
                "shipper_id INTEGER, " +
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

        seedInitialData(db);
        ensureAuthSchema(db);
        // Nạp bộ dữ liệu demo để trình diễn / chấm điểm.
        seedDemoData(db);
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

        // v9: xóa trắng toàn bộ dữ liệu demo cũ, chỉ nạp lại 4 tài khoản (diepnguyen, admin,
        // ticonht, huynhtran). Bỏ hẳn vai trò nhân viên và các tài khoản mbbabk.
        if (oldVersion < 9) {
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

        // v10: khớp chuyến shipper theo id thay vì tên. Thêm cột shipper_id cho orders,
        // nạp lại dữ liệu sạch (4 tài khoản + 1 shipper đã duyệt sẵn để test luồng giao).
        if (oldVersion < 10) {
            try { db.execSQL("ALTER TABLE orders ADD COLUMN shipper_id INTEGER"); } catch (Exception ignore) { /* đã có */ }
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

        // v12: xóa trắng toàn bộ dữ liệu cũ.
        if (oldVersion < 12) {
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

        // v13: xóa trắng TOÀN BỘ dữ liệu mẫu kể cả tài khoản admin mặc định.
        if (oldVersion < 13) {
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

        // v14: tạo duy nhất 1 tài khoản Admin mặc định để duyệt đối tác & quản trị.
        if (oldVersion < 14) {
            ensureDefaultAdmin(db);
        }

        // v15/v16: nạp BỘ DỮ LIỆU DEMO (tài khoản mỗi vai trò, shop, đơn, thông báo…) để chấm điểm.
        if (oldVersion < 16) {
            try { db.execSQL("ALTER TABLE orders ADD COLUMN stage TEXT"); } catch (Exception ignore) {}
            try { db.execSQL("ALTER TABLE orders ADD COLUMN shipper_id INTEGER"); } catch (Exception ignore) {}
            createSupportTicketsTable(db);
            ensureReviewsTable(db);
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
            seedDemoData(db);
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

    /** Không tạo dữ liệu mẫu (chỉ tạo duy nhất 1 tài khoản Admin để quản trị và duyệt đối tác). */
    private void seedInitialData(SQLiteDatabase db) {
        ensureDefaultAdmin(db);
    }

    /** Đảm bảo hệ thống luôn có tối thiểu 1 tài khoản Admin nếu chưa tồn tại. */
    private void ensureDefaultAdmin(SQLiteDatabase db) {
        Cursor c = db.rawQuery("SELECT 1 FROM users WHERE role = 'ADMIN' LIMIT 1", null);
        boolean hasAdmin = c.moveToFirst();
        c.close();
        if (!hasAdmin) {
            ContentValues cv = new ContentValues();
            cv.put("role", "ADMIN");
            cv.put("username", "admin");
            cv.put("password_hash", PasswordHasher.hash("admin123"));
            cv.put("name", "Quản trị viên");
            cv.put("phone", "");
            cv.put("email", "");
            cv.put("default_address", "");
            cv.put("wallet_balance", 0);
            cv.put("rating", 5.0);
            cv.put("total_orders", 0);
            cv.put("approval_status", "APPROVED");
            db.insert("users", null, cv);
        }
    }

    /**
     * Nạp BỘ DỮ LIỆU DEMO để trình diễn/chấm điểm: tài khoản mỗi vai trò (có mật khẩu),
     * cửa hàng, bảng giá dịch vụ, đơn ở nhiều trạng thái, thông báo, đánh giá, ticket.
     * Chỉ chạy khi chưa có cửa hàng nào (idempotent) để không nhân đôi.
     *
     * Tài khoản demo (mật khẩu):
     *   admin / admin123       — Quản trị
     *   khachhang / 123456     — Khách hàng
     *   shipper / 123456       — Tài xế (đã duyệt)
     *   cuahang / 123456       — Chủ tiệm (đã duyệt)
     */
    void seedDemoData(SQLiteDatabase db) {
        Cursor sc = db.rawQuery("SELECT COUNT(*) FROM shops", null);
        int shopCount = sc.moveToFirst() ? sc.getInt(0) : 0;
        sc.close();
        if (shopCount > 0) return; // đã có dữ liệu demo

        // Bảo đảm cột stage tồn tại trước khi chèn đơn (onOpen mới backfill sau onCreate).
        try { db.execSQL("ALTER TABLE orders ADD COLUMN stage TEXT"); } catch (Exception ignore) { /* đã có */ }
        try { db.execSQL("ALTER TABLE orders ADD COLUMN shipper_id INTEGER"); } catch (Exception ignore) { /* đã có */ }

        ensureDefaultAdmin(db);

        double lat = com.example.myapplication.core.geo.GeoCenter.LAT;
        double lon = com.example.myapplication.core.geo.GeoCenter.LON;

        // --- Tài khoản mỗi vai trò (đã duyệt, có thể đăng nhập) ---
        int custId = (int) insertUserCred(db, "CUSTOMER", "khachhang", "123456",
                "Nguyễn Minh Anh", "0901234567", "minhanh@gmail.com",
                "613 Âu Cơ, P.Phú Trung, Tân Phú, TP.HCM", 150000, 5.0, 8);
        int shipperId = (int) insertUserCred(db, "SHIPPER", "shipper", "123456",
                "Trần Văn Tài", "0903222333", "vantai.shipper@gmail.com",
                "Xe máy · 59X1-234.56", 0, 4.9, 212);
        String shopPhone = "0907888999";
        int shopOwnerId = (int) insertUserCred(db, "SHOP", "cuahang", "123456",
                "Tiệm Giặt Sạch 24h", shopPhone, "tiemgiat24h@gmail.com",
                "12 Âu Cơ, P.14, Tân Bình, TP.HCM", 0, 4.8, 640);

        // --- Cửa hàng (shop1 trùng SĐT chủ tiệm để chủ tiệm thấy đơn của mình) ---
        int shop1 = (int) insertShopReturnId(db, "Tiệm Giặt Sạch 24h", "12 Âu Cơ, P.14, Tân Bình",
                shopPhone, 4.8, 126, 15000, 0.4, "OPEN", lat + 0.0015, lon + 0.0010,
                "Giặt sấy tiêu chuẩn, Giặt hấp, Ủi phẳng, Chăn ga");
        int shop2 = (int) insertShopReturnId(db, "Lavo Giặt Nhanh", "88 Lạc Long Quân, Q.11",
                "0909111000", 4.6, 88, 18000, 1.2, "OPEN", lat - 0.0030, lon + 0.0025,
                "Giặt sấy tiêu chuẩn, Giặt nhanh 2h, Giao nhận");
        int shop3 = (int) insertShopReturnId(db, "Sạch Thơm Laundry", "27 Trường Chinh, Tân Bình",
                "0912000777", 4.9, 203, 14000, 2.0, "OPEN", lat + 0.0040, lon - 0.0035,
                "Giặt sấy tiêu chuẩn, Chăn ga gối, Ủi phẳng");

        // --- Bảng giá dịch vụ chung ---
        insertService(db, "Giặt sấy tiêu chuẩn", "Giặt + sấy khô, gấp gọn theo cân", 15000, "đ/kg", "ic_service_wash_dry");
        insertService(db, "Giặt hấp cao cấp", "Giặt hấp quần áo vải mỏng, đồ công sở", 25000, "đ/kg", "ic_service_iron");
        insertService(db, "Chăn ga gối", "Giặt chăn ga mền khổ lớn", 30000, "đ/cái", "ic_service_bedding");
        insertService(db, "Giao nhận tận nơi", "Lấy và giao tại nhà trong nội thành", 15000, "đ/đơn", "ic_service_delivery");

        String cPickup = "613 Âu Cơ, P.Phú Trung, Tân Phú";
        String cDeliver = cPickup;
        String shName = "Trần Văn Tài", shPhone = "0903222333", shVehicle = "Xe máy · 59X1-234.56";
        String s1 = "Tiệm Giặt Sạch 24h";

        // ===== ĐƠN — chú trọng tiệm (shop1) & shipper để demo 2 luồng này =====
        // --- Hàng chờ ĐANG CHẠY tại tiệm shop1 (chủ tiệm thấy đầy việc) ---
        insertOrderStage(db, "GH-100", custId, shop1, s1, "Giặt sấy tiêu chuẩn", 4.5, OrderFlow.NEW,
                cPickup, cDeliver, 67500, 15000, "Tiền mặt", "UNPAID", 0, "", "", "", "2026-11-28 08:10", "2026-11-29 18:00");
        insertOrderStage(db, "GH-101", custId, shop1, s1, "Giặt hấp cao cấp", 3.0, OrderFlow.ACCEPTED,
                cPickup, cDeliver, 75000, 15000, "Tiền mặt", "UNPAID", 0, "", "", "", "2026-11-28 09:05", "2026-11-29 18:00");
        insertOrderStage(db, "GH-102", custId, shop1, s1, "Giặt sấy tiêu chuẩn", 5.2, OrderFlow.WASHING,
                cPickup, cDeliver, 78000, 15000, "Chuyển khoản VietQR", "PAID", 0, "", "", "", "2026-11-28 07:20", "2026-11-28 20:00");
        insertOrderStage(db, "GH-109", custId, shop1, s1, "Chăn ga gối", 6.5, OrderFlow.AT_SHOP,
                cPickup, cDeliver, 91000, 15000, "Tiền mặt", "UNPAID", 0, "", "", "", "2026-11-28 08:40", "2026-11-29 12:00");
        insertOrderStage(db, "GH-110", custId, shop1, s1, "Giặt sấy tiêu chuẩn", 3.8, OrderFlow.READY,
                cPickup, cDeliver, 57000, 15000, "Tiền mặt", "UNPAID", 0, "", "", "", "2026-11-28 06:50", "2026-11-28 14:00");

        // --- Chuyến của SHIPPER ---
        // Đang giao trả (đã gán) → chuyến đang chạy của shipper
        insertOrderStage(db, "GH-103", custId, shop1, s1, "Giặt sấy tiêu chuẩn", 2.8, OrderFlow.DELIVERING,
                cPickup, cDeliver, 42000, 15000, "Tiền mặt", "UNPAID", shipperId, shName, shPhone, shVehicle, "2026-11-28 07:30", "2026-11-28 12:00");
        // Chờ shipper nhận (chưa gán) ở shop2 → chuyến giao trả mở
        insertOrderStage(db, "GH-104", custId, shop2, "Lavo Giặt Nhanh", "Giặt sấy tiêu chuẩn", 6.0, OrderFlow.READY,
                cPickup, cDeliver, 108000, 18000, "Tiền mặt", "UNPAID", 0, "", "", "", "2026-11-28 10:00", "2026-11-28 15:00");

        // --- HOÀN TẤT: rải nhiều ngày cho biểu đồ doanh thu tiệm + lịch sử/thu nhập shipper ---
        insertOrderStage(db, "GH-105", custId, shop1, s1, "Giặt sấy tiêu chuẩn", 4.0, OrderFlow.DONE,
                cPickup, cDeliver, 60000, 15000, "Chuyển khoản VietQR", "PAID", shipperId, shName, shPhone, shVehicle, "2026-11-28 05:00", "2026-11-28 11:00");
        insertOrderStage(db, "GH-106", custId, shop1, s1, "Giặt hấp cao cấp", 3.5, OrderFlow.DONE,
                cPickup, cDeliver, 87500, 15000, "Tiền mặt", "UNPAID", shipperId, shName, shPhone, shVehicle, "2026-11-27 14:00", "2026-11-27 20:30");
        insertOrderStage(db, "GH-111", custId, shop1, s1, "Giặt sấy tiêu chuẩn", 5.0, OrderFlow.DONE,
                cPickup, cDeliver, 75000, 15000, "Chuyển khoản VietQR", "PAID", shipperId, shName, shPhone, shVehicle, "2026-11-27 09:30", "2026-11-27 17:00");
        insertOrderStage(db, "GH-112", custId, shop1, s1, "Chăn ga gối", 7.0, OrderFlow.DONE,
                cPickup, cDeliver, 98000, 15000, "Tiền mặt", "UNPAID", shipperId, shName, shPhone, shVehicle, "2026-11-26 10:00", "2026-11-26 18:00");
        insertOrderStage(db, "GH-113", custId, shop1, s1, "Giặt sấy tiêu chuẩn", 4.2, OrderFlow.DONE,
                cPickup, cDeliver, 63000, 15000, "Chuyển khoản VietQR", "PAID", shipperId, shName, shPhone, shVehicle, "2026-11-25 11:00", "2026-11-25 19:00");
        insertOrderStage(db, "GH-114", custId, shop1, s1, "Giặt hấp cao cấp", 2.5, OrderFlow.DONE,
                cPickup, cDeliver, 62500, 15000, "Chuyển khoản VietQR", "PAID", shipperId, shName, shPhone, shVehicle, "2026-11-24 13:00", "2026-11-24 20:00");
        insertOrderStage(db, "GH-115", custId, shop1, s1, "Giặt sấy tiêu chuẩn", 5.5, OrderFlow.DONE,
                cPickup, cDeliver, 82500, 15000, "Tiền mặt", "PAID", shipperId, shName, shPhone, shVehicle, "2026-11-23 09:00", "2026-11-23 16:00");
        insertOrderStage(db, "GH-107", custId, shop3, "Sạch Thơm Laundry", "Chăn ga gối", 7.0, OrderFlow.DONE,
                cPickup, cDeliver, 98000, 14000, "Chuyển khoản VietQR", "PAID", shipperId, shName, shPhone, shVehicle, "2026-11-22 11:00", "2026-11-22 21:00");
        // Đã huỷ
        insertOrderStage(db, "GH-108", custId, shop2, "Lavo Giặt Nhanh", "Giặt sấy tiêu chuẩn", 2.0, OrderFlow.CANCELLED,
                cPickup, cDeliver, 36000, 18000, "Tiền mặt", "UNPAID", 0, "", "", "", "2026-11-23 08:00", "");

        // --- Thông báo cho khách ---
        insertNotification(db, custId, "Shop đã chốt giá đơn của bạn",
                "Đơn GH-100 đã được tiệm báo giá 67.500đ. Vui lòng xác nhận để tiếp tục.", "ORDER", 0, "2026-11-28 08:15");
        insertNotification(db, custId, "Shipper đang giao đồ",
                "Tài xế Trần Văn Tài đang giao trả đơn GH-103 cho bạn.", "ORDER", 0, "2026-11-28 09:40");
        insertNotification(db, custId, "Đơn đã hoàn tất",
                "Đơn GH-105 đã giao thành công. Cảm ơn bạn đã dùng Lavo Mini!", "ORDER", 1, "2026-11-25 19:05");
        insertNotification(db, custId, "Cập nhật quyền riêng tư",
                "Vị trí chỉ được chia sẻ khi đơn đang có chuyến lấy/giao hàng.", "SYSTEM", 1, "2026-11-20 09:00");

        // --- Thông báo cho CHỦ TIỆM (shopOwnerId) ---
        insertNotification(db, shopOwnerId, "Đơn mới cần xác nhận",
                "Khách vừa đặt đơn GH-100 (4.5kg · Giặt sấy). Vui lòng báo giá và xác nhận.", "ORDER", 0, "2026-11-28 08:11");
        insertNotification(db, shopOwnerId, "Nhắc kiểm đếm",
                "Đơn GH-109 đã tới tiệm, cần kiểm đếm và chốt cân.", "ORDER", 0, "2026-11-28 08:41");
        insertNotification(db, shopOwnerId, "Doanh thu hôm nay",
                "Tiệm đã hoàn tất 1 đơn hôm nay. Xem báo cáo doanh thu chi tiết.", "SYSTEM", 1, "2026-11-28 11:05");

        // --- Thông báo cho SHIPPER (shipperId) ---
        insertNotification(db, shipperId, "Có chuyến giao trả mới",
                "Đơn GH-104 (Lavo Giặt Nhanh) đang chờ shipper nhận giao trả.", "ORDER", 0, "2026-11-28 10:01");
        insertNotification(db, shipperId, "Nhắc đối soát COD",
                "Bạn đang giữ tiền mặt COD của 2 đơn chưa đối soát. Vui lòng bàn giao.", "SYSTEM", 0, "2026-11-28 09:00");
        insertNotification(db, shipperId, "Thu nhập tuần này",
                "Bạn đã hoàn tất 9 chuyến tuần này. Xem chi tiết thu nhập.", "SYSTEM", 1, "2026-11-27 20:00");

        // --- Đánh giá cho tiệm ---
        insertReviewRow(db, "GH-105", custId, "Nguyễn Minh Anh", s1, shName, 5, 5,
                "Đúng giờ, Thơm tho", "Đồ giặt sạch, giao nhanh, rất hài lòng!", "2026-11-25 19:30");
        insertReviewRow(db, "GH-107", custId, "Nguyễn Minh Anh", "Sạch Thơm Laundry", shName, 5, 4,
                "Giặt sạch", "Chăn ga thơm, sẽ ủng hộ tiếp.", "2026-11-24 21:20");

        // --- Ticket hỗ trợ ---
        insertSupportTicketRow(db, "TK-2026-001", custId, "CUSTOMER", "Nguyễn Minh Anh", "0901234567",
                "GH-103", "Giao nhận", "Hỏi thời gian giao đơn GH-103",
                "Cho mình hỏi khoảng mấy giờ shipper giao tới ạ?", "OPEN", "",
                "2026-11-28 09:50", "2026-11-28 09:50");
    }

    private long insertUserCred(SQLiteDatabase db, String role, String username, String password,
                                String name, String phone, String email, String address,
                                int balance, double rating, int totalOrders) {
        ContentValues cv = new ContentValues();
        cv.put("role", role);
        cv.put("name", name);
        cv.put("phone", phone);
        cv.put("email", email);
        cv.put("default_address", address);
        cv.put("wallet_balance", balance);
        cv.put("rating", rating);
        cv.put("total_orders", totalOrders);
        cv.put("approval_status", "APPROVED");
        cv.put("username", username);
        cv.put("password_hash", PasswordHasher.hash(password));
        return db.insert("users", null, cv);
    }

    private long insertShopReturnId(SQLiteDatabase db, String name, String address, String phone,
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
        return db.insert("shops", null, cv);
    }

    private void insertOrderStage(SQLiteDatabase db, String code, int userId, int shopId, String shopName,
                                  String serviceType, double weight, String stage, String pickup, String delivery,
                                  int price, int deliveryFee, String payMethod, String payStatus,
                                  int shipperId, String shipperName, String shipperPhone, String shipperVehicle,
                                  String created, String estDelivery) {
        ContentValues cv = new ContentValues();
        cv.put("order_code", code);
        cv.put("user_id", userId);
        cv.put("shop_id", shopId);
        cv.put("shop_name", shopName);
        cv.put("service_type", serviceType);
        cv.put("weight_kg", weight);
        cv.put("status", OrderFlow.statusOf(stage));
        cv.put("status_label", OrderFlow.label(stage));
        cv.put("stage", stage);
        cv.put("pickup_address", pickup);
        cv.put("delivery_address", delivery);
        cv.put("total_price", price);
        cv.put("delivery_fee", deliveryFee);
        cv.put("payment_method", payMethod);
        cv.put("payment_status", payStatus);
        cv.put("shipper_id", shipperId);
        cv.put("shipper_name", shipperName);
        cv.put("shipper_phone", shipperPhone);
        cv.put("shipper_vehicle", shipperVehicle);
        cv.put("created_at", created);
        cv.put("estimated_delivery", estDelivery);
        db.insert("orders", null, cv);
    }

    private void insertReviewRow(SQLiteDatabase db, String orderCode, int userId, String customerName,
                                 String shopName, String shipperName, int shopStars, int shipperStars,
                                 String tags, String comment, String createdAt) {
        ContentValues cv = new ContentValues();
        cv.put("order_code", orderCode);
        cv.put("user_id", userId);
        cv.put("customer_name", customerName);
        cv.put("shop_name", shopName);
        cv.put("shipper_name", shipperName);
        cv.put("shop_stars", shopStars);
        cv.put("shipper_stars", shipperStars);
        cv.put("tags", tags);
        cv.put("comment", comment);
        cv.put("photo_count", 0);
        cv.put("created_at", createdAt);
        db.insert("reviews", null, cv);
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
        long id = db.insert("users", null, cv);
        if (id > 0) notifyLocalMutation();
        return id;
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
        boolean ok = db.update("users", cv, "id = ?",
                new String[]{String.valueOf(userId)}) > 0;
        if (ok) notifyLocalMutation();
        return ok;
    }

    /** Tạo hoặc cập nhật cửa hàng trong bảng shops khi Admin duyệt đối tác SHOP. */
    public void upsertShopForApprovedOwner(String name, String address, String phone, double lat, double lon) {
        if (phone == null || phone.trim().isEmpty()) return;
        String cleanPhone = phone.trim();
        String key = normalizePhoneDigits(cleanPhone);
        if (key.isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        Shop existing = findShopByPhoneDigits(db, key);
        double distKm = GeoCenter.toKm(GeoCenter.distanceFromCenterMeters(lat, lon));
        if (existing != null) {
            ContentValues cv = new ContentValues();
            if (name != null && !name.trim().isEmpty()) cv.put("name", name.trim());
            if (address != null && !address.trim().isEmpty()) cv.put("address", address.trim());
            cv.put("latitude", lat);
            cv.put("longitude", lon);
            cv.put("distance_km", distKm);
            if (!"PAUSED".equalsIgnoreCase(existing.status)) {
                cv.put("status", "OPEN");
            }
            db.update("shops", cv, "id = ?", new String[]{String.valueOf(existing.id)});
        } else {
            insertShop(db,
                    name != null && !name.trim().isEmpty() ? name.trim() : "Cửa hàng mới",
                    address != null ? address.trim() : "",
                    cleanPhone,
                    5.0,
                    0,
                    15000,
                    distKm,
                    "OPEN",
                    lat,
                    lon,
                    "Giặt sấy tiêu chuẩn, Giặt nhanh, Ủi phẳng");
        }
        notifyLocalMutation();
    }

    private Shop findShopByPhoneDigits(SQLiteDatabase db, String key) {
        if (key == null || key.isEmpty()) return null;
        String tail = key.length() >= 9 ? key.substring(key.length() - 9) : key;
        Cursor c = db.rawQuery("SELECT * FROM shops ORDER BY id ASC", null);
        Shop matched = null;
        while (c.moveToNext()) {
            String rowPhone = normalizePhoneDigits(c.getString(c.getColumnIndexOrThrow("phone")));
            if (rowPhone.isEmpty()) continue;
            if (rowPhone.equals(key) || (tail.length() >= 9 && rowPhone.endsWith(tail))) {
                matched = new Shop(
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
                break;
            }
        }
        c.close();
        return matched;
    }

    private void syncApprovedShopsFromUsers(SQLiteDatabase db) {
        try {
            // Normalize legacy non-standard status value
            ContentValues fixStatus = new ContentValues();
            fixStatus.put("status", "OPEN");
            db.update("shops", fixStatus, "status = ?", new String[]{"Đang mở"});

            Cursor c = db.rawQuery(
                    "SELECT id, name, phone, default_address FROM users " +
                            "WHERE role = 'SHOP' AND (approval_status IS NULL OR approval_status = '' OR approval_status = 'APPROVED')",
                    null);
            android.content.SharedPreferences shopPrefs = appContext != null
                    ? appContext.getSharedPreferences("shop_onboarding_prefs", Context.MODE_PRIVATE)
                    : null;
            boolean insertedAny = false;
            while (c.moveToNext()) {
                int uid = c.getInt(0);
                String uName = c.getString(1);
                String uPhone = c.getString(2);
                String uAddr = c.getString(3);
                String key = normalizePhoneDigits(uPhone);
                if (key.isEmpty()) continue;
                if (findShopByPhoneDigits(db, key) != null) continue;

                String prefix = "u_" + uid + "_";
                String shopName = shopPrefs != null ? shopPrefs.getString(prefix + "shop_name", "") : "";
                if (shopName == null || shopName.trim().isEmpty()) {
                    shopName = (uName != null && !uName.trim().isEmpty()) ? uName.trim() : "Cửa hàng mới";
                }
                String shopAddr = shopPrefs != null ? shopPrefs.getString(prefix + "address", "") : "";
                if (shopAddr == null || shopAddr.trim().isEmpty()) {
                    shopAddr = uAddr != null ? uAddr.trim() : "";
                }
                // Only auto-create shop row if owner has completed onboarding address or shop prefs
                if (shopAddr.isEmpty() && (shopPrefs == null || !shopPrefs.getBoolean(prefix + "submitted", false))) {
                    continue;
                }
                double lat = shopPrefs != null ? shopPrefs.getFloat(prefix + "lat", (float) GeoCenter.LAT) : GeoCenter.LAT;
                double lon = shopPrefs != null ? shopPrefs.getFloat(prefix + "lon", (float) GeoCenter.LON) : GeoCenter.LON;
                double distKm = GeoCenter.toKm(GeoCenter.distanceFromCenterMeters(lat, lon));
                insertShop(db, shopName, shopAddr, uPhone.trim(), 5.0, 0, 15000, distKm,
                        "OPEN", lat, lon, "Giặt sấy tiêu chuẩn, Giặt nhanh, Ủi phẳng");
                insertedAny = true;
            }
            c.close();
            if (insertedAny) {
                notifyLocalMutation();
            }
        } catch (Exception ignored) {
        }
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

    /** Danh sách dịch vụ trong bảng giá (toàn tiệm). */
    public List<Service> getServices() {
        List<Service> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, name, description, price, unit, icon_name FROM services ORDER BY id", null);
        while (c.moveToNext()) {
            out.add(new Service(c.getInt(0), c.getString(1), c.getString(2), c.getInt(3), c.getString(4), c.getString(5)));
        }
        c.close();
        return out;
    }

    /** Cập nhật đơn giá + đơn vị + mô tả của một dịch vụ. */
    public boolean updateService(int id, int price, String unit, String description) {
        ContentValues cv = new ContentValues();
        cv.put("price", price);
        if (unit != null) cv.put("unit", unit);
        if (description != null) cv.put("description", description);
        boolean ok = getWritableDatabase().update("services", cv, "id = ?", new String[]{String.valueOf(id)}) > 0;
        if (ok) notifyLocalMutation();
        return ok;
    }

    /** Thêm một dịch vụ mới vào bảng giá, trả về id. */
    public long addService(String name, String description, int price, String unit, String icon) {
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("description", description);
        cv.put("price", price);
        cv.put("unit", unit);
        cv.put("icon_name", icon);
        long id = getWritableDatabase().insert("services", null, cv);
        if (id > 0) notifyLocalMutation();
        return id;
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
        syncApprovedShopsFromUsers(getWritableDatabase());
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
        List<Order> matching = new ArrayList<>();
        for (Order order : getAllOrders()) if (status != null && status.equals(order.status)) matching.add(order);
        return matching;
    }

    public List<Order> getOrdersByUserAndStatus(int userId, String status) {
        List<Order> list = new ArrayList<>();
        if (userId <= 0) return list;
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
        int shi = c.getColumnIndex("shipper_id");
        o.shipperId = shi >= 0 ? c.getInt(shi) : 0;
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
        String orderCode = "GH-" + java.util.UUID.randomUUID().toString().substring(0, 12).toUpperCase(Locale.ROOT);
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
        if (id <= 0) return id;
        com.example.myapplication.core.session.OperatingConfigStore.snapshotRates(db, id);

        // Thêm tự động một thông báo tương ứng
        ContentValues notifCv = new ContentValues();
        notifCv.put("user_id", userId);
        notifCv.put("title", "Đơn hàng " + orderCode + " đã được tạo thành công");
        notifCv.put("content", "Cửa hàng đang kiểm tra và xác nhận lịch lấy, trả đồ.");
        notifCv.put("type", "ORDER");
        notifCv.put("is_read", 0);
        notifCv.put("created_at", String.valueOf(System.currentTimeMillis()));
        db.insert("notifications", null, notifCv);
        if (id > 0) notifyLocalMutation();

        return id;
    }

    /** Đơn đang giao của một shipper (RUNNING + đã gán đúng id shipper). */
    public Order getActiveTripForShipper(int shipperId) {
        if (shipperId <= 0) return null;
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT * FROM orders WHERE status = 'RUNNING' AND shipper_id = ? ORDER BY id ASC LIMIT 1",
                new String[]{String.valueOf(shipperId)});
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

    /** Tổng hợp số liệu thật của shipper (theo id đã gán trên đơn). */
    public ShipperStats getShipperStats(int shipperId) {
        ShipperStats s = new ShipperStats();
        if (shipperId <= 0) return s;
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT COUNT(*), IFNULL(SUM(delivery_fee),0), " +
                        "IFNULL(SUM(CASE WHEN payment_status='UNPAID' AND IFNULL(payment_method,'') NOT LIKE 'Chuyển khoản%' THEN total_price ELSE 0 END),0) " +
                        "FROM orders WHERE status='COMPLETED' AND shipper_id=?",
                new String[]{String.valueOf(shipperId)});
        if (c.moveToFirst()) {
            s.completedTrips = c.getInt(0);
            s.earnings = c.getInt(1);
            s.codHeld = c.getInt(2);
        }
        c.close();
        s.earnings = 0;
        for (Order order : getTripsForShipper(shipperId, "DONE")) {
            int share = com.example.myapplication.core.session.OperatingConfigStore.rates(db, order.id)[1];
            s.earnings += (int) Math.round(order.deliveryFee * share / 100d);
        }
        Cursor a = db.rawQuery(
                "SELECT COUNT(*) FROM orders WHERE status='RUNNING' AND shipper_id=?",
                new String[]{String.valueOf(shipperId)});
        if (a.moveToFirst()) s.activeTrips = a.getInt(0);
        a.close();
        return s;
    }

    /**
     * Lịch sử chuyến THẬT của shipper (khớp theo id), mới nhất trước.
     * bucket: "DONE" = đã hoàn tất, "CANCELLED" = đã huỷ, "ACTIVE" = đang làm.
     */
    public List<Order> getTripsForShipper(int shipperId, String bucket) {
        List<Order> out = new ArrayList<>();
        if (shipperId <= 0) return out;
        for (Order o : getAllOrders()) {
            if (o.shipperId != shipperId) continue;
            boolean cancelled = OrderFlow.REJECTED.equals(o.stage) || OrderFlow.CANCELLED.equals(o.stage);
            boolean done = OrderFlow.DONE.equals(o.stage);
            if ("DONE".equals(bucket) && !done) continue;
            if ("CANCELLED".equals(bucket) && !cancelled) continue;
            if ("ACTIVE".equals(bucket) && (done || cancelled)) continue;
            out.add(o);
        }
        java.util.Collections.sort(out, (a, b) -> b.id - a.id);
        return out;
    }

    /**
     * Chuyến đang mở shipper có thể chọn/đang thực hiện: bước lấy đồ (ACCEPTED/PICKING_UP)
     * và giao trả (READY/DELIVERING), chưa gán ai hoặc đã gán cho chính shipper này.
     */
    public List<Order> getOpenTripsForShipper(int shipperId) {
        List<Order> out = new ArrayList<>();
        for (Order o : getAllOrders()) {
            if (OrderFlow.isClosed(o.stage)) continue;
            boolean pickup = OrderFlow.ACCEPTED.equals(o.stage) || OrderFlow.PICKING_UP.equals(o.stage);
            boolean deliver = OrderFlow.READY.equals(o.stage) || OrderFlow.DELIVERING.equals(o.stage);
            if (!pickup && !deliver) continue;
            if (o.shipperId != 0 && o.shipperId != shipperId) continue;
            out.add(o);
        }
        java.util.Collections.sort(out, (a, b) -> b.id - a.id);
        return out;
    }

    /** Đơn COD shipper đang giữ, chưa đối soát (đã xong, thu tiền mặt, chưa thanh toán). */
    public List<Order> getUnsettledCodOrders(int shipperId) {
        List<Order> out = new ArrayList<>();
        if (shipperId <= 0) return out;
        for (Order o : getAllOrders()) {
            if (o.shipperId != shipperId) continue;
            if (!OrderFlow.DONE.equals(o.stage)) continue;
            boolean cash = o.paymentMethod == null || !o.paymentMethod.startsWith("Chuyển khoản");
            if ("UNPAID".equalsIgnoreCase(o.paymentStatus) && cash) out.add(o);
        }
        java.util.Collections.sort(out, (a, b) -> b.id - a.id);
        return out;
    }

    /** Đơn còn mở (chưa đóng) của một tiệm, mới nhất trước. */
    public List<Order> getOpenOrdersForShop(int shopId) {
        List<Order> out = new ArrayList<>();
        if (shopId <= 0) return out;
        for (Order o : getAllOrders()) {
            if (o.shopId != shopId) continue;
            if (OrderFlow.isClosed(o.stage)) continue;
            out.add(o);
        }
        java.util.Collections.sort(out, (a, b) -> b.id - a.id);
        return out;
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
        int rows = db.update("orders", cv,
                "status='COMPLETED' AND payment_status='UNPAID'" +
                        " AND IFNULL(payment_method,'') NOT LIKE 'Chuyển khoản%'", null);
        if (rows > 0) notifyLocalMutation();
        return rows;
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
        String role = com.example.myapplication.core.session.SessionManager.getRole(appContext);
        return advanceOrder(orderId, OrderFlow.fromLegacy(status, statusLabel), role).ok;
    }

    /**
     * Đánh dấu thông báo đã đọc.
     */
    public boolean markNotificationRead(int notifId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_read", 1);
        int rows = db.update("notifications", cv, "id = ?", new String[]{String.valueOf(notifId)});
        if (rows > 0) notifyLocalMutation();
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
        if (rows > 0) notifyLocalMutation();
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
        if (rows > 0) notifyLocalMutation();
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
        if (rows > 0) notifyLocalMutation();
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
        if (id > 0) notifyLocalMutation();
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
        if (rows > 0) notifyLocalMutation();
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
        if (id > 0) notifyLocalMutation();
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
        if (rows > 0) notifyLocalMutation();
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
            notifyLocalMutation();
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
        boolean ok = db.update("orders", cv, "id = ?", new String[]{String.valueOf(orderId)}) > 0;
        if (ok) notifyLocalMutation();
        return ok;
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
        notifyLocalMutation();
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
        notifyLocalMutation();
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
    public boolean assignShipper(int orderId, int shipperId, String name, String phone) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("shipper_id", shipperId);
        cv.put("shipper_name", name);
        cv.put("shipper_phone", phone);
        boolean ok = db.update("orders", cv, "id = ?", new String[]{String.valueOf(orderId)}) > 0;
        if (ok) notifyLocalMutation();
        return ok;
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
        return submitPartnerApplicationForUser(existing != null ? existing.id : -1, role, name, phone, address);
    }

    /**
     * Gửi hoặc cập nhật hồ sơ đối tác cho đúng tài khoản {@code userId} (nếu > 0), tránh tạo bản ghi trùng
     * khi người dùng chỉnh sửa SĐT trên biểu mẫu.
     */
    public long submitPartnerApplicationForUser(int userId, String role, String name, String phone, String address) {
        User existing = userId > 0 ? getUser(userId) : null;
        if (existing != null && !role.equalsIgnoreCase(existing.role)) {
            existing = null;
        }
        if (existing == null) existing = findPartnerByPhone(role, phone);
        long id;
        if (existing != null) {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("name", name);
            if (phone != null && !phone.trim().isEmpty()) cv.put("phone", phone.trim());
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
                existing != null ? "Cập nhật hồ sơ #" + id : "Hồ sơ mới #" + id);
        notifyLocalMutation();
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
    }

    private void backfillDefaultCredentials(SQLiteDatabase db) {
        Cursor c = db.rawQuery("SELECT id, email, username FROM users", null);
        while (c.moveToNext()) {
            int id = c.getInt(0);
            String email = c.getString(1);
            String username = c.getString(2);
            if (username == null || username.trim().isEmpty()) {
                String derived = deriveUsername(email, id);
                ContentValues cv = new ContentValues();
                cv.put("username", derived);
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
        if (id > 0) notifyLocalMutation();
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
        if (updated > 0) notifyLocalMutation();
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
        notifyLocalMutation();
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
        notifyLocalMutation();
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
        int changed = db.update("orders", cv, "id = ? AND stage = ?",
                new String[]{String.valueOf(orderId), o.stage});
        if (changed != 1) return new AdvanceResult(false, "Đơn vừa thay đổi. Vui lòng tải lại.");
        notifyUser(o.userId, "Đơn " + o.orderCode + " · " + OrderFlow.shortLabel(toStage), OrderFlow.label(toStage));
        if (OrderFlow.ACCEPTED.equals(toStage) && !hasShipper(o)) {
            Dispatch d = dispatchShipper(o.id, null);
            notifyLocalMutation();
            if (d != null) {
                return new AdvanceResult(true, "Đã nhận đơn · giao chuyến cho " + d.shipper.name
                        + (d.km >= 0 ? String.format(Locale.US, " (%.1f km)", d.km).replace('.', ',') : ""));
            }
            return new AdvanceResult(true, "Đã nhận đơn · chưa có shipper trực tuyến, đã mời tất cả shipper");
        }
        notifyLocalMutation();
        return new AdvanceResult(true, OrderFlow.label(toStage));
    }

    /**
     * Đơn phù hợp nhất để thực hiện bước {@code toStage}: đơn đang mở, đứng trước bước đó
     * và gần nó nhất (cũ nhất trước). Lọc theo tiệm (shopId > 0) hoặc shipper (tên khác null).
     */
    public Order findOrderForStep(String toStage, int shopId, int shipperId) {
        int target = OrderFlow.index(toStage);
        Order best = null;
        int bestIdx = -1;
        for (Order o : getAllOrders()) {
            if (OrderFlow.isClosed(o.stage)) continue;
            if (shopId > 0 && o.shopId != shopId) continue;
            if (shipperId > 0 && o.shipperId != shipperId) continue;
            int i = OrderFlow.index(o.stage);
            if (i < 0 || i != target - 1) continue;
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
            db.execSQL("UPDATE orders SET shipper_id = 0, shipper_name = '', shipper_phone = '' " +
                    "WHERE IFNULL(stage,'') NOT IN ('DONE','REJECTED','CANCELLED') " +
                    "AND IFNULL(shipper_id,0) <> 0 " +
                    "AND shipper_id NOT IN (SELECT id FROM users WHERE role = 'SHIPPER')");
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
        notifyLocalMutation();
    }

    /** Thông tin một shipper so với một điểm (thường là tiệm). */
    public static final class ShipperCandidate {
        public User shipper;
        public double km;
        public boolean online;
        public int activeTrips;
        public boolean approxLocation;
        public boolean hasLocation;
        public double lat;
        public double lng;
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
                cand.hasLocation = true;
                cand.lat = (Double) r[3];
                cand.lng = (Double) r[4];
                cand.km = haversineKm(p[0], p[1], cand.lat, cand.lng);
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
            if (hasShipper(o)) assignShipper(o.id, 0, "", "");
            for (ShipperCandidate c : ranked) {
                notifyUser(c.shipper.id, "Có chuyến lấy đồ chờ nhận · " + o.orderCode,
                        "Lấy tại " + o.pickupAddress + " → mang tới " + o.shopName + ". Bật Trực tuyến để nhận chuyến.");
            }
            return null;
        }
        assignShipper(o.id, pick.shipper.id, pick.shipper.name, pick.shipper.phone == null ? "" : pick.shipper.phone);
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

    // ===================== ĐỒNG BỘ SNAPSHOT GIỮA 2 EMULATOR =====================

    private void ensureAllTablesReady(SQLiteDatabase db) {
        if (allTablesEnsured) return;
        allTablesEnsured = true;
        createSupportTicketsTable(db);
        ensureReviewsTable(db);
        ensureAdminLogs(db);
        ensureAuthSchema(db);
        ensureOrderStage(db);
        ensureShipperPresence(db);
    }

    public synchronized JSONObject exportSyncSnapshot() {
        try {
            SQLiteDatabase db = getWritableDatabase();
            ensureAllTablesReady(db);
            JSONObject tables = new JSONObject();
            for (String table : SYNC_TABLES) {
                JSONArray arr = new JSONArray();
                Cursor c = db.rawQuery("SELECT * FROM " + table + " ORDER BY id ASC", null);
                try {
                    String[] cols = c.getColumnNames();
                    while (c.moveToNext()) {
                        JSONObject row = new JSONObject();
                        for (int i = 0; i < cols.length; i++) {
                            int type = c.getType(i);
                            if (type == Cursor.FIELD_TYPE_NULL) {
                                row.put(cols[i], JSONObject.NULL);
                            } else if (type == Cursor.FIELD_TYPE_INTEGER) {
                                row.put(cols[i], c.getLong(i));
                            } else if (type == Cursor.FIELD_TYPE_FLOAT) {
                                row.put(cols[i], c.getDouble(i));
                            } else if (type == Cursor.FIELD_TYPE_STRING) {
                                row.put(cols[i], c.getString(i));
                            }
                        }
                        arr.put(row);
                    }
                } finally {
                    c.close();
                }
                tables.put(table, arr);
            }
            return tables;
        } catch (Exception e) {
            return null;
        }
    }

    public synchronized boolean importSyncSnapshot(JSONObject tables) {
        if (tables == null) return false;
        SQLiteDatabase db = getWritableDatabase();
        ensureAllTablesReady(db);
        isApplyingRemoteSync = true;
        db.beginTransaction();
        try {
            for (String table : SYNC_TABLES) {
                if (!tables.has(table)) continue;
                JSONArray arr = tables.optJSONArray(table);
                if (arr == null) continue;

                Set<String> validCols = new HashSet<>();
                Cursor info = db.rawQuery("PRAGMA table_info(" + table + ")", null);
                try {
                    while (info.moveToNext()) {
                        validCols.add(info.getString(1));
                    }
                } finally {
                    info.close();
                }

                db.delete(table, null, null);
                db.execSQL("DELETE FROM sqlite_sequence WHERE name = ?", new Object[]{table});

                for (int i = 0; i < arr.length(); i++) {
                    JSONObject row = arr.optJSONObject(i);
                    if (row == null) continue;
                    ContentValues cv = new ContentValues();
                    Iterator<String> keys = row.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();
                        if (!validCols.contains(key)) continue;
                        Object val = row.opt(key);
                        if (val == null || val == JSONObject.NULL) {
                            cv.putNull(key);
                        } else if (val instanceof Integer) {
                            cv.put(key, (Integer) val);
                        } else if (val instanceof Long) {
                            cv.put(key, (Long) val);
                        } else if (val instanceof Number) {
                            cv.put(key, ((Number) val).doubleValue());
                        } else if (val instanceof Boolean) {
                            cv.put(key, ((Boolean) val) ? 1 : 0);
                        } else {
                            cv.put(key, String.valueOf(val));
                        }
                    }
                    if (cv.size() > 0) {
                        db.insert(table, null, cv);
                    }
                }
            }
            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
            isApplyingRemoteSync = false;
        }
    }

    // ===================== ĐỒNG BỘ 2 CHIỀU SQLITE ↔ CLOUD FIRESTORE =====================

    public synchronized List<Map<String, Object>> exportTableRowsForFirestore(String table, String ownerUid) {
        List<Map<String, Object>> rows = new ArrayList<>();
        try {
            SQLiteDatabase db = getWritableDatabase();
            ensureAllTablesReady(db);
            Cursor c = db.rawQuery("SELECT * FROM " + table + " ORDER BY id ASC", null);
            try {
                String[] cols = c.getColumnNames();
                while (c.moveToNext()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 0; i < cols.length; i++) {
                        String col = cols[i];
                        if ("users".equals(table) && "password_hash".equals(col)) continue;
                        int type = c.getType(i);
                        if (type == Cursor.FIELD_TYPE_NULL) {
                            row.put(col, null);
                        } else if (type == Cursor.FIELD_TYPE_INTEGER) {
                            row.put(col, c.getLong(i));
                        } else if (type == Cursor.FIELD_TYPE_FLOAT) {
                            row.put(col, c.getDouble(i));
                        } else if (type == Cursor.FIELD_TYPE_STRING) {
                            row.put(col, c.getString(i));
                        }
                    }
                    if (!sanitizeRowForFirestore(table, row, ownerUid)) {
                        continue;
                    }
                    rows.add(row);
                }
            } finally {
                c.close();
            }
        } catch (Exception ignore) {
        }
        return rows;
    }

    private static boolean sanitizeRowForFirestore(String table, Map<String, Object> row, String ownerUid) {
        long id = asLong(row.get("id"), 0L);
        if (id <= 0L) return false;
        row.put("id", id);

        if ("users".equals(table)) {
            String role = asStr(row.get("role"), "CUSTOMER").toUpperCase(Locale.ROOT);
            if ("ADMIN".equals(role)) return false;
            if (!"CUSTOMER".equals(role) && !"SHOP".equals(role)
                    && !"SHIPPER".equals(role)) {
                role = "CUSTOMER";
            }
            row.put("role", role);
            row.put("owner_uid", ownerUid == null ? "" : ownerUid);
            String name = asStr(row.get("name"), "");
            if (name.isEmpty()) name = "Người dùng #" + id;
            row.put("name", clampStr(name, 120));
            row.put("phone", clampStr(asStr(row.get("phone"), ""), 30));
            row.put("email", clampStr(asStr(row.get("email"), ""), 120));
            row.put("default_address", clampStr(asStr(row.get("default_address"), ""), 300));
            row.put("username", clampStr(asStr(row.get("username"), ""), 80));
            row.put("wallet_balance", Math.max(0L, asLong(row.get("wallet_balance"), 0L)));
            row.put("rating", clampDouble(asDouble(row.get("rating"), 5.0), 0.0, 5.0));
            row.put("total_orders", Math.max(0L, asLong(row.get("total_orders"), 0L)));
            String approval = asStr(row.get("approval_status"), "APPROVED").toUpperCase(Locale.ROOT);
            if (!"APPROVED".equals(approval) && !"PENDING".equals(approval)
                    && !"REJECTED".equals(approval) && !"SUSPENDED".equals(approval) && !approval.isEmpty()) {
                approval = "APPROVED";
            }
            row.put("approval_status", approval);
            row.put("is_online", asLong(row.get("is_online"), 0L) == 1L ? 1L : 0L);
            row.put("last_seen", Math.max(0L, asLong(row.get("last_seen"), 0L)));
            if (row.get("last_lat") != null) {
                row.put("last_lat", clampDouble(asDouble(row.get("last_lat"), 0.0), -90.0, 90.0));
            }
            if (row.get("last_lng") != null) {
                row.put("last_lng", clampDouble(asDouble(row.get("last_lng"), 0.0), -180.0, 180.0));
            }
            return true;
        }

        if ("shops".equals(table)) {
            String name = asStr(row.get("name"), "");
            if (name.isEmpty()) name = "Tiệm #" + id;
            row.put("name", clampStr(name, 150));
            row.put("address", clampStr(asStr(row.get("address"), ""), 300));
            row.put("phone", clampStr(asStr(row.get("phone"), ""), 30));
            row.put("rating", clampDouble(asDouble(row.get("rating"), 5.0), 0.0, 5.0));
            row.put("review_count", Math.max(0L, asLong(row.get("review_count"), 0L)));
            row.put("price_per_kg", Math.max(0L, asLong(row.get("price_per_kg"), 0L)));
            row.put("distance_km", Math.max(0.0, asDouble(row.get("distance_km"), 0.0)));
            String st = asStr(row.get("status"), "OPEN").toUpperCase(Locale.ROOT);
            if (!"OPEN".equals(st) && !"PAUSED".equals(st) && !"CLOSED".equals(st) && !"PENDING".equals(st)) {
                st = "OPEN";
            }
            row.put("status", st);
            row.put("latitude", clampDouble(asDouble(row.get("latitude"), 0.0), -90.0, 90.0));
            row.put("longitude", clampDouble(asDouble(row.get("longitude"), 0.0), -180.0, 180.0));
            row.put("services_list", clampStr(asStr(row.get("services_list"), ""), 1000));
            return true;
        }

        if ("orders".equals(table)) {
            String code = asStr(row.get("order_code"), "");
            if (code.isEmpty()) code = "GH-" + id;
            row.put("order_code", clampStr(code, 40));
            row.put("user_id", Math.max(0L, asLong(row.get("user_id"), 0L)));
            row.put("shop_id", Math.max(0L, asLong(row.get("shop_id"), 0L)));
            row.put("shop_name", clampStr(asStr(row.get("shop_name"), ""), 150));
            row.put("service_type", clampStr(asStr(row.get("service_type"), ""), 120));
            row.put("weight_kg", Math.max(0.0, asDouble(row.get("weight_kg"), 0.0)));
            String st = asStr(row.get("status"), "PENDING").toUpperCase(Locale.ROOT);
            String label = asStr(row.get("status_label"), "");
            String stage = asStr(row.get("stage"), "");
            if (stage.isEmpty()) stage = OrderFlow.fromLegacy(st, label);
            if (!"PENDING".equals(st) && !"RUNNING".equals(st)
                    && !"COMPLETED".equals(st) && !"CANCELLED".equals(st)) {
                st = OrderFlow.statusOf(stage);
            }
            row.put("status", st);
            row.put("stage", stage);
            row.put("status_label", clampStr(label.isEmpty() ? OrderFlow.label(stage) : label, 160));
            row.put("pickup_address", clampStr(asStr(row.get("pickup_address"), ""), 300));
            row.put("delivery_address", clampStr(asStr(row.get("delivery_address"), ""), 300));
            row.put("total_price", Math.max(0L, asLong(row.get("total_price"), 0L)));
            row.put("delivery_fee", Math.max(0L, asLong(row.get("delivery_fee"), 0L)));
            row.put("payment_method", clampStr(asStr(row.get("payment_method"), ""), 120));
            String ps = asStr(row.get("payment_status"), "UNPAID").toUpperCase(Locale.ROOT);
            if (!"UNPAID".equals(ps) && !"PAID".equals(ps) && !"REJECTED".equals(ps) && !ps.isEmpty()) {
                ps = "UNPAID";
            }
            row.put("payment_status", ps);
            row.put("shipper_name", clampStr(asStr(row.get("shipper_name"), ""), 120));
            row.put("shipper_phone", clampStr(asStr(row.get("shipper_phone"), ""), 30));
            row.put("shipper_vehicle", clampStr(asStr(row.get("shipper_vehicle"), ""), 120));
            row.put("created_at", clampStr(asStr(row.get("created_at"), ""), 60));
            row.put("estimated_delivery", clampStr(asStr(row.get("estimated_delivery"), ""), 120));
            return true;
        }

        if ("notifications".equals(table)) {
            row.put("user_id", Math.max(0L, asLong(row.get("user_id"), 0L)));
            String title = asStr(row.get("title"), "");
            if (title.isEmpty()) title = "Thông báo #" + id;
            row.put("title", clampStr(title, 200));
            row.put("content", clampStr(asStr(row.get("content"), ""), 1000));
            row.put("type", clampStr(asStr(row.get("type"), "SYSTEM"), 40));
            row.put("is_read", asLong(row.get("is_read"), 0L) == 1L ? 1L : 0L);
            row.put("created_at", clampStr(asStr(row.get("created_at"), ""), 60));
            return true;
        }

        if ("services".equals(table)) {
            String name = asStr(row.get("name"), "");
            if (name.isEmpty()) name = "Dịch vụ #" + id;
            row.put("name", clampStr(name, 150));
            row.put("description", clampStr(asStr(row.get("description"), ""), 500));
            row.put("price", Math.max(0L, asLong(row.get("price"), 0L)));
            row.put("unit", clampStr(asStr(row.get("unit"), ""), 40));
            row.put("icon_name", clampStr(asStr(row.get("icon_name"), ""), 80));
            return true;
        }

        if ("support_tickets".equals(table)) {
            String tc = asStr(row.get("ticket_code"), "");
            if (tc.isEmpty()) tc = "HT-" + id;
            row.put("ticket_code", clampStr(tc, 40));
            row.put("user_id", Math.max(0L, asLong(row.get("user_id"), 0L)));
            row.put("role", clampStr(asStr(row.get("role"), ""), 30));
            row.put("sender_name", clampStr(asStr(row.get("sender_name"), ""), 120));
            row.put("sender_phone", clampStr(asStr(row.get("sender_phone"), ""), 30));
            row.put("order_code", clampStr(asStr(row.get("order_code"), ""), 40));
            row.put("category", clampStr(asStr(row.get("category"), ""), 80));
            row.put("title", clampStr(asStr(row.get("title"), ""), 200));
            row.put("content", clampStr(asStr(row.get("content"), ""), 3000));
            String st = asStr(row.get("status"), "NEW").toUpperCase(Locale.ROOT);
            if (!"NEW".equals(st) && !"IN_PROGRESS".equals(st) && !"RESOLVED".equals(st)) {
                st = "NEW";
            }
            row.put("status", st);
            row.put("admin_reply", clampStr(asStr(row.get("admin_reply"), ""), 2000));
            row.put("created_at", clampStr(asStr(row.get("created_at"), ""), 60));
            row.put("updated_at", clampStr(asStr(row.get("updated_at"), ""), 60));
            return true;
        }

        if ("reviews".equals(table)) {
            row.put("order_id", Math.max(0L, asLong(row.get("order_id"), 0L)));
            row.put("order_code", clampStr(asStr(row.get("order_code"), ""), 40));
            row.put("user_id", Math.max(0L, asLong(row.get("user_id"), 0L)));
            row.put("customer_name", clampStr(asStr(row.get("customer_name"), ""), 120));
            row.put("shop_name", clampStr(asStr(row.get("shop_name"), ""), 150));
            row.put("shipper_name", clampStr(asStr(row.get("shipper_name"), ""), 120));
            row.put("shop_stars", clampLong(asLong(row.get("shop_stars"), 0L), 0L, 5L));
            row.put("shipper_stars", clampLong(asLong(row.get("shipper_stars"), 0L), 0L, 5L));
            row.put("tags", clampStr(asStr(row.get("tags"), ""), 300));
            row.put("comment", clampStr(asStr(row.get("comment"), ""), 1500));
            row.put("photo_count", Math.max(0L, asLong(row.get("photo_count"), 0L)));
            row.put("photo_uris", clampStr(asStr(row.get("photo_uris"), ""), 2000));
            row.put("shop_reply", clampStr(asStr(row.get("shop_reply"), ""), 1000));
            row.put("shop_reply_at", clampStr(asStr(row.get("shop_reply_at"), ""), 60));
            row.put("created_at", clampStr(asStr(row.get("created_at"), ""), 60));
            return true;
        }

        if ("admin_logs".equals(table)) {
            String cat = asStr(row.get("category"), "CONFIG");
            String act = asStr(row.get("action"), "");
            if (cat.isEmpty()) cat = "CONFIG";
            if (act.isEmpty()) act = "Cập nhật hệ thống";
            row.put("category", clampStr(cat, 40));
            row.put("action", clampStr(act, 200));
            row.put("detail", clampStr(asStr(row.get("detail"), ""), 500));
            row.put("created_at", clampStr(asStr(row.get("created_at"), ""), 60));
            return true;
        }

        return true;
    }

    public synchronized boolean applyRemoteTableFromFirestore(String table, List<Map<String, Object>> remoteRows) {
        if (remoteRows == null) return false;
        SQLiteDatabase db = getWritableDatabase();
        ensureAllTablesReady(db);
        isApplyingRemoteSync = true;
        boolean changed = false;
        db.beginTransaction();
        try {
            Set<String> validCols = new HashSet<>();
            Cursor info = db.rawQuery("PRAGMA table_info(" + table + ")", null);
            try {
                while (info.moveToNext()) validCols.add(info.getString(1));
            } finally {
                info.close();
            }

            Map<Long, Map<String, Object>> localById = new HashMap<>();
            Cursor cur = db.rawQuery("SELECT * FROM " + table, null);
            try {
                String[] cols = cur.getColumnNames();
                while (cur.moveToNext()) {
                    Map<String, Object> localRow = new HashMap<>();
                    for (int i = 0; i < cols.length; i++) {
                        int type = cur.getType(i);
                        if (type == Cursor.FIELD_TYPE_NULL) localRow.put(cols[i], null);
                        else if (type == Cursor.FIELD_TYPE_INTEGER) localRow.put(cols[i], cur.getLong(i));
                        else if (type == Cursor.FIELD_TYPE_FLOAT) localRow.put(cols[i], cur.getDouble(i));
                        else if (type == Cursor.FIELD_TYPE_STRING) localRow.put(cols[i], cur.getString(i));
                    }
                    long rid = asLong(localRow.get("id"), -1L);
                    if (rid > 0) localById.put(rid, localRow);
                }
            } finally {
                cur.close();
            }

            Set<Long> seenRemoteIds = new HashSet<>();
            long maxId = 0L;
            for (Long lid : localById.keySet()) {
                if (lid > maxId) maxId = lid;
            }

            for (Map<String, Object> rawRow : remoteRows) {
                if (rawRow == null) continue;
                Map<String, Object> row = new LinkedHashMap<>(rawRow);
                long id = asLong(row.get("id"), -1L);
                if (id <= 0) {
                    id = ++maxId;
                    row.put("id", id);
                } else if (id > maxId) {
                    maxId = id;
                }
                seenRemoteIds.add(id);

                Map<String, Object> local = localById.get(id);

                // Nếu sửa trường stage trực tiếp trên Firebase Console, tự suy ra status & status_label tương ứng.
                if ("orders".equals(table) && row.containsKey("stage")) {
                    String newStage = asStr(row.get("stage"), "");
                    if (!newStage.isEmpty()) {
                        String oldStage = local != null ? asStr(local.get("stage"), "") : "";
                        String oldStatus = local != null ? asStr(local.get("status"), "") : "";
                        String oldLabel = local != null ? asStr(local.get("status_label"), "") : "";
                        String remStatus = asStr(row.get("status"), "");
                        String remLabel = asStr(row.get("status_label"), "");
                        if (local == null || !newStage.equals(oldStage)) {
                            if (remStatus.isEmpty() || (local != null && remStatus.equals(oldStatus))) {
                                row.put("status", OrderFlow.statusOf(newStage));
                            }
                            if (remLabel.isEmpty() || (local != null && remLabel.equals(oldLabel))) {
                                row.put("status_label", OrderFlow.label(newStage));
                            }
                        }
                    }
                }

                ContentValues cv = new ContentValues();
                boolean rowDiffers = (local == null);
                for (Map.Entry<String, Object> entry : row.entrySet()) {
                    String key = entry.getKey();
                    if (!validCols.contains(key)) continue;
                    if ("users".equals(table) && "password_hash".equals(key)) continue;
                    Object val = entry.getValue();
                    putContentValue(cv, key, val);
                    if (local != null && !valuesEqual(local.get(key), val)) {
                        rowDiffers = true;
                    }
                }

                if ("users".equals(table) && local == null && validCols.contains("password_hash")) {
                    cv.put("password_hash", PasswordHasher.hash("123456"));
                }

                if (local == null) {
                    if (cv.size() > 0) {
                        db.insert(table, null, cv);
                        changed = true;
                    }
                } else if (rowDiffers && cv.size() > 0) {
                    cv.remove("id");
                    if (cv.size() > 0) {
                        db.update(table, cv, "id = ?", new String[]{String.valueOf(id)});
                        changed = true;
                    }
                }
            }

            // Xóa các dòng đã bị xóa khỏi Firestore (trừ tài khoản ADMIN chỉ lưu cục bộ).
            for (Map.Entry<Long, Map<String, Object>> entry : localById.entrySet()) {
                long lid = entry.getKey();
                if (seenRemoteIds.contains(lid)) continue;
                if ("users".equals(table) && "ADMIN".equalsIgnoreCase(asStr(entry.getValue().get("role"), ""))) {
                    continue;
                }
                db.delete(table, "id = ?", new String[]{String.valueOf(lid)});
                changed = true;
            }

            db.setTransactionSuccessful();
            return changed;
        } catch (Exception e) {
            return false;
        } finally {
            db.endTransaction();
            isApplyingRemoteSync = false;
        }
    }

    private static void putContentValue(ContentValues cv, String key, Object val) {
        if (val == null) {
            cv.putNull(key);
        } else if (val instanceof Integer) {
            cv.put(key, (Integer) val);
        } else if (val instanceof Long) {
            cv.put(key, (Long) val);
        } else if (val instanceof Number) {
            cv.put(key, ((Number) val).doubleValue());
        } else if (val instanceof Boolean) {
            cv.put(key, ((Boolean) val) ? 1 : 0);
        } else {
            cv.put(key, String.valueOf(val));
        }
    }

    private static boolean valuesEqual(Object a, Object b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        if (a instanceof Number && b instanceof Number) {
            double da = ((Number) a).doubleValue();
            double db = ((Number) b).doubleValue();
            return Math.abs(da - db) < 1e-6;
        }
        return String.valueOf(a).equals(String.valueOf(b));
    }

    private static String asStr(Object o, String def) {
        return o == null ? def : String.valueOf(o).trim();
    }

    private static String clampStr(String s, int maxLen) {
        if (s == null) return "";
        return s.length() <= maxLen ? s : s.substring(0, maxLen);
    }

    private static long asLong(Object o, long def) {
        if (o instanceof Number) return ((Number) o).longValue();
        if (o != null) {
            try { return Long.parseLong(String.valueOf(o).trim()); } catch (Exception ignore) {}
        }
        return def;
    }

    private static double asDouble(Object o, double def) {
        if (o instanceof Number) return ((Number) o).doubleValue();
        if (o != null) {
            try { return Double.parseDouble(String.valueOf(o).trim()); } catch (Exception ignore) {}
        }
        return def;
    }

    private static long clampLong(long v, long min, long max) {
        return Math.max(min, Math.min(max, v));
    }

    private static double clampDouble(double v, double min, double max) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return min;
        return Math.max(min, Math.min(max, v));
    }
}
