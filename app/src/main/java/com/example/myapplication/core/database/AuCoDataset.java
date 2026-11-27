package com.example.myapplication.core.database;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;

/**
 * AuCoDataset - Bộ dữ liệu mô phỏng (full data) quanh khu vực 613 Âu Cơ.
 *
 * Toàn bộ tiệm giặt, khách hàng, tài xế, đơn hàng, thông báo, dịch vụ và phiếu hỗ trợ
 * đều tập trung quanh 613 Âu Cơ, Phường 13, Quận Bình Thạnh, TP.HCM (khu Landmark 81 -
 * Phú Mỹ Hưng) để dữ liệu hiển thị thực tế trên mọi màn hình.
 *
 * Quy tắc nạp dữ liệu:
 * - Idempotent: chạy lại nhiều lần (mở app, rebuild, nâng version) không nhân đôi bản ghi.
 * - Không xóa dữ liệu người dùng, chỉ bổ sung và chuẩn hoá địa chỉ về khu Âu Cơ.
 */
public final class AuCoDataset {

    /** Địa chỉ nhà mặc định của khách hàng - trung tâm toàn bộ dữ liệu. */
    public static final String HOME_ADDRESS =
            "613 Âu Cơ, Phường 13, Quận Bình Thạnh, TP.HCM";

    /** Địa chỉ rút gọn. */
    public static final String HOME_SHORT = "613 Âu Cơ";

    private AuCoDataset() {
    }

    /** Nạp toàn bộ dữ liệu. Trả về true nếu có thay đổi. */
    public static boolean seed(SQLiteDatabase db) {
        boolean changed = false;
        changed |= migrateAddressesToAuCo(db);
        changed |= seedUsers(db);
        changed |= seedShops(db);
        changed |= seedServices(db);
        changed |= seedOrders(db);
        changed |= seedNotifications(db);
        changed |= seedSupportTickets(db);
        return changed;
    }

    // ======================================================
    // CHUẨN HOÁ ĐỊA CHỈ CŨ (Nguyễn Gia Trí) VỀ KHU ÂU CƠ
    // ======================================================

    private static boolean migrateAddressesToAuCo(SQLiteDatabase db) {
        db.execSQL("UPDATE orders SET pickup_address = ? WHERE pickup_address LIKE ?",
                new Object[]{HOME_ADDRESS, "%Nguyễn Gia Trí%"});
        db.execSQL("UPDATE orders SET delivery_address = ? WHERE delivery_address LIKE ?",
                new Object[]{HOME_ADDRESS, "%Nguyễn Gia Trí%"});
        db.execSQL("UPDATE users SET default_address = ? WHERE default_address LIKE ?",
                new Object[]{HOME_ADDRESS, "%Nguyễn Gia Trí%"});
        db.execSQL("UPDATE notifications SET content = REPLACE(content, '12 Nguyễn Gia Trí', ?)",
                new Object[]{HOME_SHORT});
        db.execSQL("UPDATE support_tickets SET content = REPLACE(content, '12 Nguyễn Gia Trí', ?)",
                new Object[]{HOME_SHORT});
        return true;
    }

    // ======================================================
    // NGƯỜI DÙNG
    // ======================================================

