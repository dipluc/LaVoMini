package com.example.myapplication.feature.customer;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;

/**
 * KH28 · Kết quả khiếu nại.
 */
public class Kh28Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_complaint_result);

        Flow.bindActions(this, R.id.xacNhanDaXemKetQua);
        SupportDispatcher.bindTrigger(
                this,
                R.id.deNghiXemXetLai,
                "CUSTOMER",
                "Đề nghị Admin xem xét lại kết quả",
                "Gửi lý do và bằng chứng bổ sung trực tiếp tới Admin.",
                "Khiếu nại",
                ""
        );
    }
}
