package com.example.myapplication.core.geo;

/**
 * VnData - nguyên liệu ngôn ngữ để sinh dữ liệu mô phỏng có tính thực tế.
 *
 * <p>Các con đường, tên phường và mẫu tên tiệm lấy từ khu vực Bình Thạnh,
 * TP.HCM (quanh 613 Âu Cơ, Phường 13) để dữ liệu đọc lên trông như của người
 * thật trong khu vực demo.
 *
 * <p>Lớp thuần Java để kiểm thử đơn vị trực tiếp trên JVM.
 */
public final class VnData {

    /** Các con đường thật của Phường 13 và lân cận. */
    public static final String[] STREETS = {
            "Âu Cơ", "Điện Biên Phủ", "Nguyễn Hữu Cảnh", "Hoàng Văn Thụ",
            "Bùi Thị Xuân", "Nguyễn Khoái", "Phạm Ngũ Lão", "Nguyễn Văn Nghi",
            "Phan Đăng Lưu", "Hoài Ngọc", "Lê Gia Trí", "Nguyễn Trãi",
            "Hoa Phượng", "Đường D2", "Nguyễn Hữu Thọ", "Trần Quang Diệu",
            "Đặng Văn Ngữ", "Hẻm 156 Âu Cơ", "Nguyễn Huy Tưởng", "Phan Đình Phùng",
            "Trần Thị Nghè", "Lý Văn Phức", "Phạm Viết Chính", "Bạch Đằng",
            "Đinh Tiên Hoàng", "Tôn Đức Thắng", "Nguyễn Gia Trí", "Ung Văn Khiêm",
            "Nguyễn Văn Cừ", "Bình Triệu", "Nguyễn Huy Mậu", "Thái Thị Nhạn",
    };

    /** Các phường lân cận khu Phú Mỹ Hưng / Landmark 81. */
    public static final String[] WARDS = {
            "Phường 13", "Phường 12", "Phường 1", "Phường 2",
            "Phường 3", "Phường 22", "Phường 25",
    };

    /** Tiền tố tên người Việt. */
    public static final String[] FAMILY_NAMES = {
            "Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Huỳnh", "Phan", "Vũ",
            "Võ", "Đặng", "Bùi", "Đỗ", "Hồ", "Ngô", "Dương", "Lý",
            "Đào", "Mai", "Trương", "Cao", "Tô", "Đinh", "Chu", "Tạ",
            "Hà", "Kiều", "Thái", "Lâm", "Từ", "Ông",
    };

    /** Tên đệm nam. */
    public static final String[] MALE_NAMES = {
            "Văn Hùng", "Quốc Bảo", "Hoàng Long", "Đức Thắng", "Minh Khoa",
            "Anh Tuấn", "Ngọc Bích", "Thái Sơn", "Nhật Minh", "Đức Thành",
            "Gia Huy", "Phương Nam", "Thái Bình", "Hữu Phước", "Xuân Vinh",
            "Quang Huy", "Trọng Nghĩa", "Vĩnh Phát", "Bá Quân", "Khắc Duật",
    };

    /** Tên đệm nữ. */
    public static final String[] FEMALE_NAMES = {
            "Thị Hương", "Thanh Hà", "Thu Hà", "Mai Anh", "Bích Ngọc",
            "Thị Hồng", "Thu Trang", "Ngọc Ánh", "Thanh Vân", "Kim Ngân",
            "Hồng Nhung", "Thị Nga", "Tố Ninh", "Mỹ Duyên", "Thị Lan",
            "Hải Yến", "Phương Linh", "Thị Hồng Vân", "Tú Quyên", "Diệu Linh",
    };

    /** Mẫu tên tiệm giặt theo loại hình. */
    public static final String[] SHOP_PREFIXES = {
            "Giặt", "Giặt Nhanh", "Giặt Sấy", "Giặt Hấp", "Laundry", "Wash & Dry",
            "Tiệm Giặt", "Xưởng Giặt", "Giặt Ưu Tiên", "Giặt Cao Cấp",
    };