    private static final String[][] EXTRA_USERS = {
            // role, name, phone, email, address, balance, rating, totalOrders
            {"CUSTOMER", "Trần Thị Hương", "0903 111 456", "huong.tran@gmail.com",
                    "601 Âu Cơ, Phường 13, Bình Thạnh", "385000", "4.8", "27"},
            {"CUSTOMER", "Lê Văn Đức", "0918 222 333", "duc.le@gmail.com",
                    "78 Bùi Thị Xuân, Phường 13, Bình Thạnh", "1200000", "4.7", "41"},
            {"CUSTOMER", "Phạm Quốc Bảo", "0987 654 321", "bao.pham@gmail.com",
                    "215 Nguyễn Trãi, Phường 3, Bình Thạnh", "240000", "4.9", "12"},
            {"CUSTOMER", "Vũ Thị Mai Anh", "0976 543 210", "mai.vu@gmail.com",
                    "36 Hoa Phượng, Phường 2, Bình Thạnh", "560000", "4.6", "19"},
            {"CUSTOMER", "Đỗ Hải Phòng", "0935 432 109", "phong.do@gmail.com",
                    "2 Nguyễn Hữu Thọ, Phường 13, Bình Thạnh", "90000", "4.5", "8"},
            {"CUSTOMER", "Ngô Thanh Hà", "0902 345 678", "ha.ngo@gmail.com",
                    "117 Phạm Ngũ Lão, Phường 13, Bình Thạnh", "740000", "4.9", "33"},
            {"CUSTOMER", "Bùi Tuấn Kiệt", "0911 000 111", "kiet.bui@gmail.com",
                    "14 Nguyễn Hữu Cảnh, Phường 13, Bình Thạnh", "320000", "4.4", "11"},
            {"CUSTOMER", "Trịnh Thu Hà", "0968 777 888", "ha.trinh@gmail.com",
                    "96 Bùi Thị Xuân, Phường 13, Bình Thạnh", "1180000", "4.8", "52"},
            {"SHIPPER", "Phan Đức Thắng", "0913 456 789", "thang.phan@vinfast.vn",
                    "Khu chế tự xe ở Bình Thạnh", "940000", "4.8", "287"},
            {"SHIPPER", "Hoàng Minh Đức", "0927 888 999", "duc.hoang@vinfast.vn",
                    "Khu chế tự xe ở Thủ Đức", "1520000", "4.9", "405"},
            {"SHIPPER", "Đỗ Anh Tuấn", "0944 555 666", "tuan.do@vinfast.vn",
                    "Khu chế tự xe ở Phú Nhuận", "1180000", "4.7", "233"},
            {"SHIPPER", "Võ Ngọc Bích", "0955 666 777", "bich.vo@vinfast.vn",
                    "Khu chế tự xe ở Bình Thạnh", "760000", "4.6", "158"},
            {"SHOP", "Chủ tiệm Wash & Dry Landmark 81", "028 7300 6868", "landmark81@giatsach24h.vn",
                    "725A Điện Biên Phủ, Phường 13, Bình Thạnh", "14200000", "4.9", "2140"},
            {"SHOP", "Chủ tiệm Giặt Nhanh 24H Âu Cơ", "028 3899 1122", "auco24h@lavomini.vn",
                    "621 Âu Cơ, Phường 13, Bình Thạnh", "6800000", "4.8", "986"},
            {"STAFF", "Nguyễn Thị Bích Ngọc", "0908 111 222", "bichngoc@lavomini.vn",
                    "613 Âu Cơ, Phường 13, Bình Thạnh", "4150000", "4.9", "512"},
            {"STAFF", "Trương Đức Anh", "0907 333 444", "ducanh@lavomini.vn",
                    "613 Âu Cơ, Phường 13, Bình Thạnh", "2650000", "4.6", "274"},
    };

    private static boolean seedUsers(SQLiteDatabase db) {
        boolean changed = false;
        for (String[] u : EXTRA_USERS) {
            if (userExists(db, u[3])) continue;
            ContentValues cv = new ContentValues();
            cv.put("role", u[0]);
            cv.put("name", u[1]);
            cv.put("phone", u[2]);
            cv.put("email", u[3]);
            cv.put("default_address", u[4]);
            cv.put("wallet_balance", Integer.parseInt(u[5]));
            cv.put("rating", Double.parseDouble(u[6]));
            cv.put("total_orders", Integer.parseInt(u[7]));
            db.insert("users", null, cv);
            changed = true;
        }
        return changed;
    }

    private static boolean userExists(SQLiteDatabase db, String email) {
        android.database.Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM users WHERE email = ? COLLATE NOCASE", new String[]{email});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n > 0;
    }

    // ======================================================
    // CỬA HÀNG / TIỆM GIẶT QUANH 613 ÂU CƠ
    // ======================================================

