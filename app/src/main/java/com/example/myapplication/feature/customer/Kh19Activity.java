package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.ui.XanhModalSheet;

/**
 * Chờ đối tác nhận chuyến.
 *
 * <p>Generated from the Figma frame 5:3559.
 */
public class Kh19Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_waiting_partner);

        Flow.bindActions(this, R.id.tiepTucChoDoiTac);
        android.view.View cancelPolicy = findViewById(R.id.xemChinhSachHuy);
        if (cancelPolicy != null) {
            cancelPolicy.setOnClickListener(v -> XanhModalSheet.showInfo(
                    this,
                    R.drawable.ic_info_circle_blue,
                    "Chính sách hủy đơn",
                    "• Miễn phí hủy đơn trước khi shipper tới điểm lấy đồ.\n"
                            + "• Nếu shipper đang trên đường lấy, bạn có thể đổi khung giờ hoặc chuyển sang tự mang tới shop.",
                    "Đã hiểu",
                    null,
                    "Hủy đơn này",
                    () -> Flow.openScreen(this, "KH16")
            ));
        }
    }
}
