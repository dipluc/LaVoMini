package com.example.myapplication.feature.shop;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SHOP11 · Theo dõi duyệt cửa hàng.
 */
public class Shop11Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_approval_tracking);
        if (!Flow.requireRole(this, "SHOP", "ADMIN")) return;

        Flow.bindActions(this, R.id.guiLaiHoSoCuaHang);

        TextView reuploadBtn = findViewById(R.id.taiLaiGiayToKinhDoanh);
        if (reuploadBtn != null) {
            reuploadBtn.setOnClickListener(v -> {
                reuploadBtn.setText("Đã tải lại giấy tờ kinh doanh mới ✓");
                reuploadBtn.setTextColor(getColor(R.color.status_success));
                Toast.makeText(this, "Đã đính kèm bản chụp giấy tờ kinh doanh rõ nét", Toast.LENGTH_SHORT).show();
            });
        }

        SupportDispatcher.bindTrigger(
                this,
                R.id.lienHeBoPhanDoiTac,
                "SHOP",
                "Liên hệ bộ phận đối tác (Admin)",
                "Gửi thắc mắc hoặc bổ sung hồ sơ mở cửa hàng tới Admin Lavo Mini.",
                "Hỗ trợ đối tác",
                ""
        );
    }
}