    /** Hậu tố tên tiệm. */
    public static final String[] SHOP_SUFFIXES = {
            "Sạch", "Sạch 24H", "Nhanh", "Xanh", "An Nhiên", "Cỏ May", "Minh Châu",
            "Hưng Phú", "Thanh Xuân", "Yên Phước", "Khánh Hội", "Bảo Ngọc",
            "Hòa Bình", "Tuệ Nhi", "Phúc Thịnh", "Đại Phát", "Tân Tiến",
            "Song Hỷ", "Vạn Lộc", "Phú Hưng", "Tân Bình", "Hoàng Gia",
            "Nam Thanh", "Thanh Bình", "Đại Phú", "Tân Phát", "Thiên Phú",
    };

    /** Loại dịch vụ mà một tiệm cung cấp. */
    public static final String[] SERVICE_GROUPS = {
            "Giặt sấy", "Giặt hấp", "Chăn ga gối nệm", "Giặt khô",
            "Chăm sóc giày", "Nước giặt sinh học", "Khử khuẩn tia cực tím",
            "Giao nhận tận nơi", "Sấy khô Ozon", "Giặt thảo cỏ",
    };

    /** Mẫu biển số xe máy điện VinFast. */
    public static final String[] VEHICLE_MODELS = {
            "VinFast Feliz", "VinFast Evo 200", "VinFast Klara S", "VinFast Evo 300",
    };

    /** Biển số xe điện dạng 59-x. */
    public static final String[] PLATE_PREFIXES = {
            "59-G1", "59-P2", "59-S1", "59-N3", "59-H4", "59-B5",
    };

    private VnData() {
    }

    /** Dựng tên đầy đủ ngẫu nhiên. */
    public static String randomName(DeterministicRandom rnd) {
        String family = rnd.pick(FAMILY_NAMES);
        boolean male = rnd.chance(0.5);
        String middle = rnd.pick(male ? MALE_NAMES : FEMALE_NAMES);
        return family + " " + middle;
    }

    /** Dựng tên tiệm giặt ngẫu nhiên. */
    public static String randomShopName(DeterministicRandom rnd) {
        String prefix = rnd.pick(SHOP_PREFIXES);
        String suffix = rnd.pick(SHOP_SUFFIXES);
        return prefix + " " + suffix;
    }

    /** Dựng số điện thoại Việt Nam hợp lệ theo dải đầu số di động. */
    public static String randomPhone(DeterministicRandom rnd) {
        String[] prefixes = {"0903", "0908", "0912", "0918", "0927", "0934", "0944",
                "0955", "0968", "0976", "0987", "0902", "0911", "0913", "0925"};
        String prefix = rnd.pick(prefixes);
        return prefix + " " + rnd.nextInt(100, 999) + " " + rnd.nextInt(100, 999);
    }

    /** Dựng số điện thoại cố định của tiệm (028). */
    public static String randomLandline(DeterministicRandom rnd) {
        return "028 " + rnd.nextInt(3000, 9999) + " " + rnd.nextInt(1000, 9999);
    }

    /** Dựng biển số xe máy điện. */
    public static String randomPlate(DeterministicRandom rnd) {
        return rnd.pick(VEHICLE_MODELS) + " ("
                + rnd.pick(PLATE_PREFIXES) + " "
                + rnd.nextInt(100, 999) + "."
                + rnd.nextInt(10, 99) + ")";
    }

    /** Dựng địa chỉ đầy đủ trên một con đường thật của khu vực demo. */
    public static String randomAddress(DeterministicRandom rnd) {
        int houseNumber = rnd.nextInt(1, 999);
        String street = rnd.pick(STREETS);
        String ward = rnd.pick(WARDS);
        return houseNumber + " " + street + ", " + ward + ", " + GeoCenter.DISTRICT;
    }
}
