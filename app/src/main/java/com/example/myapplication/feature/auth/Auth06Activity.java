package com.example.myapplication.feature.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.security.OtpDispatcher;

/**
 * AUTH06 · OTP hết hạn.
 */
public class Auth06Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_otp_expired);

        Flow.bindCommon(this);
        Flow.bindBack(this, R.id.quayLaiDangNhap);

        String target = getIntent().getStringExtra("target");
        String channel = getIntent().getStringExtra("channel");
        String purpose = getIntent().getStringExtra("purpose");
        int userId = getIntent().getIntExtra("user_id", -1);
        String expiredCode = getIntent().getStringExtra("expired_code");

        if (target == null) target = "";
        if (channel == null) channel = target.contains("@") ? "EMAIL" : "PHONE";
        if (purpose == null) purpose = "LOGIN";

        TextView tvDesc = findViewById(R.id.maGuiToi84904567KhongConHieuLuc);
        if (tvDesc != null && !target.isEmpty()) {
            tvDesc.setText("Mã gửi tới " + target + " không còn hiệu lực.");
        }
        TextView tvPhone = findViewById(R.id.n84904567);
        if (tvPhone != null && !target.isEmpty()) {
            tvPhone.setText(target);
        }
        TextView tvCode = findViewById(R.id.n284519);
        if (tvCode != null && expiredCode != null && !expiredCode.isEmpty()) {
            tvCode.setText(expiredCode);
        }

        View btnChange = findViewById(R.id.doiSoDienThoai);
        if (btnChange != null) {
            btnChange.setOnClickListener(v -> finish());
        }

        final String fTarget = target;
        final String fChannel = channel;
        final String fPurpose = purpose;
        View btnResend = findViewById(R.id.guiMaXacThucMoi);
        if (btnResend != null) {
            btnResend.setOnClickListener(v -> {
                if (fTarget.isEmpty()) {
                    Flow.openScreen(this, "AUTH01");
                    finish();
                    return;
                }
                OtpDispatcher.sendOtp(this, fTarget, fChannel, fPurpose, userId, res -> {
                    Toast.makeText(this, res.statusMessage, Toast.LENGTH_SHORT).show();
                    Intent i = new Intent(this, Auth02Activity.class);
                    i.putExtra("target", fTarget);
                    i.putExtra("channel", fChannel);
                    i.putExtra("purpose", fPurpose);
                    i.putExtra("user_id", userId);
                    startActivity(i);
                    finish();
                });
            });
        }
    }
}
