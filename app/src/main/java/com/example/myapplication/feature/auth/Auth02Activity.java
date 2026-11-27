package com.example.myapplication.feature.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.security.OtpDispatcher;
import com.example.myapplication.core.support.SupportDispatcher;

import java.util.Locale;

/**
 * AUTH02 · Xác thực OTP thật (6 chữ số, thời hạn 120 giây).
 */
public class Auth02Activity extends AppCompatActivity {

    private String target;
    private String channel;
    private String purpose;
    private int userId;

    private CountDownTimer expiryTimer;
    private CountDownTimer resendTimer;
    private boolean canResend = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_otp_verify);

        Flow.bindCommon(this);

        target = getIntent().getStringExtra("target");
        channel = getIntent().getStringExtra("channel");
        purpose = getIntent().getStringExtra("purpose");
        userId = getIntent().getIntExtra("user_id", -1);

        if (target == null || target.trim().isEmpty()) {
            User fallback = AppDatabaseHelper.getInstance(this).getUserByRole("CUSTOMER");
            if (fallback != null) {
                target = fallback.phone;
                userId = fallback.id;
            } else {
                target = "";
            }
        }
        if (channel == null) channel = target.contains("@") ? "EMAIL" : "PHONE";
        if (purpose == null) purpose = "LOGIN";

        boolean emailSent = getIntent().getBooleanExtra("email_sent", false);
        String statusMessage = getIntent().getStringExtra("status_message");

        TextView tvTarget = findViewById(R.id.tvOtpTarget);
        if (tvTarget != null) {
            if ("EMAIL".equalsIgnoreCase(channel) && !emailSent) {
                String fallbackNote = (statusMessage != null && !statusMessage.isEmpty())
                        ? statusMessage
                        : "Chưa cấu hình Gmail SMTP nên chưa gửi ra mail thật.";
                tvTarget.setText(fallbackNote + " Kéo thanh thông báo Android xuống (hoặc mục Thông báo trong app) để lấy mã 6 số cho " + target + ".");
            } else {
                tvTarget.setText("Nhập mã gồm 6 chữ số đã gửi tới " + target);
            }
        }

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        View changeTarget = findViewById(R.id.doiSoDienThoai);
        if (changeTarget != null) {
            changeTarget.setOnClickListener(v -> finish());
        }

        View btnVerify = findViewById(R.id.xacThuc);
        if (btnVerify != null) {
            btnVerify.setOnClickListener(v -> verifyEnteredCode());
        }

        TextView tvResend = findViewById(R.id.tvResendTimer);
        if (tvResend != null) {
            tvResend.setOnClickListener(v -> {
                if (!canResend) return;
                OtpDispatcher.sendOtp(this, target, channel, purpose, userId, res -> {
                    Toast.makeText(this, res.statusMessage, Toast.LENGTH_SHORT).show();
                    startTimers();
                });
            });
        }

        SupportDispatcher.bindTrigger(
                this,
                R.id.canHoTroLienHeGiathub,
                "AUTH",
                "Hỗ trợ đăng nhập & OTP",
                "Gửi vấn đề nhận mã OTP hoặc đăng nhập tới Admin Lavo Mini.",
                "Tài khoản",
                ""
        );

        startTimers();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelTimers();
    }

    private void cancelTimers() {
        if (expiryTimer != null) {
            expiryTimer.cancel();
            expiryTimer = null;
        }
        if (resendTimer != null) {
            resendTimer.cancel();
            resendTimer = null;
        }
    }

    private void startTimers() {
        cancelTimers();
        canResend = false;

        TextView tvNote = findViewById(R.id.luuY);
        expiryTimer = new CountDownTimer(OtpDispatcher.DEFAULT_TTL_SECONDS * 1000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                long sec = millisUntilFinished / 1000L;
                if (tvNote != null) {
                    tvNote.setText(String.format(Locale.US,
                            "Mã có hiệu lực trong %02d:%02d. Không chia sẻ mã với bất kỳ ai.",
                            sec / 60, sec % 60));
                }
            }

            @Override
            public void onFinish() {
                if (tvNote != null) {
                    tvNote.setText("Mã OTP đã hết hạn. Vui lòng yêu cầu gửi lại mã mới.");
                }
            }
        }.start();

        TextView tvResend = findViewById(R.id.tvResendTimer);
        resendTimer = new CountDownTimer(45000L, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (tvResend != null) {
                    tvResend.setText(String.format(Locale.US, "Gửi lại mã sau 00:%02d",
                            millisUntilFinished / 1000L));
                    tvResend.setTextColor(getColor(R.color.text_tertiary));
                }
            }

            @Override
            public void onFinish() {
                canResend = true;
                if (tvResend != null) {
                    tvResend.setText("Chưa nhận được? Gửi lại mã mới");
                    tvResend.setTextColor(getColor(R.color.brand_800));
                }
            }
        }.start();
    }

    private void verifyEnteredCode() {
        EditText etOtp = findViewById(R.id.maOtp);
        String code = etOtp != null ? etOtp.getText().toString().trim() : "";
        if (code.length() != 6) {
            if (etOtp != null) {
                etOtp.setError("Nhập đủ 6 chữ số OTP");
                etOtp.requestFocus();
            }
            return;
        }

        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int status = db.verifyOtp(target, purpose, code);
        if (status == AppDatabaseHelper.OTP_EXPIRED) {
            Intent expired = new Intent(this, Auth06Activity.class);
            expired.putExtra("target", target);
            expired.putExtra("channel", channel);
            expired.putExtra("purpose", purpose);
            expired.putExtra("user_id", userId);
            expired.putExtra("expired_code", code);
            startActivity(expired);
            finish();
            return;
        }
        if (status != AppDatabaseHelper.OTP_VALID) {
            if (etOtp != null) {
                etOtp.setError("Mã OTP không chính xác");
                etOtp.requestFocus();
            }
            Toast.makeText(this, "Mã OTP không đúng hoặc đã hết hiệu lực.", Toast.LENGTH_SHORT).show();
            return;
        }

        if ("RESET_PASSWORD".equalsIgnoreCase(purpose)) {
            Intent reset = new Intent(this, Auth05Activity.class);
            reset.putExtra("target", target);
            reset.putExtra("user_id", userId);
            reset.putExtra("verified_otp", true);
            reset.putExtra("otp_code", code);
            startActivity(reset);
            finish();
            return;
        }

        User user = userId > 0 ? db.getUser(userId) : db.getUserByLoginIdentifier(target);
        Toast.makeText(this, "Xác thực OTP thành công!", Toast.LENGTH_SHORT).show();
        Auth01Activity.completeSignIn(this, user, "CUSTOMER");
        finish();
    }
}
