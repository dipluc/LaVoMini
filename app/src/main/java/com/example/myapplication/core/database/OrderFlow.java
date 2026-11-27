package com.example.myapplication.core.database;

import java.util.Locale;

/**
 * Luồng xử lý đơn — MỘT nguồn sự thật cho khách, tiệm, nhân viên, shipper và admin.
 *
 * <pre>
 * NEW ─tiệm nhận→ ACCEPTED ─shipper nhận chuyến→ PICKING_UP ─đã lấy đồ→ PICKED_UP
 *  └─tiệm từ chối→ REJECTED
 * PICKED_UP ─đồ về tiệm→ AT_SHOP ─kiểm đếm, chốt cân→ WASHING ─QC xong→ READY
 * READY ─giao túi cho shipper→ DELIVERING ─giao xong→ DONE
 * </pre>
 *
 * Quy tắc: chỉ đi TỚI (không lùi), mỗi bước có vai trò được phép thực hiện.
 * Cột status cũ (PENDING / RUNNING / COMPLETED / CANCELLED) được suy ra từ stage để
 * các màn cũ vẫn lọc đúng.
 */
public final class OrderFlow {

    public static final String NEW = "NEW";
    public static final String ACCEPTED = "ACCEPTED";
    public static final String PICKING_UP = "PICKING_UP";
    public static final String PICKED_UP = "PICKED_UP";
    public static final String AT_SHOP = "AT_SHOP";
    public static final String WASHING = "WASHING";
    public static final String READY = "READY";
    public static final String DELIVERING = "DELIVERING";
    public static final String DONE = "DONE";
    public static final String REJECTED = "REJECTED";
    public static final String CANCELLED = "CANCELLED";

    /** Thứ tự các bước chính. */
    public static final String[] STEPS = {NEW, ACCEPTED, PICKING_UP, PICKED_UP, AT_SHOP, WASHING, READY, DELIVERING, DONE};

    private OrderFlow() {}

    public static int index(String stage) {
        for (int i = 0; i < STEPS.length; i++) if (STEPS[i].equals(stage)) return i;
        return -1;
    }

    public static boolean isClosed(String stage) {
        return DONE.equals(stage) || REJECTED.equals(stage) || CANCELLED.equals(stage);
    }

    /** Nhãn hiển thị cho khách & tiệm. */
    public static String label(String stage) {
        switch (stage == null ? "" : stage) {
            case NEW: return "Chờ tiệm xác nhận";
            case ACCEPTED: return "Tiệm đã nhận đơn · chờ shipper lấy đồ";
            case PICKING_UP: return "Shipper đang đến lấy đồ";
            case PICKED_UP: return "Đã lấy đồ · đang mang tới tiệm";
            case AT_SHOP: return "Đồ đã tới tiệm · chờ kiểm đếm";
            case WASHING: return "Đã kiểm đếm · đang giặt";
            case READY: return "Giặt xong · chờ giao trả";
            case DELIVERING: return "Đang giao trả";
            case DONE: return "Đã hoàn thành";
            case REJECTED: return "Tiệm từ chối đơn";
            case CANCELLED: return "Đã huỷ";
            default: return "Đang xử lý";
        }
    }

    /** Tên ngắn của bước (dùng cho thanh tiến trình). */
    public static String shortLabel(String stage) {
        switch (stage == null ? "" : stage) {
            case NEW: return "Chờ xác nhận";
            case ACCEPTED: return "Đã nhận đơn";
            case PICKING_UP: return "Đang lấy đồ";
            case PICKED_UP: return "Đã lấy đồ";
            case AT_SHOP: return "Đồ tới tiệm";
            case WASHING: return "Đang giặt";
            case READY: return "Sẵn sàng trả";
            case DELIVERING: return "Đang giao trả";
            case DONE: return "Hoàn tất";
            case REJECTED: return "Bị từ chối";
            case CANCELLED: return "Đã huỷ";
            default: return "";
        }
    }

    /** Trạng thái tổng (cột status cũ) suy ra từ stage. */
    public static String statusOf(String stage) {
        if (NEW.equals(stage)) return "PENDING";
        if (DONE.equals(stage)) return "COMPLETED";
        if (REJECTED.equals(stage) || CANCELLED.equals(stage)) return "CANCELLED";
        return "RUNNING";
    }

