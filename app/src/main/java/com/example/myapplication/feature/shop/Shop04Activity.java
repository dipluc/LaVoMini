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

        ShopTask.bindStep(this, R.id.xacNhanNhanDon, com.example.myapplication.core.database.OrderFlow.ACCEPTED);

        View rejectBtn = findViewById(R.id.tuChoiDon);
        if (rejectBtn != null) {
            rejectBtn.setOnClickListener(v -> {
                com.example.myapplication.core.database.AppDatabaseHelper db =
                        com.example.myapplication.core.database.AppDatabaseHelper.getInstance(this);
                com.example.myapplication.core.database.Shop shop = db.getShopOfOwner(
                        com.example.myapplication.core.session.SessionManager.getUserId(this));
                com.example.myapplication.core.database.Order o = db.findOrderForStep(
                        com.example.myapplication.core.database.OrderFlow.ACCEPTED, shop != null ? shop.id : 0, null);
                if (o == null || !com.example.myapplication.core.database.OrderFlow.NEW.equals(o.stage)) {
                    Toast.makeText(this, "Không có đơn mới cần xác nhận", Toast.LENGTH_SHORT).show();
                    return;
                }
                XanhModalSheet.showConfirm(this, R.drawable.ic_warning_triangle_amber, true,
                        "Từ chối đơn " + o.orderCode + "?", "Khách sẽ được báo để đặt tiệm khác.",
                        "Xác nhận từ chối", () -> {
                            com.example.myapplication.core.database.AppDatabaseHelper.AdvanceResult r =
                                    db.advanceOrder(o.id, com.example.myapplication.core.database.OrderFlow.REJECTED, "SHOP");
                            Toast.makeText(this, r.ok ? "Đã từ chối " + o.orderCode : r.message, Toast.LENGTH_SHORT).show();
                            if (r.ok) Flow.navigateBack(this);
                        }, "Quay lại");
            });
        }
    }
}