    // name, address, phone, rating, reviews, pricePerKg, distanceKm, status, lat, lon, services
    private static final String[][] AU_CO_SHOPS = {
            {"Giặt Sạch 24h", HOME_ADDRESS, "028 3899 9999", "4.9", "128", "18000", "0.2",
                    "OPEN", "10.79480", "106.72050",
                    "Giặt sấy, Giặt hấp, Chăn ga, Giao nhận Lavo Mini"},
            {"Tiệm Giặt An Nhiên", "605 Âu Cơ, Phường 13, Quận Bình Thạnh", "028 3512 8888",
                    "4.8", "96", "20000", "0.4", "OPEN", "10.79510", "106.72000",
                    "Giặt sấy nhanh, Giặt áo dài, Hấp vest cao cấp"},
            {"Giặt Sấy Sinh Viên D2", "115 Đường D2, Cư xá Đô Thành Mỹ, Phường 13, Bình Thạnh",
                    "0934 567 890", "4.7", "215", "15000", "0.6", "OPEN", "10.79430", "106.72220",
                    "Giặt sấy giá rẻ sinh viên, Giao nhận tận phòng trọ"},
            {"Wash & Dry Landmark", "Shophouse Park 6, Vinhomes Central Park, Phường 13, Bình Thạnh",
                    "028 7300 6868", "5.0", "310", "28000", "0.9", "OPEN", "10.79320", "106.72160",
                    "Giặt khô là hơi chuẩn 5 sao, Tẩy vết bẩn chuyên sâu"},
            {"Eco Laundry Nguyễn Khoái", "98 Nguyễn Khoái, Phường 13, Quận Bình Thạnh", "0903 111 222",
                    "4.6", "64", "18000", "1.1", "OPEN", "10.79660", "106.71860",
                    "Nước giặt sinh học organic, Khử khuẩn tia cực tím"},
            {"Tiệm Giặt Cỏ May", "58 Nguyễn Văn Nghi, Phường 13, Quận Bình Thạnh", "028 3840 5555",
                    "4.7", "88", "17000", "0.7", "OPEN", "10.79550", "106.71935",
                    "Giặt chăn mền, Nệm topper, Rèm cửa khổ lớn"},
            {"Giặt Nhanh 24H Âu Cơ", "621 Âu Cơ, Phường 13, Quận Bình Thạnh", "028 3899 1122",
                    "4.8", "214", "16000", "0.1", "OPEN", "10.79475", "106.72052",
                    "Giặt sấy trong 24 giờ, Giao nhận Lavo Mini, Giặt lụa"},
            {"Tiệm Giặt Minh Châu", "670 Âu Cơ, Phường 13, Quận Bình Thạnh", "0903 222 333",
                    "4.7", "158", "19000", "0.2", "OPEN", "10.79465", "106.72075",
                    "Giặt sấy thông thường, Giặt khô nhẹ"},
            {"Wash & Dry Âu Cơ Premium", "725A Điện Biên Phủ, Phường 13, Quận Bình Thạnh",
                    "028 3822 8899", "4.9", "402", "32000", "1.0", "OPEN", "10.79315", "106.72275",
                    "Giặt khô 5 sao, Hấp vest cao cấp, Khử mùi"},
            {"Giặt Sấy Hưng Phú", "4 Hưng Phú, Phường 2, Quận Bình Thạnh", "0938 444 555",
                    "4.6", "122", "17000", "0.7", "OPEN", "10.80050", "106.71900",
                    "Giặt sấy giá rẻ, Giặt đồ thể thao"},
            {"Giặt Hấp Sài Gòn", "34 Nguyễn Văn Nghi, Phường 13, Quận Bình Thạnh", "028 3899 7788",
                    "4.8", "265", "55000", "0.5", "OPEN", "10.79560", "106.71940",
                    "Giặt hấp áo dài, Hấp phẳng quần tây, Giặt khô"},
            {"Giặt Áo Dài Ái Mỹ", "212 Nguyễn Trãi, Phường 3, Quận Bình Thạnh", "0908 666 777",
                    "4.9", "331", "65000", "1.1", "OPEN", "10.79850", "106.72250",
                    "Giặt áo dài 5 cửa, Giặt váy dạ hội, Thêu thủ công"},
            {"Nước Giặt Organic Xanh", "102 Lê Gia Trí, Phường 13, Quận Bình Thạnh", "0977 888 999",
                    "4.7", "178", "24000", "0.3", "OPEN", "10.79410", "106.72150",
                    "Nước giặt organic, Giặt trẻ em, Khử khuẩn UV"},
            {"Giặt Sạch Thanh Xuân", "14 Nguyễn Hữu Cảnh, Phường 13, Quận Bình Thạnh", "0919 999 000",
                    "4.5", "96", "15000", "0.4", "OPEN", "10.79520", "106.72190",
                    "Giặt sấy bình dân, Giao nhận tận nơi"},
            {"Giặt Bọc Yên Phước", "36 Hoa Phượng, Phường 2, Quận Bình Thạnh", "0936 111 222",
                    "4.6", "143", "21000", "0.8", "OPEN", "10.80150", "106.72050",
                    "Giặt chăn ga, Giặt rèm, Bọc nệm"},
            {"Giặt Nhanh 3N", "117 Phạm Ngũ Lão, Phường 13, Quận Bình Thạnh", "0925 333 444",
                    "4.4", "87", "14000", "0.3", "OPEN", "10.79380", "106.72080",
                    "Giặt nhanh 3 giờ, Giặt đồ thể thao"},
            {"Tiệm Giặt Khánh Hội", "304 Điện Biên Phủ, Phường 13, Quận Bình Thạnh", "028 3655 8888",
                    "4.8", "254", "23000", "1.1", "OPEN", "10.79290", "106.72220",
                    "Giặt sấy, Giặt hấp, Giao nhận Lavo Mini"},
            {"Giặt Áo Khoác Thu Đông", "96 Bùi Thị Xuân, Phường 13, Quận Bình Thạnh", "0904 555 666",
                    "4.5", "119", "26000", "0.6", "OPEN", "10.79620", "106.71900",
                    "Giặt áo khoác dạ, Giặt áo len, Hấp áo dạ"},
    };

