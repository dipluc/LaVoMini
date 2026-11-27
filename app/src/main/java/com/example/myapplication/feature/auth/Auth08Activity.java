package com.example.myapplication.feature.auth;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.Collections;

/**
 * AUTH08 · Tài khoản tạm khóa.
 */
public class Auth08Activity extends AppCompatActivity {

    private String attachedNote = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_account_locked);

        Flow.bindCommon(this);

        TextView tvNote = findViewById(R.id.oNhapThongTinBoSungChoHoTro);
        View noteBox = findViewById(R.id.thongTinBoSungChoHoTro);
        if (noteBox != null && tvNote != null) {
            noteBox.setOnClickListener(v -> XanhModalSheet.showForm(
                    this,
                    R.drawable.ic_support_3d,
                    "Thông tin bổ sung cho Admin",
                    "Nhập giải trình để Admin xem xét mở khóa tài khoản KH-0028.",
                    Collections.singletonList(new XanhModalSheet.FormField(
                            "Nội dung giải trình",
                            "Nhập nội dung bạn muốn Admin kiểm tra...",
                            attachedNote,
                            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                            4)),
                    "Lưu nội dung",
                    (values, inputs) -> {
                        if (values.get(0).isEmpty()) {
                            inputs.get(0).setError("Vui lòng nhập nội dung");
                            return false;
                        }
                        attachedNote = values.get(0);
                        tvNote.setText(attachedNote);
                        return true;
                    },
                    null, null
            ));
        }

        View attachDoc = findViewById(R.id.dinhKemTaiLieuNeuDuocYeuCau);
        if (attachDoc instanceof TextView) {
            attachDoc.setOnClickListener(v -> {
                ((TextView) attachDoc).setText("✓ Đã đính kèm tài liệu xác minh");
                Toast.makeText(this, "Đã đính kèm tài liệu xác minh", Toast.LENGTH_SHORT).show();
            });
        }

        View btnSubmit = findViewById(R.id.lienHeHoTroXacMinh);
        if (btnSubmit != null) {
            btnSubmit.setOnClickListener(v -> {
                if (attachedNote.trim().isEmpty()) {
                    SupportDispatcher.showComposer(
                            this,
                            "AUTH",
                            "Gửi yêu cầu xác minh tới Admin",
                            "Tài khoản KH-0028 sẽ được Admin kiểm tra theo chính sách.",
                            "Tài khoản",
                            "KH-0028",
                            "",
                            null
                    );
                } else {
                    SupportDispatcher.submitDirect(
                            this,
                            "AUTH",
                            "KH-0028",
                            "Tài khoản",
                            "Yêu cầu xác minh mở khóa KH-0028",
                            attachedNote
                    );
                    Toast.makeText(this, "Đã chuyển yêu cầu xác minh tới Admin!", Toast.LENGTH_LONG).show();
                }
            });
        }

        View logout = findViewById(R.id.dangXuat);
        if (logout != null) {
            logout.setOnClickListener(v -> Flow.logout(this));
        }
    }
}
