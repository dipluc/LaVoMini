"""AD01: thay số liệu cứng của 3 tab bằng thống kê thật từ SQLite."""
import re
import sys

p = sys.argv[1]
s = open(p, encoding="utf-8").read()

# 1) Lambda của thanh tab → chỉ đổi kỳ rồi tính lại.
start = s.index("                idx -> {\n                    TextView tvHero")
end = s.index("                });", start) + len("                });")
s = s[:start] + "                idx -> { period = idx; refreshDashboard(); });" + s[end:]

# 2) Trường kỳ đang xem.
s = s.replace("    private static final int TAG_ADMIN_INBOX_PILL = 0x7F0A9902;",
              "    private static final int TAG_ADMIN_INBOX_PILL = 0x7F0A9902;\n\n    /** 0 hôm nay, 1 bảy ngày, 2 khu vực Bình Thạnh. */\n    private int period = 0;", 1)

# 3) Khối "số liệu đơn" cũ → thống kê đầy đủ.
old_start = s.index("        // Cập nhật số liệu đơn hàng thực tế từ SQLite")
old_end = s.index("    private int dp(int dp)")
new_block = '''        // Số liệu thật theo kỳ đang chọn.
        List<Order> scoped = new java.util.ArrayList<>();
        for (Order o : db.getAllOrders()) {
            if (inPeriod(o)) scoped.add(o);
        }
        int running = 0, completed = 0, cancelled = 0, revenue = 0;
        for (Order o : scoped) {
            if ("COMPLETED".equalsIgnoreCase(o.status)) { completed++; revenue += o.totalPrice; }
            else if ("CANCELLED".equalsIgnoreCase(o.status)) cancelled++;
            else running++;
        }
        int openShops = 0, totalShops = 0;
        for (com.example.myapplication.core.database.Shop sh : db.getAllShops()) {
            if (period == 2 && (sh.address == null || !sh.address.contains("Bình Thạnh"))) continue;
            totalShops++;
            if ("OPEN".equalsIgnoreCase(sh.status)) openShops++;
        }
        int activeShippers = 0, totalShippers = 0;
        for (com.example.myapplication.core.database.User u : db.getUsersByRole("SHIPPER")) {
            totalShippers++;
            if ("APPROVED".equals(db.getApprovalStatus(u.id))) activeShippers++;
        }
        int pendingPartners = db.getPendingPartners().size();

        String today = new java.text.SimpleDateFormat("dd/MM", java.util.Locale.US).format(new java.util.Date());
        String[] heroes = {"Vận hành ngày " + today, "Tổng hợp 7 ngày gần nhất", "Khu vực Bình Thạnh"};
        setText(R.id.vanHanhNgay2311, heroes[period]);
        setText(R.id.n60Don5CuaHangHoatDong, scoped.size() + " đơn · " + openShops + "/" + totalShops + " cửa hàng đang mở");
        setText(R.id.n42162, completed + " / " + running + " / " + cancelled);
        setText(R.id.n4410000d, String.format(java.util.Locale.US, "%,dđ", revenue).replace(',', '.'));
        setText(R.id.shipperTrucTuyen2, "Shipper đang hoạt động");
        setText(R.id.n45, activeShippers + " / " + totalShippers);
        setText(R.id.n3HoSo, pendingPartners + " hồ sơ");
    }

    /** Đơn có thuộc kỳ đang xem không (ngày lưu dạng dd/MM HH:mm hoặc "Hôm nay"/"Vừa xong"). */
    private boolean inPeriod(Order o) {
        if (period == 2) {
            String a = (o.pickupAddress == null ? "" : o.pickupAddress) + " " + (o.deliveryAddress == null ? "" : o.deliveryAddress);
            return a.contains("Bình Thạnh");
        }
        String c = o.createdAt == null ? "" : o.createdAt.trim();
        if (c.startsWith("Hôm nay") || c.startsWith("Vừa xong")) return true;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\\\d{1,2})/(\\\\d{1,2})").matcher(c);
        if (!m.find()) return period == 1;
        java.util.Calendar now = java.util.Calendar.getInstance();
        java.util.Calendar d = java.util.Calendar.getInstance();
        d.set(java.util.Calendar.DAY_OF_MONTH, Integer.parseInt(m.group(1)));
        d.set(java.util.Calendar.MONTH, Integer.parseInt(m.group(2)) - 1);
        if (d.after(now)) d.add(java.util.Calendar.YEAR, -1);
        long days = (now.getTimeInMillis() - d.getTimeInMillis()) / 86400000L;
        return period == 0 ? days == 0 : days >= 0 && days < 7;
    }

    private void setText(int id, String value) {
        TextView t = findViewById(id);
        if (t != null) t.setText(value);
    }

'''
s = s[:old_start] + new_block + s[old_end:]
open(p, "w", encoding="utf-8").write(s)
print("patched")
