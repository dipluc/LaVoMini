package com.example.myapplication.core.database;

import com.example.myapplication.core.geo.DeterministicRandom;
import com.example.myapplication.core.geo.GeoCenter;
import com.example.myapplication.core.geo.VnData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * MockDataGenerator - sinh dữ liệu mô phỏng số lượng lớn quanh khu 613 Âu Cơ.
 *
 * <p>Bộ sinh dùng LCG với hạt giống cố định nên cùng một đầu vào luôn cho ra
 * cùng một kết quả. Nhờ vậy dữ liệu mô phỏng tái lập được giữa các lần build
 * và có thể kiểm thử đơn vị trên JVM.
 *
 * <p>Mọi toạ độ đều được rải quanh {@link GeoCenter#LAT} / {@link GeoCenter#LON}
 * với khoảng cách thực (haversine) đúng, và {@code distanceKm} luôn được tính
 * lại từ toạ độ chứ không viết tay.
 */
public final class MockDataGenerator {

    /** Hạt giống cố định để dữ liệu mô phỏng luôn giống nhau. */
    public static final long SEED = 20261127L;

    /** Số tiệm sinh ra. */
    public static final int SHOP_COUNT = 120;

    /** Số khách hàng sinh ra. */
    public static final int CUSTOMER_COUNT = 60;

    /** Số tài xế sinh ra. */
    public static final int SHIPPER_COUNT = 24;

    /** Số nhân viên tiệm sinh ra. */
    public static final int STAFF_COUNT = 16;

    /** Số chủ tiệm sinh ra. */
    public static final int SHOP_OWNER_COUNT = 10;

    /** Số đơn hàng sinh ra. */
    public static final int ORDER_COUNT = 600;

    /** Số thông báo sinh ra. */
    public static final int NOTIFICATION_COUNT = 400;

    /** Số phiếu hỗ trợ sinh ra. */
    public static final int SUPPORT_TICKET_COUNT = 60;

    /** Số xe máy điện xung quanh điểm lấy đồ trên bản đồ. */
    public static final int VEHICLE_COUNT = 18;

    /** Bán kính rải dữ liệu (mét) quanh điểm neo. */
    private static final double RADIUS_M = GeoCenter.DEFAULT_RADIUS_M;

    private static final String[] RUNNING_LABELS = {
            "Tài xế đang đến lấy", "Shop đang kiểm tra đồ", "Đang giặt sấy",
            "Đang giao trả", "Chờ tài xế phân công", "Chờ shop xác nhận",
    };

    private static final String[] CANCELLED_LABELS = {
            "Khách hàng đổi lịch", "Ngoài vùng nhận", "Shop báo hết giờ nhận",
            "Khách hàng huỷ đơn", "Tài xế báo hủy",
    };

    private static final String[] PAY_METHODS = {
            "Ví Lavo Mini", "Chuyển khoản QR", "Tiền mặt (COD)", "Thẻ ATM / Visa",
    };

    private static final String[] SERVICE_TYPES = {
            "Giặt sấy quần áo hàng ngày", "Giặt khô áo vest cao cấp", "Giặt hấp áo dài",
            "Giặt chăn ga & vỏ gối", "Giặt & chăm sóc giày thể thao",
            "Vệ sinh nệm topper 1m8", "Giặt rèm cửa khổ lớn", "Giặt sấy đồ thể thao",
            "Hấp phẳng quần tây", "Giặt khô váy dạ hội", "Giặt gấp gọn theo bộ",
            "Tiệt trùng khử khuẩn quần áo",
    };

    private MockDataGenerator() {
    }

    /** Một điểm địa lý đã biết khoảng cách tới điểm neo. */
    public static final class GeoPoint2 {
        public final double lat;
        public final double lon;
        public final double distanceKm;

        GeoPoint2(double lat, double lon) {
            this.lat = lat;
            this.lon = lon;
            this.distanceKm = GeoCenter.toKm(GeoCenter.distanceFromCenterMeters(lat, lon));
        }
    }

    /** Rải một toạ độ ngẫu nhiên trong bán kính quanh điểm neo. */
    public static GeoPoint2 randomPoint(DeterministicRandom rnd, double maxRadiusM) {
        double bearing = rnd.nextDouble(0, 360);
        // sqrt để phân bố đều theo mật độ mặt phẳng, không dồn vào tâm.
        double radius = Math.sqrt(rnd.nextDouble()) * maxRadiusM;
        double[] p = GeoCenter.offsetFromCenter(bearing, radius);
        return new GeoPoint2(p[0], p[1]);
    }

    /** Một cửa hàng mô phỏng đã sinh xong. */
    public static final class ShopSeed {
        public final String name;
        public final String address;
        public final String phone;
        public final double rating;
        public final int reviewCount;
        public final int pricePerKg;
        public final double distanceKm;
        public final String status;
        public final double latitude;
        public final double longitude;
        public final String servicesList;

        ShopSeed(String name, String address, String phone, double rating, int reviewCount,
                 int pricePerKg, double distanceKm, String status,
                 double latitude, double longitude, String servicesList) {
            this.name = name;
            this.address = address;
            this.phone = phone;
            this.rating = rating;
            this.reviewCount = reviewCount;
            this.pricePerKg = pricePerKg;
            this.distanceKm = distanceKm;
            this.status = status;
            this.latitude = latitude;
            this.longitude = longitude;
            this.servicesList = servicesList;
        }

        /** Khoá tự nhiên duy nhất của tiệm trong toàn bộ dữ liệu mô phỏng. */
        public String naturalKey() {
            return name;
        }
    }

    /**
     * Sinh danh sách tiệm quanh 613 Âu Cơ.
     *
     * <p>Tên tiệm được sinh rồi loại trùng bằng cách thêm hậu tố số, nên
     * {@code naturalKey()} của mọi tiệm luôn khác nhau.
     */
    public static List<ShopSeed> generateShops(DeterministicRandom rnd) {
        List<ShopSeed> shops = new ArrayList<>();
        Set<String> usedNames = new HashSet<>();

        for (int i = 0; i < SHOP_COUNT; i++) {
            String name = uniqueShopName(rnd, usedNames);
            GeoPoint2 point = randomPoint(rnd, RADIUS_M);

            // Đánh giá lệch phân bố nghiêng về 4.5-4.9, có một ít tiệm thấp hơn.
            double rating = Math.round(rnd.nextDouble(3.9, 5.0) * 10) / 10.0;
            int reviews = rnd.nextInt(12, 420);
            int price = rnd.nextInt(5) * 3000 + 14000; // 14.000 - 26.000đ/kg
            // ~18% tiệm tạm ngưng để bộ lọc "đang mở cửa" có ý nghĩa.
            String status = rnd.chance(0.18) ? "CLOSED" : "OPEN";

            int serviceCount = rnd.nextInt(2, 4);
            StringBuilder services = new StringBuilder();
            Set<String> picked = new HashSet<>();
            for (int s = 0; s < serviceCount; s++) {
                String group = VnData.SERVICE_GROUPS[rnd.nextInt(VnData.SERVICE_GROUPS.length)];
                if (picked.add(group)) {
                    if (services.length() > 0) services.append(", ");
                    services.append(group);
                }
            }

            shops.add(new ShopSeed(
                    name,
                    VnData.randomAddress(rnd),
                    VnData.randomLandline(rnd),
                    rating,
                    reviews,
                    price,
                    point.distanceKm,
                    status,
                    point.lat,
                    point.lon,
                    services.toString()));
        }
        return shops;
    }

    /** Sinh tên tiệm chắc chắn chưa từng xuất hiện. */
    private static String uniqueShopName(DeterministicRandom rnd, Set<String> used) {
        for (int attempt = 0; attempt < 50; attempt++) {
            String name = VnData.randomShopName(rnd);
            if (used.add(name)) return name;
        }
        // Hết lượt thử thì thêm số thứ tự để đảm bảo duy nhất tuyệt đối.
        String name;
        do {
            name = VnData.randomShopName(rnd) + " " + (used.size() + 1);
        } while (!used.add(name));
        return name;
    }

    /** Một người dùng mô phỏng đã sinh xong. */
    public static final class UserSeed {
        public final String role;
        public final String name;
        public final String phone;
        public final String email;
        public final String address;
        public final int walletBalance;
        public final double rating;
        public final int totalOrders;

        UserSeed(String role, String name, String phone, String email, String address,
                 int walletBalance, double rating, int totalOrders) {
            this.role = role;
            this.name = name;
            this.phone = phone;
            this.email = email;
            this.address = address;
            this.walletBalance = walletBalance;
            this.rating = rating;
            this.totalOrders = totalOrders;
        }

        /** Khoá tự nhiên duy nhất của người dùng. */
        public String naturalKey() {
            return email;
        }
    }

    /** Sinh người dùng cho một vai trò. */
    public static List<UserSeed> generateUsers(DeterministicRandom rnd, String role, int count) {
        List<UserSeed> users = new ArrayList<>();
        Set<String> usedEmails = new HashSet<>();
        Set<String> usedPhones = new HashSet<>();

        for (int i = 0; i < count; i++) {
            String name = VnData.randomName(rnd);
            String phone = uniquePhone(rnd, usedPhones);
            String email = uniqueEmail(rnd, role, i, usedEmails);

            int balance = rnd.nextInt(2) == 0
                    ? rnd.nextInt(5, 90) * 10000
                    : rnd.nextInt(100, 900) * 1000;
            double rating = Math.round(rnd.nextDouble(4.0, 5.0) * 10) / 10.0;
            int orders = rnd.nextInt(3, 480);

            users.add(new UserSeed(role, name, phone, email,
                    VnData.randomAddress(rnd), balance, rating, orders));
        }
        return users;
    }

    private static String uniquePhone(DeterministicRandom rnd, Set<String> used) {
        for (int attempt = 0; attempt < 50; attempt++) {
            String phone = VnData.randomPhone(rnd);
            if (used.add(phone)) return phone;
        }
        String phone;
        do {
            phone = VnData.randomPhone(rnd) + " " + used.size();
        } while (!used.add(phone));
        return phone;
    }

    private static String uniqueEmail(DeterministicRandom rnd, String role, int index, Set<String> used) {
        String base = role.toLowerCase(Locale.ROOT) + "." + index + "."
                + Math.abs(rnd.nextInt(100000, 999999));
        String email = base + "@lavomini.vn";
        if (used.add(email)) return email;
        String candidate;
        int suffix = 1;
        do {
            candidate = base + "+" + (suffix++) + "@lavomini.vn";
        } while (!used.add(candidate));
        return candidate;
    }

    /** Một đơn hàng mô phỏng đã sinh xong. */
    public static final class OrderSeed {
        public final String orderCode;
        public final int customerIndex;
        public final int shopIndex;
        public final String serviceType;
        public final double weightKg;
        public final String status;
        public final String statusLabel;
        public final int totalPrice;
        public final int deliveryFee;
        public final String paymentMethod;
        public final boolean paid;
        public final int shipperIndex;
        public final String createdAt;
        public final String estimatedDelivery;

        OrderSeed(String orderCode, int customerIndex, int shopIndex, String serviceType,
                  double weightKg, String status, String statusLabel, int totalPrice,
                  int deliveryFee, String paymentMethod, boolean paid, int shipperIndex,
                  String createdAt, String estimatedDelivery) {
            this.orderCode = orderCode;
            this.customerIndex = customerIndex;
            this.shopIndex = shopIndex;
            this.serviceType = serviceType;
            this.weightKg = weightKg;
            this.status = status;
            this.statusLabel = statusLabel;
            this.totalPrice = totalPrice;
            this.deliveryFee = deliveryFee;
            this.paymentMethod = paymentMethod;
            this.paid = paid;
            this.shipperIndex = shipperIndex;
            this.createdAt = createdAt;
            this.estimatedDelivery = estimatedDelivery;
        }

        /** Khoá tự nhiên duy nhất của đơn hàng. */
        public String naturalKey() {
            return orderCode;
        }
    }

    /** Sinh đơn hàng rải đều trong khoảng 30 ngày gần nhất. */
    public static List<OrderSeed> generateOrders(DeterministicRandom rnd,
                                                 int customerCount, int shopCount, int shipperCount) {
        List<OrderSeed> orders = new ArrayList<>();

        for (int i = 0; i < ORDER_COUNT; i++) {
            String code = String.format(Locale.US, "GH-202611-%04d", 100 + i);

            // 45% đang chạy, 40% đã xong, 15% đã hủy.
            int bucket = i % 20;
            String status;
            String statusLabel;
            if (bucket < 9) {
                status = "RUNNING";
                statusLabel = RUNNING_LABELS[i % RUNNING_LABELS.length];
            } else if (bucket < 17) {
                status = "COMPLETED";
                statusLabel = "Đã hoàn thành";
            } else {
                status = "CANCELLED";
                statusLabel = CANCELLED_LABELS[i % CANCELLED_LABELS.length];
            }

            int customerIndex = rnd.nextInt(customerCount);
            int shopIndex = rnd.nextInt(shopCount);
            int shipperIndex = rnd.nextInt(shipperCount);

            String serviceType = SERVICE_TYPES[i % SERVICE_TYPES.length];
            double weight = Math.round(rnd.nextDouble(1.0, 12.0) * 10) / 10.0;
            int laundryFee = rnd.nextInt(2, 9) * 5000 + 20000;
            int deliveryFee = rnd.nextInt(2) == 0 ? 16000 : 25000;
            String payMethod = PAY_METHODS[rnd.nextInt(PAY_METHODS.length)];
            boolean paid = !"CANCELLED".equals(status) ? rnd.chance(0.85) : rnd.chance(0.4);

            int dayOffset = rnd.nextInt(0, 30);
            int hour = rnd.nextInt(7, 21);
            int minute = rnd.nextInt(0, 60);
            String createdAt = String.format(Locale.US, "%02d/11 %02d:%02d",
                    Math.max(1, 30 - dayOffset), hour, minute);
            String estimatedDelivery = "CANCELLED".equals(status)
                    ? "Đã hủy lúc " + hour + ":" + String.format(Locale.US, "%02d", minute)
                    : String.format(Locale.US, "%02d/11, %02d:00 - %02d:00",
                    Math.min(30, Math.max(1, 30 - dayOffset + 1)), 17 + rnd.nextInt(4), 19 + rnd.nextInt(4));

            orders.add(new OrderSeed(code, customerIndex, shopIndex, serviceType, weight,
                    status, statusLabel, laundryFee + deliveryFee, deliveryFee, payMethod,
                    paid, shipperIndex, createdAt, estimatedDelivery));
        }
        return orders;
    }

    /** Một thông báo mô phỏng đã sinh xong. */
    public static final class NotificationSeed {
        public final String title;
        public final int customerIndex;
        public final String content;
        public final String type;
        public final boolean read;
        public final String createdAt;

        NotificationSeed(String title, int customerIndex, String content, String type,
                         boolean read, String createdAt) {
            this.title = title;
            this.customerIndex = customerIndex;
            this.content = content;
            this.type = type;
            this.read = read;
            this.createdAt = createdAt;
        }

        /** Khoá tự nhiên duy nhất của thông báo. */
        public String naturalKey() {
            return title;
        }
    }

    /** Sinh thông báo cho khách hàng. */
    public static List<NotificationSeed> generateNotifications(DeterministicRandom rnd,
                                                               int customerCount,
                                                               List<ShopSeed> shops) {
        List<NotificationSeed> notifications = new ArrayList<>();
        Set<String> usedTitles = new HashSet<>();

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
                "Tài xế đã lấy đồ và đang trên đường tới tiệm",
                "Điểm nhận đồ đã được cập nhật",
        };
        String[] types = {"ORDER", "ORDER", "ORDER", "PROMO", "SYSTEM", "SYSTEM"};
        String[] when = {"Vừa xong", "5 phút trước", "30 phút trước", "1 giờ trước",
                "Hôm nay 08:00", "Hôm qua 15:30", "2 ngày trước", "3 ngày trước"};

        for (int i = 0; i < NOTIFICATION_COUNT; i++) {
            String title = titles[i % titles.length] + " #AU" + (100 + i);
            if (!usedTitles.add(title)) continue;

            int customerIndex = rnd.nextInt(customerCount);
            String shop = shops.get(rnd.nextInt(shops.size())).name;
            String content = "Đơn giặt của bạn tại " + shop + " tại " + GeoCenter.ADDRESS_SHORT
                    + " đã được cập nhật. Dự kiến hoàn tất trong hôm nay.";

            notifications.add(new NotificationSeed(title, customerIndex, content,
                    types[i % types.length], rnd.chance(0.65),
                    when[rnd.nextInt(when.length)]));
        }
        return notifications;
    }

    /** Một phiếu hỗ trợ mô phỏng đã sinh xong. */
    public static final class TicketSeed {
        public final String ticketCode;
        public final String role;
        public final int userIndex;
        public final String orderCode;
        public final String category;
        public final String title;
        public final String content;
        public final String status;
        public final String adminReply;
        public final String createdAt;
        public final String updatedAt;

        TicketSeed(String ticketCode, String role, int userIndex, String orderCode,
                   String category, String title, String content, String status,
                   String adminReply, String createdAt, String updatedAt) {
            this.ticketCode = ticketCode;
            this.role = role;
            this.userIndex = userIndex;
            this.orderCode = orderCode;
            this.category = category;
            this.title = title;
            this.content = content;
            this.status = status;
            this.adminReply = adminReply;
            this.createdAt = createdAt;
            this.updatedAt = updatedAt;
        }

        /** Khoá tự nhiên duy nhất của phiếu hỗ trợ. */
        public String naturalKey() {
            return ticketCode;
        }
    }

    /** Sinh phiếu hỗ trợ từ mọi vai trò. */
    public static List<TicketSeed> generateTickets(DeterministicRandom rnd,
                                                   List<OrderSeed> orders) {
        List<TicketSeed> tickets = new ArrayList<>();

        String[] categories = {"Khiếu nại", "Sự cố chuyến", "Hỗ trợ đối tác", "Sự cố cửa hàng"};
        String[] customerTitles = {
                "Áo sơ mi bị mất nút", "Giặt ố vàng trên cổ áo", "Chậm giao hơn cam kết",
                "Vết thuốc tẩy còn trên vải", "Hỏi về gói hội viên", "Sai khối lượng đồ",
                "Túi giặt bị rách", "Quên mã nhận túi đồ",
        };
        String[] shipperTitles = {
                "Xe hết pin giữa đường", "Khách không có món đồ trong túi",
                "Đề nghị tăng phí giao khu Âu Cơ", "Khóa cửa không mở được",
                "Giao đến nơi nhưng không ai ở nhà",
        };
        String[] shopTitles = {
                "Đề nghị tăng giờ nhận đơn cuối tuần", "Đề nghị hỗ trợ xác minh danh tính khách",
                "Máy giặt số 3 dừng giữa chừng", "Sai số lượng túi đồ bàn giao",
        };
        String[] statuses = {
                SupportTicket.STATUS_NEW, SupportTicket.STATUS_IN_PROGRESS, SupportTicket.STATUS_RESOLVED,
        };

        for (int i = 0; i < SUPPORT_TICKET_COUNT; i++) {
            boolean isCustomer = i % 3 != 2;
            boolean isShipper = i % 3 == 2 && i % 2 == 0;

            String role = isCustomer ? "CUSTOMER" : (isShipper ? "SHIPPER" : "SHOP");
            String category = isCustomer ? categories[i % 2]
                    : (isShipper ? categories[1] : categories[2]);
            String title = isCustomer ? customerTitles[i % customerTitles.length]
                    : (isShipper ? shipperTitles[i % shipperTitles.length]
                    : shopTitles[i % shopTitles.length]);

            int orderIndex = rnd.nextInt(orders.size());
            String orderCode = orders.get(orderIndex).orderCode;

            String status = statuses[i % statuses.length];
            String reply = SupportTicket.STATUS_RESOLVED.equals(status)
                    ? "Đã ghi nhận và xử lý xong, cảm ơn bạn đã phản hồi."
                    : SupportTicket.STATUS_IN_PROGRESS.equals(status)
                    ? "Admin đang đối chiếu và sẽ phản hồi trong hôm nay."
                    : "";

            int hour = rnd.nextInt(7, 21);
            int minute = rnd.nextInt(0, 60);
            String createdAt = String.format(Locale.US, "%02d/11 %02d:%02d",
                    rnd.nextInt(1, 28), hour, minute);
            String updatedAt = String.format(Locale.US, "%02d/11 %02d:%02d",
                    rnd.nextInt(1, 28), Math.min(22, hour + rnd.nextInt(1, 3)), minute);

            tickets.add(new TicketSeed(
                    String.format(Locale.US, "%s-%04d", category.contains("Khiếu") ? "KN" : "HT", 200 + i),
                    role, i, orderCode, category, title,
                    "Nội dung: " + title + " tại khu vực " + GeoCenter.ADDRESS_SHORT
                            + ". Đề nghị hỗ trợ kiểm tra giúp mình.",
                    status, reply, createdAt, updatedAt));
        }
        return tickets;
    }
}
