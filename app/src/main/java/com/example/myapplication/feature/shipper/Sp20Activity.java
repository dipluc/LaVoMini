package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * SP20 · Bổ sung hồ sơ đối tác.
 */
public class Sp20Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_supplement_docs);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindActions(this, R.id.guiLaiHoSoDaBoSung);

        TextView retakeLicense = findViewById(R.id.chupLaiGiayPhepLaiXe);
        if (retakeLicense != null) {
            retakeLicense.setOnClickListener(v -> {
                retakeLicense.setText("Đã đính kèm ảnh giấy phép lái xe mới ✓");
                retakeLicense.setTextColor(getColor(R.color.status_success));
                Toast.makeText(this, "Đã tải ảnh giấy phép lái xe rõ nét", Toast.LENGTH_SHORT).show();
            });
        }

        SupportDispatcher.bindTrigger(
                this,
                R.id.lienHeHoTroHoSo,
                "SHIPPER",
                "Hỗ trợ bổ sung hồ sơ Shipper",
                "Nhắn trực tiếp tới Admin phụ trách duyệt hồ sơ đối tác.",
                "Hỗ trợ đối tác",
                ""
        );
    }
}
