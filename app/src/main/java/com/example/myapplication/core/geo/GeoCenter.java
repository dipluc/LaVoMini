package com.example.myapplication.core.geo;

/**
 * GeoCenter - nguồn sự thật duy nhất cho toạ độ và địa chỉ trong toàn bộ dữ liệu mô phỏng.
 *
 * <p>Toàn bộ dữ liệu demo của ứng dụng tập trung quanh 613 Âu Cơ, Phường 13,
 * Quận Bình Thạnh, TP.HCM. Mọi toạ độ mặc định của bản đồ, mọi địa chỉ hiển thị
 * và mọi khoảng cách đều được tính từ điểm neo này.
 *
 * <p>Lớp này thuần Java (không phụ thuộc Android) để có thể kiểm thử đơn vị
 * trực tiếp trên JVM.
 */
public final class GeoCenter {

    /** Điểm neo trung tâm khu vực demo: 613 Âu Cơ, Phường 13, Bình Thạnh. */
    public static final double LAT = 10.79480;
    public static final double LON = 106.72050;

    /** Địa chỉ đầy đủ của điểm neo. */
    public static final String ADDRESS = "613 Âu Cơ, Phường 13, Quận Bình Thạnh, TP.HCM";

    /** Địa chỉ rút gọn, dùng cho nhãn trên bản đồ. */
    public static final String ADDRESS_SHORT = "613 Âu Cơ";

    /** Nhãn khu vực hiển thị trên thanh địa chỉ. */
    public static final String AREA_LABEL = "BÌNH THẠNH · TP.HCM";

    /** Phường chứa khu vực demo. */
    public static final String WARD = "Phường 13";

    /** Quận chứa khu vực demo. */
    public static final String DISTRICT = "Quận Bình Thạnh";

    /** Bán kính (mét) bao quanh điểm neo dùng để rải dữ liệu mô phỏng. */
    public static final double DEFAULT_RADIUS_M = 2200.0;

    private GeoCenter() {
    }

    /**
     * Khoảng cách thực (haversine) giữa hai điểm, tính bằng mét trên mặt cầu Trái Đất.
     *
     * @param lat1 vĩ độ điểm 1 (độ)
     * @param lon1 kinh độ điểm 1 (độ)
     * @param lat2 vĩ độ điểm 2 (độ)
     * @param lon2 kinh độ điểm 2 (độ)
     * @return khoảng cách tính bằng mét, luôn &gt;= 0
     */
    public static double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        final double earthRadius = 6371008.8; // bán kính Trái Đất theo IUGG, mét
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
    }

    /** Khoảng cách tính bằng mét từ điểm neo 613 Âu Cơ tới một toạ độ bất kỳ. */
    public static double distanceFromCenterMeters(double lat, double lon) {
        return distanceMeters(LAT, LON, lat, lon);
    }

    /** Quy đổi khoảng cách mét sang kilômét, làm tròn 1 chữ số thập phân. */
    public static double toKm(double meters) {
        return Math.round(meters / 10.0) / 100.0;
    }

    /**
     * Điểm trên mặt địa cầu ở hướng {@code bearing} (độ) và cách {@code distanceMeters}
     * so với điểm neo.
     *
     * @param bearing hướng đo bằng độ, 0 = bắc, 90 = đông
     */
    public static double[] offsetFromCenter(double bearing, double distanceMeters) {
        double rad = Math.toRadians(bearing);
        double dLat = (distanceMeters * Math.cos(rad)) / 111320.0;
        double dLon = (distanceMeters * Math.sin(rad))
                / (111320.0 * Math.cos(Math.toRadians(LAT)));
        return new double[]{LAT + dLat, LON + dLon};
    }
}
