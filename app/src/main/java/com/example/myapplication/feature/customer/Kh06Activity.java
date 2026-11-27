package com.example.myapplication.feature.customer;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.Arrays;
import java.util.List;

/**
 * KH06 · Địa chỉ của tôi.
 * Hiển thị địa chỉ Nhà (đồng bộ SQLite) và Công ty, cho phép đặt mặc định, sửa, xóa hoặc thêm địa chỉ mới.
 */
public class Kh06Activity extends AppCompatActivity {

    private static final String PREF_ADDRESSES = "giathub_addresses";
    private static final String DEFAULT_HOME_ADDR = "";
    private static final String DEFAULT_WORK_ADDR = "";

    private int activeUserId;
    private String contactSummary = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_address_book);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        View addBtn = findViewById(R.id.themDiaChiMoi);
        if (addBtn != null) {
            addBtn.setOnClickListener(v -> Flow.openScreen(this, "KH07"));
        }

        bindAddressActions();
        renderAddresses();
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderAddresses();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREF_ADDRESSES, MODE_PRIVATE);
    }

    private void renderAddresses() {
        activeUserId = SessionManager.ensureCustomerSession(this);
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        User user = db.getUser(activeUserId);

        String homeAddr = DEFAULT_HOME_ADDR;
        if (user != null) {
            contactSummary = user.name + " · " + user.phone;
            if (user.defaultAddress != null && !user.defaultAddress.trim().isEmpty()) {
                homeAddr = user.defaultAddress.trim();
            }
        }

        SharedPreferences p = prefs();
        String workAddr = p.getString("work_addr_" + activeUserId, DEFAULT_WORK_ADDR);
        String fallbackHome = homeAddr.equalsIgnoreCase(workAddr) ? DEFAULT_HOME_ADDR : homeAddr;
        String savedHome = p.getString("home_addr_" + activeUserId, fallbackHome);
        String homeNote = p.getString("home_note_" + activeUserId, "Không có ghi chú");
        String workNote = p.getString("work_note_" + activeUserId, "Không có ghi chú");
        boolean workDeleted = p.getBoolean("work_deleted_" + activeUserId, false);
        String customLabel = p.getString("custom_label_" + activeUserId, "");
        String customAddr = p.getString("custom_addr_" + activeUserId, "");
        String customNote = p.getString("custom_note_" + activeUserId, "Không có ghi chú");
        boolean customDeleted = p.getBoolean("custom_deleted_" + activeUserId, true) || customAddr.trim().isEmpty();
        String defaultKey = p.getString("default_key_" + activeUserId, "HOME");
        if (workDeleted && "WORK".equals(defaultKey)) {
            defaultKey = "HOME";
            p.edit().putString("default_key_" + activeUserId, "HOME").apply();
        }
        if (customDeleted && "CUSTOM".equals(defaultKey)) {
            defaultKey = "HOME";
            p.edit().putString("default_key_" + activeUserId, "HOME").apply();
        }

        TextView tvHomeAddr = findViewById(R.id.tvHomeAddress);
        TextView tvHomeContact = findViewById(R.id.tvHomeContact);
        TextView badgeHome = findViewById(R.id.macDinh);
        View btnSetDefaultHome = findViewById(R.id.btnSetDefaultHome);

        View homeCard = findViewById(R.id.nhaDiaChiMacDinh);
        if (homeCard != null) homeCard.setVisibility(savedHome.trim().isEmpty() ? View.GONE : View.VISIBLE);
        if (tvHomeAddr != null) tvHomeAddr.setText(savedHome);
        if (tvHomeContact != null) tvHomeContact.setText(contactSummary + " · " + homeNote);

        boolean homeIsDefault = "HOME".equals(defaultKey) || (!"WORK".equals(defaultKey) && !"CUSTOM".equals(defaultKey));
        if (badgeHome != null) badgeHome.setVisibility(homeIsDefault ? View.VISIBLE : View.GONE);
        if (btnSetDefaultHome != null) btnSetDefaultHome.setVisibility(homeIsDefault ? View.GONE : View.VISIBLE);

        View workCard = findViewById(R.id.congTy);
        View btnRestoreWork = findViewById(R.id.btnRestoreWork);
        if (workCard != null) workCard.setVisibility(workDeleted || workAddr.trim().isEmpty() ? View.GONE : View.VISIBLE);
        if (btnRestoreWork != null) btnRestoreWork.setVisibility(workDeleted && !workAddr.trim().isEmpty() ? View.VISIBLE : View.GONE);

        TextView tvWorkAddr = findViewById(R.id.tvWorkAddress);
        TextView tvWorkContact = findViewById(R.id.tvWorkContact);
        TextView badgeWork = findViewById(R.id.tvWorkDefaultBadge);
        View btnSetDefaultWork = findViewById(R.id.datLamMacDinhSuaXoa);

        if (tvWorkAddr != null) tvWorkAddr.setText(workAddr);
        if (tvWorkContact != null) tvWorkContact.setText(contactSummary + " · " + workNote);

        boolean workIsDefault = "WORK".equals(defaultKey) && !workDeleted;
        if (badgeWork != null) badgeWork.setVisibility(workIsDefault ? View.VISIBLE : View.GONE);
        if (btnSetDefaultWork != null) btnSetDefaultWork.setVisibility(workIsDefault ? View.GONE : View.VISIBLE);

        View customCard = findViewById(R.id.diaChiKhac);
        if (customCard != null) customCard.setVisibility(customDeleted ? View.GONE : View.VISIBLE);
        TextView tvCustomLabel = findViewById(R.id.tvCustomLabel);
        TextView tvCustomAddr = findViewById(R.id.tvCustomAddress);
        TextView tvCustomContact = findViewById(R.id.tvCustomContact);
        TextView badgeCustom = findViewById(R.id.tvCustomDefaultBadge);
        View btnSetDefaultCustom = findViewById(R.id.btnSetDefaultCustom);

        if (tvCustomLabel != null) tvCustomLabel.setText(customLabel.isEmpty() ? "Địa chỉ khác" : customLabel);
        if (tvCustomAddr != null) tvCustomAddr.setText(customAddr);
        if (tvCustomContact != null) tvCustomContact.setText(contactSummary + " · " + customNote);

        boolean customIsDefault = "CUSTOM".equals(defaultKey) && !customDeleted;
        if (badgeCustom != null) badgeCustom.setVisibility(customIsDefault ? View.VISIBLE : View.GONE);
        if (btnSetDefaultCustom != null) btnSetDefaultCustom.setVisibility(customIsDefault ? View.GONE : View.VISIBLE);
    }

    private void bindAddressActions() {
        View editHome = findViewById(R.id.suaDiaChiNha);
        if (editHome != null) {
            editHome.setOnClickListener(v -> showEditDialog(true));
        }

        View setDefaultHome = findViewById(R.id.btnSetDefaultHome);
        if (setDefaultHome != null) {
            setDefaultHome.setOnClickListener(v -> setDefaultAddress("HOME"));
        }

        View setDefaultWork = findViewById(R.id.datLamMacDinhSuaXoa);
        if (setDefaultWork != null) {
            setDefaultWork.setOnClickListener(v -> setDefaultAddress("WORK"));
        }

        View editWork = findViewById(R.id.btnEditWork);
        if (editWork != null) {
            editWork.setOnClickListener(v -> showEditDialog(false));
        }

        View deleteWork = findViewById(R.id.btnDeleteWork);
        if (deleteWork != null) {
            deleteWork.setOnClickListener(v -> XanhModalSheet.showConfirm(
                    this,
                    R.drawable.ic_trash_outline_red,
                    true,
                    "Xóa địa chỉ Công ty",
                    "Bạn có chắc muốn xóa địa chỉ Công ty khỏi danh sách địa chỉ đã lưu?",
                    "Xóa địa chỉ",
                    () -> {
                        prefs().edit().putBoolean("work_deleted_" + activeUserId, true).apply();
                        renderAddresses();
                        Toast.makeText(this, "Đã xóa địa chỉ Công ty", Toast.LENGTH_SHORT).show();
                    },
                    "Hủy"
            ));
        }

        View restoreWork = findViewById(R.id.btnRestoreWork);
        if (restoreWork != null) {
            restoreWork.setOnClickListener(v -> {
                prefs().edit().putBoolean("work_deleted_" + activeUserId, false).apply();
                renderAddresses();
                Toast.makeText(this, "Đã khôi phục địa chỉ Công ty", Toast.LENGTH_SHORT).show();
            });
        }

        View setDefaultCustom = findViewById(R.id.btnSetDefaultCustom);
        if (setDefaultCustom != null) {
            setDefaultCustom.setOnClickListener(v -> setDefaultAddress("CUSTOM"));
        }

        View editCustom = findViewById(R.id.btnEditCustom);
        if (editCustom != null) {
            editCustom.setOnClickListener(v -> {
                android.content.Intent i = new android.content.Intent(this, Kh07Activity.class);
                i.putExtra("address_slot", "CUSTOM");
                startActivity(i);
            });
        }

        View deleteCustom = findViewById(R.id.btnDeleteCustom);
        if (deleteCustom != null) {
            deleteCustom.setOnClickListener(v -> XanhModalSheet.showConfirm(
                    this,
                    R.drawable.ic_trash_outline_red,
                    true,
                    "Xóa địa chỉ này",
                    "Bạn có chắc muốn xóa địa chỉ này khỏi danh sách đã lưu?",
                    "Xóa địa chỉ",
                    () -> {
                        prefs().edit().putBoolean("custom_deleted_" + activeUserId, true).apply();
                        renderAddresses();
                        Toast.makeText(this, "Đã xóa địa chỉ", Toast.LENGTH_SHORT).show();
                    },
                    "Hủy"
            ));
        }
    }

    private void setDefaultAddress(String key) {
        SharedPreferences p = prefs();
        String workAddr = p.getString("work_addr_" + activeUserId, DEFAULT_WORK_ADDR);
        String customAddr = p.getString("custom_addr_" + activeUserId, "");
        SharedPreferences.Editor ed = p.edit().putString("default_key_" + activeUserId, key);
        if (!p.contains("home_addr_" + activeUserId)) {
            User user = AppDatabaseHelper.getInstance(this).getUser(activeUserId);
            String dbAddr = (user != null && user.defaultAddress != null && !user.defaultAddress.trim().isEmpty())
                    ? user.defaultAddress.trim() : DEFAULT_HOME_ADDR;
            ed.putString("home_addr_" + activeUserId,
                    dbAddr.equalsIgnoreCase(workAddr) ? DEFAULT_HOME_ADDR : dbAddr);
        }
        String newDefault;
        if ("WORK".equals(key)) {
            newDefault = workAddr;
        } else if ("CUSTOM".equals(key) && !customAddr.trim().isEmpty()) {
            newDefault = customAddr;
        } else {
            newDefault = p.getString("home_addr_" + activeUserId, DEFAULT_HOME_ADDR);
        }
        ed.putString("last_saved_addr_" + activeUserId, newDefault);
        ed.putLong("last_saved_ts_" + activeUserId, System.currentTimeMillis());
        ed.apply();
        AppDatabaseHelper.getInstance(this).updateUserDefaultAddress(activeUserId, newDefault);
        renderAddresses();
        String msg = "WORK".equals(key)
                ? "Đã đặt Công ty làm địa chỉ mặc định"
                : ("CUSTOM".equals(key) ? "Đã đặt địa chỉ đã chọn làm mặc định" : "Đã đặt Nhà làm địa chỉ mặc định");
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void showEditDialog(boolean isHome) {
        SharedPreferences p = prefs();
        String currentAddr = isHome
                ? p.getString("home_addr_" + activeUserId, DEFAULT_HOME_ADDR)
                : p.getString("work_addr_" + activeUserId, DEFAULT_WORK_ADDR);
        String currentNote = isHome
                ? p.getString("home_note_" + activeUserId, "Hẻm xe hơi, gọi khi tới")
                : p.getString("work_note_" + activeUserId, "Không có ghi chú");

        List<XanhModalSheet.FormField> fields = Arrays.asList(
                new XanhModalSheet.FormField(
                        "Địa chỉ chi tiết",
                        "Số nhà, tên đường, phường/quận",
                        currentAddr,
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                        2
                ),
                new XanhModalSheet.FormField(
                        "Ghi chú cho shipper",
                        "Hẻm, tầng, cổng, tên bảo vệ...",
                        currentNote,
                        InputType.TYPE_CLASS_TEXT,
                        1
                )
        );

        XanhModalSheet.showForm(
                this,
                isHome ? R.drawable.ic_address_home : R.drawable.ic_address_work,
                isHome ? "Chỉnh sửa địa chỉ Nhà" : "Chỉnh sửa địa chỉ Công ty",
                "Cập nhật địa chỉ chính xác giúp tài xế Lavo Mini đến nhận đồ nhanh hơn.",
                fields,
                "Lưu địa chỉ",
                (values, inputs) -> {
                    String newAddr = values.get(0);
                    String newNote = values.get(1);
                    if (newAddr.isEmpty()) {
                        inputs.get(0).setError("Vui lòng nhập địa chỉ");
                        return false;
                    }
                    if (isHome) {
                        p.edit()
                                .putString("home_addr_" + activeUserId, newAddr)
                                .putString("home_note_" + activeUserId, newNote.isEmpty() ? "Không có ghi chú" : newNote)
                                .putString("last_saved_addr_" + activeUserId, newAddr)
                                .putLong("last_saved_ts_" + activeUserId, System.currentTimeMillis())
                                .apply();
                        if (!"WORK".equals(p.getString("default_key_" + activeUserId, "HOME"))
                                && !"CUSTOM".equals(p.getString("default_key_" + activeUserId, "HOME"))) {
                            AppDatabaseHelper.getInstance(this).updateUserDefaultAddress(activeUserId, newAddr);
                        }
                    } else {
                        p.edit()
                                .putString("work_addr_" + activeUserId, newAddr)
                                .putString("work_note_" + activeUserId, newNote.isEmpty() ? "Không có ghi chú" : newNote)
                                .putBoolean("work_deleted_" + activeUserId, false)
                                .putString("last_saved_addr_" + activeUserId, newAddr)
                                .putLong("last_saved_ts_" + activeUserId, System.currentTimeMillis())
                                .apply();
                        if ("WORK".equals(p.getString("default_key_" + activeUserId, "HOME"))) {
                            AppDatabaseHelper.getInstance(this).updateUserDefaultAddress(activeUserId, newAddr);
                        }
                    }
                    renderAddresses();
                    Toast.makeText(this, "Đã cập nhật địa chỉ", Toast.LENGTH_SHORT).show();
                    return true;
                },
                "Ghim trên bản đồ",
                () -> {
                    android.content.Intent i = new android.content.Intent(this, Kh07Activity.class);
                    i.putExtra("address_slot", isHome ? "HOME" : "WORK");
                    startActivity(i);
                }
        );
    }
}
