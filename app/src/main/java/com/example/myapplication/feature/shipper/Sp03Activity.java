package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShipperTrip;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SP03 · Trang chủ shipper.
 */
public class Sp03Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_home);

        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;
        Flow.bindActions(this, R.id.xemLoiMoiChuyen);
        SupportDispatcher.attachTopBarSupport(this, "SHIPPER", "Hỗ trợ shipper");

        TextView heroTitle = findViewById(R.id.chaoHuyChonChuyenThoi);
        int meId = com.example.myapplication.core.session.SessionManager.getUserId(this);
        com.example.myapplication.core.database.AppDatabaseHelper pdb =
                com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this);
        com.example.myapplication.core.database.User meUser = pdb.getUser(meId);
        String firstName = "bạn";
        if (meUser != null && meUser.name != null && !meUser.name.trim().isEmpty()) {
            String[] parts = meUser.name.trim().split(" +");
            firstName = parts[parts.length - 1];
        }
        final String hello = "Chào " + firstName + ", chọn chuyến thôi!";
        boolean online = pdb.isShipperOnlineFlag(meId);
        if (heroTitle != null) heroTitle.setText(online ? hello : "Đang tạm nghỉ nhận chuyến");
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.trucTuyen, R.id.tamNghi},
                new int[]{R.id.trucTuyen2, R.id.tamNghi2},
                online ? 0 : 1,
                idx -> {
                    // Ghi trạng thái thật để hệ thống điều phối chuyến (ưu tiên shipper đang trực tuyến).
                    double[] loc = lastLocation();
                    pdb.setShipperPresence(meId, idx == 0, loc == null ? null : loc[0], loc == null ? null : loc[1]);
                    if (idx == 0 && loc == null && !hasLocationPermission()) {
                        // Cần vị trí thật để hệ thống chọn shipper gần tiệm nhất.
                        requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,
                                android.Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
                    }
                    if (heroTitle != null) heroTitle.setText(idx == 0 ? hello : "Đang tạm nghỉ nhận chuyến");
                    android.widget.Toast.makeText(this, idx == 0 ? "Đang trực tuyến · sẵn sàng nhận chuyến"
                            : "Đã tạm nghỉ · không nhận chuyến mới", android.widget.Toast.LENGTH_SHORT).show();
                }
        );

        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.layDo5, R.id.giaoTra3},
                new int[]{R.id.layDo52, R.id.giaoTra32},
                0,
                idx -> refreshShipperHome()
        );

        Flow.bindScreen(this, R.id.codDangGiu, "SP18");

        // Bỏ số "5/3" giả — chỉ còn nhãn gọn để chọn loại chuyến.
        setText(R.id.layDo52, "Lấy đồ");
        setText(R.id.giaoTra32, "Giao trả");
        refreshShipperHome();
    }

    private void refreshShipperHome() {
        int meId = com.example.myapplication.core.session.SessionManager.getUserId(this);
        com.example.myapplication.core.database.AppDatabaseHelper pdb =
                com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this);
        boolean online = pdb.isShipperOnlineFlag(meId);
        TextView heroTitle = findViewById(R.id.chaoHuyChonChuyenThoi);
        TextView noteDesc = findViewById(R.id.xemTruocQuangDuongThuNhapVaKhoanThuHoBan);

        // Hiển thị CHUYẾN THẬT đang được gán cho shipper này (đọc từ SQLite).
        String me = ShipperTrip.currentShipperName(this);
        if (heroTitle != null) {
            if (!online) {
                heroTitle.setText("Đang tạm nghỉ nhận chuyến");
            } else if (me != null && !me.isEmpty()) {
                String first = me.substring(me.lastIndexOf(' ') + 1);
                heroTitle.setText("Chào " + first + ", chọn chuyến thôi!");
            }
        }
        Order trip = ShipperTrip.active(this);
        if (noteDesc != null) {
            if (trip != null) {
                int cod = "UNPAID".equals(trip.paymentStatus) ? trip.totalPrice : 0;
                // Ngắn gọn: chỉ 2 thông tin cốt lõi để tài xế liếc là hiểu.
                noteDesc.setText(cod > 0
                        ? trip.orderCode + " · Thu hộ " + ShipperTrip.money(cod) + "đ"
                        : trip.orderCode + " · Đã thanh toán");
            } else {
                noteDesc.setText("Chưa có chuyến được gán.");
            }
        }

        // Số liệu thật: thu nhập, số chuyến đã xong, COD đang giữ.
        com.example.myapplication.core.database.AppDatabaseHelper.ShipperStats s =
                ShipperTrip.stats(this);
        setText(R.id.n96000d, ShipperTrip.money(s.earnings) + "đ");
        setText(R.id.n8Chuyen, s.completedTrips + " chuyến");
        setText(R.id.n246000d, ShipperTrip.money(s.codHeld) + "đ");
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Mở app = tín hiệu đang hoạt động (giữ nguyên trạng thái trực tuyến/tạm nghỉ đã chọn).
        com.example.myapplication.core.database.AppDatabaseHelper db =
                com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this);
        int id = com.example.myapplication.core.session.SessionManager.getUserId(this);
        if (db.isShipperOnlineFlag(id)) {
            double[] loc = lastLocation();
            db.setShipperPresence(id, true, loc == null ? null : loc[0], loc == null ? null : loc[1]);
        }
        refreshShipperHome();
    }


    /** Vị trí gần nhất của máy (null nếu chưa cấp quyền hoặc chưa có). */
    private double[] lastLocation() {
        try {
            if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                return null;
            }
            android.location.LocationManager lm = (android.location.LocationManager) getSystemService(LOCATION_SERVICE);
            android.location.Location best = null;
            for (String prov : lm.getProviders(true)) {
                android.location.Location l = lm.getLastKnownLocation(prov);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
            return best == null ? null : new double[]{best.getLatitude(), best.getLongitude()};
        } catch (SecurityException e) {
            return null;
        }
    }

    private static final int REQ_LOCATION = 4021;

    private boolean hasLocationPermission() {
        return checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_LOCATION) return;
        com.example.myapplication.core.database.AppDatabaseHelper db =
                com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this);
        int id = com.example.myapplication.core.session.SessionManager.getUserId(this);
        double[] loc = lastLocation();
        if (loc != null) {
            db.setShipperPresence(id, db.isShipperOnlineFlag(id), loc[0], loc[1]);
            android.widget.Toast.makeText(this, "Đã cập nhật vị trí để nhận chuyến gần bạn", android.widget.Toast.LENGTH_SHORT).show();
        } else if (hasLocationPermission()) {
            android.widget.Toast.makeText(this, "Đã cấp quyền · bật GPS để hệ thống biết vị trí của bạn", android.widget.Toast.LENGTH_LONG).show();
        } else {
            android.widget.Toast.makeText(this, "Chưa có vị trí · bạn vẫn nhận chuyến nhưng có thể không được ưu tiên", android.widget.Toast.LENGTH_LONG).show();
        }
    }
}