    private static boolean seedShops(SQLiteDatabase db) {
        boolean changed = false;
        for (String[] s : AU_CO_SHOPS) {
            if (shopExists(db, s[0])) continue;
            ContentValues cv = new ContentValues();
            cv.put("name", s[0]);
            cv.put("address", s[1]);
            cv.put("phone", s[2]);
            cv.put("rating", Double.parseDouble(s[3]));
            cv.put("review_count", Integer.parseInt(s[4]));
            cv.put("price_per_kg", Integer.parseInt(s[5]));
            cv.put("distance_km", Double.parseDouble(s[6]));
            cv.put("status", s[7]);
            cv.put("latitude", Double.parseDouble(s[8]));
            cv.put("longitude", Double.parseDouble(s[9]));
            cv.put("services_list", s[10]);
            db.insert("shops", null, cv);
            changed = true;
        }
        return changed;
    }

    private static boolean shopExists(SQLiteDatabase db, String name) {
        android.database.Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM shops WHERE name = ?", new String[]{name});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n > 0;
    }

    // ======================================================
    // DỊCH VỤ & GÓI GIẶT
    // ======================================================

    // name, description, price, unit, icon
    private static final String[][] EXTRA_SERVICES = {
            {"Giặt sấy thể thao", "Chuyên dụng cho đồ thể thao, đồ tập gym, khử mùi bằng ozone", "22000",
                    "/ kg", "gh_washing_machine_1"},
            {"Giặt khô áo dài", "Giặt khô thủ công, là hơi thơm cho áo dài dạ hội", "75000", "/ bộ",
                    "gh_shirt"},
            {"Hấp phẳng quần tây", "Hấp phẳng dây quần, giữ form quần không nhăn", "35000", "/ chiếc",
                    "gh_shirt"},
            {"Giặt rèm cửa khổ lớn", "Giặt rèm cửa sổ, rèm cuốn, đuôi rèm, khử khuẩn", "85000",
                    "/ bộ", "gh_bag"},
            {"Vệ sinh nệm topper", "Vệ sinh nệm gối 1m8, hút bụi, khử mùi triệu kỹ", "450000", "/ chiếc",
                    "gh_bag"},
            {"Giặt gấp gọn quần áo", "Giặt sấy, gấp gọn và đóng gói riêng từng món", "24000", "/ kg",
                    "gh_washing_machine_1"},
            {"Giặt đồ lót & đồ ngủ", "Giặt khử trùng cho chăn ga, vỏ gối, khăn trải bàn", "20000",
                    "/ kg", "gh_bag"},
            {"Gói Giao nhận Lavo Mini", "Giao nhận tận cửa bằng xe máy điện VinFast, phí thấp nhất", "16000",
                    "/ chuyến", "gsm_ic_bike"},
            {"Gói Giao nhận Ưu tiên", "Ưu tiên lấy và giao trong 4 giờ, cam kết đúng giờ", "25000",
                    "/ chuyến", "gsm_ic_bike"},
            {"Gói Hội viên Tiết kiệm", "Miễn phí 5 chuyến giao nhận mỗi tháng + giảm 10% giặt sấy", "99000", "/ tháng", "gsm_ic_box_checked"},
            {"Gói Gia đình", "Giảm 15% cho đơn từ 10kg, ưu tiên tài xế quen", "149000", "/ tháng",
                    "gsm_ic_box_checked"},
            {"Tiệt trùng khuẩn", "Xử lý bằng nhiệt 70 độ C, diệt 99,9% vi khuẩn", "30000", "/ kg",
                    "gh_shield"},
    };

    private static boolean seedServices(SQLiteDatabase db) {
        boolean changed = false;
        for (String[] s : EXTRA_SERVICES) {
            if (serviceExists(db, s[0])) continue;
            ContentValues cv = new ContentValues();
            cv.put("name", s[0]);
            cv.put("description", s[1]);
            cv.put("price", Integer.parseInt(s[2]));
            cv.put("unit", s[3]);
            cv.put("icon_name", s[4]);
            db.insert("services", null, cv);
            changed = true;
        }
        return changed;
    }

    private static boolean serviceExists(SQLiteDatabase db, String name) {
        android.database.Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM services WHERE name = ?", new String[]{name});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n > 0;
    }

    // ======================================================
    // ĐƠN HÀNG
    // ======================================================

    private static final String[] SERVICE_TYPES = {
            "Giặt sấy quần áo hàng ngày",
            "Giặt khô áo vest cao cấp",
            "Giặt hấp áo dài",
            "Giặt chăn ga & vỏ gối",
            "Giặt & chăm sóc giày thể thao",
            "Vệ sinh nệm topper 1m8",
            "Giặt rèm cửa khổ lớn",
            "Giặt sấy đồ thể thao",
            "Hấp phẳng quần tây",
            "Giặt khô váy dạ hội",
            "Giặt gấp gọn theo bộ",
            "Tiệt trùng khử khuẩn quần áo",
    };

