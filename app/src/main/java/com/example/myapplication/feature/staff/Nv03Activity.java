package com.example.myapplication.feature.staff;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.ShopTask;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * NV03 · Cập nhật tiến trình.
 */
public class Nv03Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_washing_progress);
        if (!Flow.requireRole(this, "STAFF", "SHOP", "ADMIN")) return;

        Flow.bindActions(this, R.id.chuyenSangSayUi); // bước con trong "Đang giặt", không đổi trạng thái
        SupportDispatcher.bindTrigger(
                this,
                R.id.baoChamTienDoChoChuShop,
                "STAFF",
                "Báo chậm tiến độ giặt",
                "Gửi thông báo chậm tiến độ xử lý đơn tới Chủ shop & Admin điều phối.",
                "Sự cố cửa hàng",
                "GH-2311-0042"
        );
    }
}
