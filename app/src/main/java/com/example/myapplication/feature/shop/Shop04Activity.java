package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopTask;
import com.example.myapplication.core.ui.XanhModalSheet;

/**
 * SHOP04 · Chi tiết đơn mới.
 */
public class Shop04Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_new_order_detail);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        ShopTask.bindConfirm(this, R.id.xacNhanNhanDon, "RUNNING", "Shop đã nhận đơn · chờ kiểm đếm");

        View rejectBtn = findViewById(R.id.tuChoiDon);
        if (rejectBtn != null) {
            rejectBtn.setOnClickListener(v -> XanhModalSheet.showConfirm(
                    this,
                    R.drawable.ic_warning_triangle_amber,
                    true,
                    "Từ chối đơn hàng này?",
                    "Đơn GH-2311-0049 sẽ được chuyển lại hệ thống để tìm cửa hàng khác phù hợp.",
                    "Xác nhận từ chối",
                    () -> {
                        Toast.makeText(this, "Đã từ chối đơn GH-2311-0049", Toast.LENGTH_SHORT).show();
                        Flow.navigateBack(this);
                    },
                    "Quay lại"
            ));
        }
    }
}