    /** Ai làm bước TIẾP THEO sau stage này: SHOP, SHIPPER hoặc null (đã đóng). */
    public static String nextActor(String stage) {
        switch (stage == null ? "" : stage) {
            case NEW: case AT_SHOP: case WASHING: return "SHOP";
            case ACCEPTED: case PICKING_UP: case PICKED_UP: case READY: case DELIVERING: return "SHIPPER";
            default: return null;
        }
    }

    /** Bước kế tiếp trên luồng chính (null nếu đã đóng). */
    public static String next(String stage) {
        int i = index(stage);
        if (i < 0 || i >= STEPS.length - 1) return null;
        return STEPS[i + 1];
    }

    /** Tên hành động để tiệm bấm chuyển sang bước kế tiếp (null nếu không phải việc của tiệm). */
    public static String shopActionLabel(String stage) {
        switch (stage == null ? "" : stage) {
            case NEW: return "Xác nhận nhận đơn";
            case PICKED_UP: return "Xác nhận đồ đã tới tiệm";
            case AT_SHOP: return "Kiểm đếm, chốt cân · bắt đầu giặt";
            case WASHING: return "QC xong · sẵn sàng trả";
            case READY: return "Đã giao túi cho shipper";
            default: return null;
        }
    }

    /** Lời nhắn chờ khi bước kế tiếp không thuộc tiệm. */
    public static String waitingText(String stage) {
        switch (stage == null ? "" : stage) {
            case ACCEPTED: return "Chờ shipper nhận chuyến lấy đồ";
            case PICKING_UP: return "Shipper đang đến lấy đồ của khách";
            case DELIVERING: return "Shipper đang giao trả cho khách";
            default: return null;
        }
    }

    /** Vai trò có được phép đưa đơn từ {@code from} sang {@code to} không. */
    public static boolean canMove(String from, String to, String role) {
        if (isClosed(from)) return false;
        String r = role == null ? "" : role.toUpperCase(Locale.ROOT);
        boolean admin = "ADMIN".equals(r);
        boolean shop = "SHOP".equals(r);
        boolean shipper = "SHIPPER".equals(r);
        if (REJECTED.equals(to)) return NEW.equals(from) && (shop || admin);
        if (CANCELLED.equals(to)) return admin || ("CUSTOMER".equals(r) && NEW.equals(from));
        int a = index(from), b = index(to);
        if (a < 0 || b < 0 || b <= a) return false; // chỉ đi tới
        if (admin) return b == a + 1;
        switch (to) {
            case ACCEPTED: return shop && a == index(NEW);
            case PICKING_UP: case PICKED_UP: return shipper && b == a + 1;
            case AT_SHOP: return (shipper || shop) && PICKED_UP.equals(from);            // shipper bàn giao hoặc tiệm xác nhận nhận
            case WASHING: case READY: return shop && b == a + 1;
            case DELIVERING: return (shop || shipper) && a >= index(READY);
            case DONE: return (shipper || "CUSTOMER".equals(r)) && a >= index(DELIVERING)
                    || (shop && a >= index(READY));      // khách tự tới lấy tại tiệm
            default: return false;
        }
    }

    /** Suy stage từ dữ liệu cũ (status + nhãn tự do) để chuyển đổi đơn đã có. */
    public static String fromLegacy(String status, String label) {
        if ("PENDING".equals(status)) return NEW;
        if ("COMPLETED".equals(status)) return DONE;
        if ("CANCELLED".equals(status)) return CANCELLED;
        String l = label == null ? "" : label.toLowerCase(Locale.ROOT);
        if (l.contains("đang giao") || l.contains("giao trả") || l.contains("nhận đồ sạch") || l.contains("thu tiền")) return DELIVERING;
        if (l.contains("giặt xong") || l.contains("chờ giao") || l.contains("sẵn sàng")) return READY;
        if (l.contains("giặt") || l.contains("sấy") || l.contains("kiểm đếm") || l.contains("chốt")) return WASHING;
        if (l.contains("bàn giao đồ cho shop") || l.contains("tới tiệm")) return AT_SHOP;
        if (l.contains("đã lấy đồ") || l.contains("mang tới")) return PICKED_UP;
        if (l.contains("đến lấy") || l.contains("nhận chuyến") || l.contains("điểm lấy")) return PICKING_UP;
        return ACCEPTED;
    }
}
