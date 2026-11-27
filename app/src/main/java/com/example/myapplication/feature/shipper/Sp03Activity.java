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
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.trucTuyen, R.id.tamNghi},
                new int[]{R.id.trucTuyen2, R.id.tamNghi2},
                0,
                idx -> {
                    if (heroTitle != null) {
                        heroTitle.setText(idx == 0
                                ? "Chào Huy, chọn chuyến thôi!"
                                : "Đang tạm nghỉ nhận chuyến");
                    }
                    if (idx == 1) {
                        Flow.openScreen(this, "SP21");
                    }
                }
        );

        TextView noteDesc = findViewById(R.id.xemTruocQuangDuongThuNhapVaKhoanThuHoBan);
        Flow.bindSegmentedBar(
                this,
                new int[]{R.id.layDo5, R.id.giaoTra3},
                new int[]{R.id.layDo52, R.id.giaoTra32},
                0,
                idx -> {
                    if (noteDesc != null) {
                        noteDesc.setText(idx == 0
                                ? "5 chuyến lấy đồ đang mở gần bạn · thu nhập từ 12.000đ/chuyến."
                                : "3 chuyến giao trả đồ sạch · vui lòng kiểm tra khoản COD trước khi nhận.");
                    }
                }
        );

        Flow.bindScreen(this, R.id.codDangGiu, "SP18");

        // Hiển thị CHUYẾN THẬT đang được gán cho shipper này (đọc từ SQLite).
        String me = ShipperTrip.currentShipperName(this);
        if (heroTitle != null && me != null && !me.isEmpty()) {
            String first = me.substring(me.lastIndexOf(' ') + 1);
            heroTitle.setText("Chào " + first + ", chọn chuyến thôi!");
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
        // Bỏ số "5/3" giả — chỉ còn nhãn gọn để chọn loại chuyến.
        setText(R.id.layDo52, "Lấy đồ");
        setText(R.id.giaoTra32, "Giao trả");
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null) tv.setText(value);
    }
}
