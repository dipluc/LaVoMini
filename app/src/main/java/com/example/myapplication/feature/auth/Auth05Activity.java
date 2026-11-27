package com.example.myapplication.feature.auth;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;

/**
 * Mật khẩu mới.
 *
 * <p>Generated from the Figma frame 5:90.
 */
public class Auth05Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_reset_password);

        Flow.bindActions(this, R.id.luuMatKhauMoi);
        Flow.bindBack(this, R.id.quayLaiDangNhap);
    }
}