    private static final String[] RUNNING_LABELS = {
            "Tài xế đang đến lấy",
            "Shop đang kiểm tra đồ",
            "Đang giặt sấy",
            "Đang giao trả",
            "Chờ tài xế phân công",
    };

    private static final String[] CANCELLED_LABELS = {
            "Khách hàng đổi lịch",
            "Ngoài vùng nhận",
            "Shop báo hết giờ nhận",
            "Khách hàng huỷ đơn",
    };

    private static final String[] PAY_METHODS = {
            "Ví Lavo Mini", "Chuyển khoản QR", "Tiền mặt (COD)", "Thẻ ATM / Visa",
    };

    private static final String[][] SHIPPERS = {
            {"Trần Quốc Huy", "0908 123 456", "VinFast Feliz (59-G1 123.45)"},
            {"Lê Hoàng Long", "0918 333 444", "VinFast Klara S (59-S1 999.88)"},
            {"Nguyễn Văn Tuấn", "0977 888 999", "VinFast Evo 200 (59-P2 678.90)"},
            {"Phan Đức Thắng", "0913 456 789", "VinFast Feliz (59-G1 445.21)"},
            {"Hoàng Minh Đức", "0927 888 999", "VinFast Klara S (59-S1 332.10)"},
            {"Đỗ Anh Tuấn", "0944 555 666", "VinFast Evo 200 (59-P2 507.44)"},
            {"Võ Ngọc Bích", "0955 666 777", "VinFast Feliz (59-G1 776.02)"},
    };

    /** Số đơn hàng mẫu bổ sung. */
    private static final int EXTRA_ORDER_COUNT = 320;

    private static boolean seedOrders(SQLiteDatabase db) {
        boolean changed = false;
        int index = 0;
        for (int i = 0; i < EXTRA_ORDER_COUNT; i++) {
            String code = orderCode(i);
            if (orderExists(db, code)) continue;

            // Phân bố trạng thái theo tỉ lệ để giữ mix thực tế ở mọi quy mô:
            // ~35% đang chạy, ~45% đã xong, ~12% đã hủy, ~8% chờ xác nhận.
            String status;
            String statusLabel;
            int bucket = i % 100;
            if (bucket < 35) {
                status = "RUNNING";
                statusLabel = RUNNING_LABELS[i % RUNNING_LABELS.length];
            } else if (bucket < 80) {
                status = "COMPLETED";
                statusLabel = "Đã hoàn thành";
            } else if (bucket < 92) {
                status = "CANCELLED";
                statusLabel = CANCELLED_LABELS[i % CANCELLED_LABELS.length];
            } else {
                status = "RUNNING";
                statusLabel = "Chờ shop xác nhận";
            }

            String shopName = AU_CO_SHOPS[(i * 7) % AU_CO_SHOPS.length][0];
            String[] shipper = SHIPPERS[(i * 3) % SHIPPERS.length];
            double weight = 1.5 + ((i * 3) % 90) / 10.0;
            int price = 18000 + (i % 12) * 5000;
            int deliveryFee = 16000;
            String payMethod = PAY_METHODS[i % PAY_METHODS.length];
            boolean paid = "CANCELLED".equals(status) ? (i % 2 == 0) : (i % 4 != 3);

            ContentValues cv = new ContentValues();
            cv.put("order_code", code);
            cv.put("user_id", customerId(db, i));
            cv.put("shop_id", shopId(db, shopName));
            cv.put("shop_name", shopName);
            cv.put("service_type", SERVICE_TYPES[i % SERVICE_TYPES.length]);
            cv.put("weight_kg", weight);
            cv.put("status", status);
            cv.put("status_label", statusLabel);
            cv.put("pickup_address", HOME_ADDRESS);
            cv.put("delivery_address", HOME_ADDRESS);
            cv.put("total_price", price + deliveryFee);
            cv.put("delivery_fee", deliveryFee);
            cv.put("payment_method", payMethod);
            cv.put("payment_status", paid ? "PAID" : "UNPAID");
            cv.put("shipper_name", "RUNNING".equals(status) ? shipper[0] : shipper[0]);
            cv.put("shipper_phone", shipper[1]);
            cv.put("shipper_vehicle", shipper[2]);
            cv.put("created_at", createdAt(i));
            cv.put("estimated_delivery", estimatedDelivery(i, status));
            db.insert("orders", null, cv);
            changed = true;
            index++;
        }
        return changed;
    }

    private static String orderCode(int i) {
        return String.format(java.util.Locale.US, "GH-202611-%03d", 11 + i);
    }

