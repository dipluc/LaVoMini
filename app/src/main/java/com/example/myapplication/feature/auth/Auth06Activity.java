package com.example.myapplication.feature.auth;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * OTP hết hạn.
 *
 * <p>Generated from the Figma frame 5:3493.
 */
public class Auth06Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_otp_expired);

        Flow.bindActions(this, R.id.guiMaXacThucMoi);
        Flow.bindBack(this, R.id.quayLaiDangNhap);
    }
}
