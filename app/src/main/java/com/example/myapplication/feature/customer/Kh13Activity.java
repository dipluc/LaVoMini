package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.support.SupportDispatcher;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * KH13 · Chỉnh sửa hồ sơ.
 * Kết nối trực tiếp SQLite & SessionManager để nạp và lưu thông tin người dùng.
 */
public class Kh13Activity extends AppCompatActivity {

    private int activeUserId;
    private EditText etName;
    private EditText etPhone;
    private EditText etEmail;
    private TextView tvGender;
    private TextView tvDob;
    private TextView tvLanguage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_edit_profile);

        View backBtn = findViewById(R.id.back);
        if (backBtn != null) {
            backBtn.setOnClickListener(v -> Flow.navigateBack(this));
        }

        etName = findViewById(R.id.oNhapHoVaTen);
        etPhone = findViewById(R.id.oNhapSoDienThoai);
        etEmail = findViewById(R.id.oNhapEmail);
        tvGender = findViewById(R.id.oNhapGioiTinh);
        tvDob = findViewById(R.id.oNhapNgaySinh);
        tvLanguage = findViewById(R.id.oNhapNgonNgu);

        loadUserProfile();
        setupPickers();
        setupActions();
    }

    private void loadUserProfile() {
        activeUserId = SessionManager.ensureCustomerSession(this);
        User user = AppDatabaseHelper.getInstance(this).getUser(activeUserId);
        if (user != null) {
            if (etName != null) etName.setText(user.name);
            if (etPhone != null) etPhone.setText(user.phone);
            if (etEmail != null) etEmail.setText(user.email);
        }
        if (tvGender != null) tvGender.setText(SessionManager.getGender(this, activeUserId));
        if (tvDob != null) tvDob.setText(SessionManager.getDob(this, activeUserId));
        if (tvLanguage != null) tvLanguage.setText(SessionManager.getLanguage(this, activeUserId));
    }

    private void setupPickers() {
        View genderBox = findViewById(R.id.gioiTinh);
        if (genderBox != null && tvGender != null) {
            String[] genders = {"Nữ", "Nam", "Khác"};
            List<XanhModalSheet.OptionItem> items = Arrays.asList(
                    new XanhModalSheet.OptionItem(R.drawable.ic_person_heart_outline, "Nữ", null),
                    new XanhModalSheet.OptionItem(R.drawable.ic_people_three_outline, "Nam", null),
                    new XanhModalSheet.OptionItem(R.drawable.ic_info_circle_blue, "Khác", null)
            );
            genderBox.setOnClickListener(v -> {
                String current = tvGender.getText().toString().trim();
                int selected = 0;
                for (int i = 0; i < genders.length; i++) {
                    if (genders[i].equals(current)) {
                        selected = i;
                        break;
                    }
                }
                XanhModalSheet.showOptions(
                        this,
                        R.drawable.ic_person_heart_outline,
                        "Chọn giới tính",
                        null,
                        items,
                        selected,
                        idx -> tvGender.setText(genders[idx])
                );
            });
        }

        View dobBox = findViewById(R.id.ngaySinh);
        if (dobBox != null && tvDob != null) {
            dobBox.setOnClickListener(v -> {
                int y = 2003, m = 7, d = 12;
                String current = tvDob.getText().toString().replace(" ", "");
                String[] parts = current.split("/");
                if (parts.length == 3) {
                    try {
                        d = Integer.parseInt(parts[0]);
                        m = Math.max(0, Integer.parseInt(parts[1]) - 1);
                        y = Integer.parseInt(parts[2]);
                    } catch (NumberFormatException ignored) {}
                }
                XanhModalSheet.showDatePicker(
                        this,
                        R.drawable.ic_calendar_filled_gray,
                        "Chọn ngày sinh",
                        y,
                        m,
                        d,
                        (year, month, dayOfMonth) -> {
                            String formatted = String.format(Locale.US, "%02d / %02d / %04d", dayOfMonth, month + 1, year);
                            tvDob.setText(formatted);
                        }
                );
            });
        }

        View langBox = findViewById(R.id.ngonNgu);
        if (langBox != null && tvLanguage != null) {
            String[] langs = {"Tiếng Việt", "English"};
            List<XanhModalSheet.OptionItem> items = Arrays.asList(
                    new XanhModalSheet.OptionItem(R.drawable.ic_chat_bubble_filled_gray, "Tiếng Việt", "Ngôn ngữ mặc định"),
                    new XanhModalSheet.OptionItem(R.drawable.ic_chat_bubble_filled_gray, "English", "English interface")
            );
            langBox.setOnClickListener(v -> {
                String current = tvLanguage.getText().toString().trim();
                int selected = "English".equalsIgnoreCase(current) ? 1 : 0;
                XanhModalSheet.showOptions(
                        this,
                        R.drawable.ic_chat_bubble_filled_gray,
                        "Chọn ngôn ngữ hiển thị",
                        null,
                        items,
                        selected,
                        idx -> tvLanguage.setText(langs[idx])
                );
            });
        }
    }

    private void setupActions() {
        View btnVerifyEmail = findViewById(R.id.xacThucThayDoiEmail);
        if (btnVerifyEmail != null) {
            btnVerifyEmail.setOnClickListener(v -> {
                if (etEmail != null) {
                    etEmail.requestFocus();
                    Toast.makeText(this, "Nhập email mới rồi bấm Lưu thay đổi để cập nhật", Toast.LENGTH_SHORT).show();
                }
            });
        }

        View btnDeleteAccount = findViewById(R.id.yeuCauXoaTaiKhoan);
        if (btnDeleteAccount != null) {
            btnDeleteAccount.setOnClickListener(v -> XanhModalSheet.showConfirm(
                    this,
                    R.drawable.ic_warning_triangle_amber,
                    true,
                    "Yêu cầu xóa tài khoản",
                    "Bạn có chắc muốn gửi yêu cầu xóa tài khoản? Yêu cầu sẽ được chuyển tới Admin để xác minh và xử lý theo chính sách bảo mật.",
                    "Gửi yêu cầu",
                    () -> {
                        SupportDispatcher.submitDirect(
                                this,
                                "CUSTOMER",
                                "",
                                "Tài khoản",
                                "Yêu cầu xóa tài khoản",
                                "Khách hàng gửi yêu cầu xóa tài khoản từ mục Chỉnh sửa hồ sơ."
                        );
                        Toast.makeText(this, "Đã chuyển yêu cầu tài khoản tới Admin!", Toast.LENGTH_LONG).show();
                    },
                    "Hủy"
            ));
        }

        View btnPrivacy = findViewById(R.id.quanLyQuyenRiengTu);
        if (btnPrivacy != null) {
            btnPrivacy.setOnClickListener(v -> XanhModalSheet.showInfo(
                    this,
                    R.drawable.ic_shield_check_outline_gray,
                    "Quản lý quyền riêng tư",
                    "Thông tin cá nhân của bạn được mã hóa và chỉ sử dụng cho mục đích xác thực tài khoản và giao nhận đơn giặt.",
                    "Đã hiểu",
                    null
            ));
        }

        View btnSave = findViewById(R.id.luuThayDoi);
        if (btnSave != null) {
            btnSave.setOnClickListener(v -> saveProfile());
        }
    }

    private void saveProfile() {
        String name = etName != null ? etName.getText().toString().trim() : "";
        String phone = etPhone != null ? etPhone.getText().toString().trim() : "";
        String email = etEmail != null ? etEmail.getText().toString().trim() : "";
        String gender = tvGender != null ? tvGender.getText().toString().trim() : "Nữ";
        String dob = tvDob != null ? tvDob.getText().toString().trim() : "12 / 08 / 2003";
        String lang = tvLanguage != null ? tvLanguage.getText().toString().trim() : "Tiếng Việt";

        if (name.isEmpty()) {
            if (etName != null) etName.setError("Vui lòng nhập họ và tên");
            return;
        }
        if (phone.isEmpty()) {
            if (etPhone != null) etPhone.setError("Vui lòng nhập số điện thoại");
            return;
        }

        AppDatabaseHelper.getInstance(this).updateUserProfile(activeUserId, name, phone, email);
        SessionManager.setProfileExtra(this, activeUserId, gender, dob, lang);

        Toast.makeText(this, "Đã lưu thay đổi hồ sơ", Toast.LENGTH_SHORT).show();
        finish();
    }
}