    private static boolean orderExists(SQLiteDatabase db, String code) {
        android.database.Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM orders WHERE order_code = ?", new String[]{code});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n > 0;
    }

    /** Khách hàng nhận đơn: luân phiên trong nhóm khách hàng đã có. */
    private static int customerId(SQLiteDatabase db, int i) {
        int[] candidates = {1, 7, 8, 9, 10, 11, 12, 13};
        int id = candidates[i % candidates.length];
        return userIdExists(db, id) ? id : 1;
    }

    private static boolean userIdExists(SQLiteDatabase db, int id) {
        android.database.Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM users WHERE id = ?", new String[]{String.valueOf(id)});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n > 0;
    }

    private static int shopId(SQLiteDatabase db, String name) {
        android.database.Cursor c = db.rawQuery(
                "SELECT id FROM shops WHERE name = ? LIMIT 1", new String[]{name});
        int id = 1;
        if (c.moveToFirst()) id = c.getInt(0);
        c.close();
        return id;
    }

    private static String createdAt(int i) {
        int day = 26 - (i % 24);
        int hour = 7 + (i % 12);
        int minute = (i * 7) % 60;
        return String.format(java.util.Locale.US, "%02d/11 %02d:%02d", Math.max(day, 1), hour, minute);
    }

    private static String estimatedDelivery(int i, String status) {
        if ("CANCELLED".equals(status)) return "Đã hủy lúc " + (10 + i % 10) + ":" + (i * 3 % 60);
        int day = 26 - (i % 24) + 1;
        return String.format(java.util.Locale.US, "%02d/11, %02d:00 - %02d:00",
                Math.max(day, 1), 16 + (i % 6), 18 + (i % 6));
    }

    // ======================================================
    // THÔNG BÁO
    // ======================================================

    private static final int EXTRA_NOTIFICATION_COUNT = 220;

    private static boolean seedNotifications(SQLiteDatabase db) {
        boolean changed = false;
        for (int i = 0; i < EXTRA_NOTIFICATION_COUNT; i++) {
            String title = notificationTitle(i);
            if (notificationExists(db, title)) continue;
            int userId = (i % 5 == 0) ? 4 : customerId(db, i);
            ContentValues cv = new ContentValues();
            cv.put("user_id", userId);
            cv.put("title", title);
            cv.put("content", notificationContent(i));
            cv.put("type", notificationType(i));
            cv.put("is_read", i % 3 == 0 ? 0 : 1);
            cv.put("created_at", notifCreatedAt(i));
            db.insert("notifications", null, cv);
            changed = true;
        }
        return changed;
    }

    private static String notificationTitle(int i) {
        String[] titles = {
                "Tài xế Lavo Mini đang giao đồ đến bạn",
                "Tiệm đã nhận đồ của bạn",
                "Đơn giặt đã hoàn thành",
                "Voucher 20.000đ đón tuần mới",
                "Đơn hàng đã được hoàn tiền",
                "Bạn đã tiết kiệm 1.2kg khí thải CO2",
                "Shop đã cập nhật trạng thái đơn",
                "Giao nhận Lavo Mini đang vào cuộc",
                "Đơn giặt của bạn đang được xử lý",
                "Bạn đã thanh toán thành công",
                "Tài xế đã lấy đồ và đang trên đường tới shop",
                "Điểm nhận đồ đã được cập nhật",
        };
        return titles[i % titles.length] + " #AU" + (100 + i);
    }

    private static String notificationContent(int i) {
        String shop = AU_CO_SHOPS[i % AU_CO_SHOPS.length][0];
        String[] contents = {
                "Tài xế đang chở đồ giặt của bạn từ " + shop + " về " + HOME_SHORT
                        + ". Dự kiến đến trong 3 phút.",
                "Đồ giặt của bạn đã được kiểm tra, phân loại và tiến hành giặt sấy đúng quy trình tại "
                        + shop + ".",
                "Đơn giặt của bạn tại " + shop + " đã hoàn thành. Vui lòng kiểm tra và xác nhận.",
                "Nhập mã XANHSM20 để được giảm 20.000đ phí giao đồ bằng xe điện VinFast cho đơn từ 60.000đ.",
                "Đơn hàng đã được hoàn tiền về Ví Lavo Mini. Số dư đã cập nhật tự động.",
                "Cảm ơn bạn đã lựa chọn dịch vụ giao nhận bằng xe máy điện Lavo Mini thân thiện môi trường.",
                "Shop " + shop + " đang kiểm tra và phân loại đồ trước khi giặt.",
                "Xe điện Lavo Mini đang vào cuộc, tài xế sẽ ghé " + HOME_SHORT + " trong 10 phút.",
                "Đơn giặt của bạn tại " + shop + " đang được giặt sấy, dự kiến hoàn tất trong hôm nay.",
                "Bạn đã thanh toán thành công. Hóa đơn điện tử đã được lưu vào mục biên nhận.",
                "Tài xế đã lấy đồ và đang trên đường tới " + shop + ". Bạn sẽ nhận thông báo khi tới nơi.",
                "Điểm nhận đồ đã được cập nhật thành " + HOME_ADDRESS + ".",
        };
        return contents[i % contents.length];
    }

    private static String notificationType(int i) {
        String[] types = {"ORDER", "ORDER", "ORDER", "PROMO", "SYSTEM", "SYSTEM"};
        return types[i % types.length];
    }

    private static String notifCreatedAt(int i) {
        String[] when = {"Vừa xong", "5 phút trước", "30 phút trước", "1 giờ trước",
                "Hôm nay 08:00", "Hôm qua 15:30", "2 ngày trước", "3 ngày trước"};
        return when[i % when.length];
    }

    private static boolean notificationExists(SQLiteDatabase db, String title) {
        android.database.Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM notifications WHERE title = ?", new String[]{title});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n > 0;
    }

    // ======================================================
    // PHIẾU HỖ TRỢ / KHIẾU NẠI
    // ======================================================

    private static final String[][] EXTRA_TICKETS = {
            {"KN-0101", "1", "CUSTOMER", "Nguyễn Minh Anh", "0912 345 678", "GH-202611-013",
                    "Khiếu nại", "Áo sơ mi bị mất nút",
                    "Áo sơ mi trắng trả về thiếu 2 nút ở tay áo. Nhờ Admin kiểm tra ảnh bàn giao giúp tôi.",
                    "NEW", "", "26/11 08:20", "26/11 08:20"},
            {"KN-0102", "8", "CUSTOMER", "Trần Thị Hương", "0903 111 456", "GH-202611-017",
                    "Khiếu nại", "Giặt ố vàng trên cổ áo",
                    "Chiếc áo thun trắng có vết ố vàng ở cổ áo sau khi giặt, tiệm xử lý lại giúp tôi.",
                    "IN_PROGRESS", "Admin đang đối chiếu với tiệm và sẽ hoàn tiền hoặc giặt lại.",
                    "25/11 14:10", "26/11 09:05"},
            {"KN-0103", "9", "CUSTOMER", "Lê Văn Đức", "0918 222 333", "GH-202611-021",
                    "Sự cố", "Chậm giao hơn cam kết",
                    "Đơn hẹn giao 18:00 nhưng 21:30 mới tới nơi. Xin giải trình và hỗ trợ phí giao thêm.",
                    "IN_PROGRESS", "Đã ghi nhận, đang tính thêm phí giao chậm cho đơn này.",
                    "25/11 21:40", "26/11 10:15"},
            {"KN-0104", "10", "CUSTOMER", "Phạm Quốc Bảo", "0987 654 321", "GH-202611-026",
                    "Khiếu nại", "Vết thuốc tẩy còn trên vải",
                    "Áo polo còn dính vết thuốc tẩy, xin tiệm xử lý lại trước khi trả đồ.",
                    "NEW", "", "26/11 11:02", "26/11 11:02"},
            {"KN-0105", "11", "CUSTOMER", "Vũ Thị Mai Anh", "0976 543 210", "GH-202611-031",
                    "Hỗ trợ", "Hỏi về gói hội viên",
                    "Gói Hội viên Tiết kiệm có tự động gia hạn không? Mình muốn dừng sau tháng này.",
                    "RESOLVED", "Gói không tự động gia hạn, khách chỉ cần tắt trong mục cài đặt.",
                    "24/11 09:30", "24/11 15:12"},
            {"KN-0106", "12", "CUSTOMER", "Đỗ Hải Phòng", "0935 432 109", "GH-202611-036",
                    "Khiếu nại", "Sai khối lượng đồ",
                    "Cân đồ ra 4.2kg nhưng hóa đơn tính 5kg, nhờ Admin đối chiếu lại.",
                    "IN_PROGRESS", "Đang đối chiếu ảnh cân tại 2 đầu shop, sẽ hoàn 18.000đ nếu chênh.",
                    "23/11 17:25", "26/11 08:40"},
            {"HT-0121", "14", "SHIPPER", "Phan Đức Thắng", "0913 456 789", "GH-202611-022",
                    "Sự cố chuyến", "Xe hết pin giữa đường",
                    "Xe điện hết pin tại ngã tư Điện Biên Phủ - Nguyễn Văn Nghi, cần hỗ trợ đổi xe.",
                    "IN_PROGRESS", "Đã cử xe dự phòng, tài xế đến trong 12 phút.",
                    "26/11 07:55", "26/11 08:10"},
            {"HT-0122", "15", "SHIPPER", "Hoàng Minh Đức", "0927 888 999", "GH-202611-025",
                    "Sự cố chuyến", "Khách không có món đồ trong túi",
                    "Túi giặt có kèm 3 quần áo theo ghi chú nhưng món đồ không có trong túi.",
                    "NEW", "", "26/11 10:05", "26/11 10:05"},
            {"HT-0123", "16", "SHIPPER", "Đỗ Anh Tuấn", "0944 555 666", "GH-202611-029",
                    "Hỗ trợ đối tác", "Đề nghị tăng phí giao khu Âu Cơ",
                    "Khu 613 Âu Cơ giao nhiều chuyến nhưng phí vẫn 16.000đ, đề nghị xem xét lại.",
                    "IN_PROGRESS", "Đang xem xét điều chỉnh biểu phí theo khu vực.",
                    "25/11 16:30", "26/11 09:20"},
            {"HT-0124", "17", "SHIPPER", "Võ Ngọc Bích", "0955 666 777", "GH-202611-033",
                    "Sự cố chuyến", "Khóa cửa không mở được",
                    "Khách nói khóa cửa bị kẹt, tài xế chờ 15 phút. Nhờ hỗ trợ gọi khách.",
                    "RESOLVED", "Shop đã gọi kèm khách, đơn đã giao thành công lúc 19:20.",
                    "23/11 19:05", "23/11 19:35"},
            {"HT-0125", "3", "SHOP", "Chủ tiệm Wash & Dry Âu Cơ", "028 3822 8899", "GH-202611-028",
                    "Hỗ trợ đối tác", "Đề nghị tăng giờ nhận đơn cuối tuần",
                    "Cuối tuần lượng đơn tăng gấp 3 lần, tiệm xin nhận đơn đến 23:00 thay vì 21:00.",
                    "IN_PROGRESS", "Đã ghi nhận, đang đối chiếu lịch nhân sự của tiệm.",
                    "25/11 12:00", "26/11 10:00"},
            {"HT-0126", "13", "SHOP", "Chủ tiệm Giặt Nhanh 24H Âu Cơ", "028 3899 1122", "GH-202611-037",
                    "Hỗ trợ đối tác", "Đề nghị hỗ trợ xác minh danh tính khách",
                    "Có khách đặt nhiều đơn rồi huỷ liên tục, tiệm xin Admin hỗ trợ xác minh.",
                    "RESOLVED", "Đã ghi nhận, hỗ trợ xác minh cho 3 đơn gần nhất.",
                    "24/11 11:20", "24/11 16:45"},
            {"HT-0127", "5", "STAFF", "Nguyễn Thị Bích Ngọc", "0908 111 222", "GH-202611-041",
                    "Sự cố cửa hàng", "Máy giặt số 3 dừng giữa chừng",
                    "Máy giặt công nghiệp số 3 báo lỗi nhiệt độ trong lúc giặt chăn ga.",
                    "IN_PROGRESS", "Đã cử kỹ thuật viên kiểm tra, tạm dừng lịch nhận chăn ga.",
                    "26/11 06:50", "26/11 09:30"},
            {"HT-0128", "6", "STAFF", "Trương Đức Anh", "0907 333 444", "GH-202611-044",
                    "Sự cố cửa hàng", "Sai số lượng túi đồ bàn giao",
                    "Túi đồ GH-202611-044 bị nhoè tem nhãn, cần đối chiếu lại đầy đủ món trước khi giao.",
                    "RESOLVED", "Đã chụp ảnh kiểm đếm bổ sung và hoàn tất bàn giao cho khách.",
                    "22/11 14:10", "22/11 15:30"},
    };

    private static boolean seedSupportTickets(SQLiteDatabase db) {
        boolean changed = false;
        for (String[] t : EXTRA_TICKETS) {
            if (ticketExists(db, t[0])) continue;
            ContentValues cv = new ContentValues();
            cv.put("ticket_code", t[0]);
            cv.put("user_id", Integer.parseInt(t[1]));
            cv.put("sender_role", t[2]);
            cv.put("sender_name", t[3]);
            cv.put("sender_phone", t[4]);
            cv.put("order_code", t[5]);
            cv.put("category", t[6]);
            cv.put("title", t[7]);
            cv.put("content", t[8]);
            cv.put("status", t[9]);
            cv.put("admin_reply", t[10]);
            cv.put("created_at", t[11]);
            cv.put("updated_at", t[12]);
            db.insert("support_tickets", null, cv);
            changed = true;
        }
        return changed;
    }

    private static boolean ticketExists(SQLiteDatabase db, String code) {
        android.database.Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM support_tickets WHERE ticket_code = ?", new String[]{code});
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n > 0;
    }
}
