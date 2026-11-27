package com.example.myapplication.feature.customer;

import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.PaymentPrefs;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.ui.AdminList;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * KH08 · Phương thức thanh toán của tài khoản.
 * Chọn phương thức mặc định khi đặt đơn và quản lý tài khoản ngân hàng nhận hoàn tiền.
 * (Mã VietQR cho từng đơn nằm ở bước Xác nhận đơn – KH36.)
 */
public class Kh08Activity extends AppCompatActivity {

    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_payment_method);
        Flow.bindCommon(this);
        findViewById(R.id.back).setOnClickListener(v -> Flow.navigateBack(this));

        userId = SessionManager.ensureCustomerSession(this);
        findViewById(R.id.optCod).setOnClickListener(v -> setMethod(PaymentPrefs.METHOD_COD));
        findViewById(R.id.optTransfer).setOnClickListener(v -> setMethod(PaymentPrefs.METHOD_TRANSFER));
        findViewById(R.id.btnAddAccount).setOnClickListener(v -> addAccount());
        render();
    }

    private void setMethod(String method) {
        PaymentPrefs.setDefaultMethod(this, userId, method);
        Toast.makeText(this, "Mặc định: " + PaymentPrefs.label(method), Toast.LENGTH_SHORT).show();
        render();
    }

    private void render() {
        boolean transfer = PaymentPrefs.METHOD_TRANSFER.equals(PaymentPrefs.getDefaultMethod(this, userId));
        styleOption(R.id.optCod, R.id.rdCod, !transfer);
        styleOption(R.id.optTransfer, R.id.rdTransfer, transfer);

        LinearLayout box = findViewById(R.id.accountList);
        box.removeAllViews();
        List<PaymentPrefs.BankAccount> accounts = PaymentPrefs.getAccounts(this, userId);
        int refund = PaymentPrefs.getRefundIndex(this, userId);
        findViewById(R.id.tvNoAccount).setVisibility(accounts.isEmpty() ? View.VISIBLE : View.GONE);
        for (int i = 0; i < accounts.size(); i++) {
            PaymentPrefs.BankAccount a = accounts.get(i);
            final int idx = i;
            boolean isRefund = i == refund;
            View card = AdminList.card(this, isRefund ? "Nhận hoàn tiền" : null, AdminList.TONE_OK,
                    a.masked(), a.holder, v -> manage(idx, a));
            card.setBackgroundResource(isRefund ? R.drawable.bg_mint_soft_r15 : R.drawable.bg_segmented_unselected);
            box.addView(card);
        }
    }

    private void styleOption(int rowId, int radioId, boolean on) {
        findViewById(rowId).setBackgroundResource(on ? R.drawable.bg_mint_soft_r15 : R.drawable.bg_segmented_unselected);
        TextView r = findViewById(radioId);
        r.setText(on ? "◉" : "○");
        r.setTextColor(getColor(on ? R.color.brand_800 : R.color.text_tertiary));
    }

    private void addAccount() {
        User u = AppDatabaseHelper.getInstance(this).getUser(userId);
        String holder = u != null && u.name != null ? stripAccents(u.name).toUpperCase(Locale.ROOT) : "";
        XanhModalSheet.showForm(this, R.drawable.ic_credit_card_outline, "Thêm tài khoản ngân hàng",
                "Tên chủ tài khoản phải trùng tên trên ứng dụng để nhận hoàn tiền.",
                Arrays.asList(
                        new XanhModalSheet.FormField("Ngân hàng", "VD: Vietcombank", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS, 1),
                        new XanhModalSheet.FormField("Số tài khoản", "6–19 chữ số", "", InputType.TYPE_CLASS_NUMBER, 1),
                        new XanhModalSheet.FormField("Chủ tài khoản", "IN HOA KHÔNG DẤU", holder, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS, 1)),
                "Lưu tài khoản",
                (values, inputs) -> {
                    String bank = values.get(0).trim();
                    String number = values.get(1).replaceAll("\\s", "");
                    String name = values.get(2).trim().toUpperCase(Locale.ROOT);
                    if (bank.isEmpty()) { inputs.get(0).setError("Nhập tên ngân hàng"); return false; }
                    if (!number.matches("\\d{6,19}")) { inputs.get(1).setError("Số tài khoản 6–19 chữ số"); return false; }
                    if (name.isEmpty()) { inputs.get(2).setError("Nhập tên chủ tài khoản"); return false; }
                    PaymentPrefs.addAccount(this, userId, new PaymentPrefs.BankAccount(bank, number, name));
                    Toast.makeText(this, "Đã lưu tài khoản " + bank, Toast.LENGTH_SHORT).show();
                    render();
                    return true;
                },
                null, null);
    }

    private void manage(int index, PaymentPrefs.BankAccount a) {
        List<XanhModalSheet.OptionItem> items = Arrays.asList(
                new XanhModalSheet.OptionItem(R.drawable.ic_shield_check_teal, "Dùng để nhận hoàn tiền", "Đặt làm tài khoản mặc định"),
                new XanhModalSheet.OptionItem(R.drawable.ic_warning_triangle_amber, "Xóa tài khoản", "Gỡ khỏi danh sách đã lưu"));
        XanhModalSheet.showOptions(this, R.drawable.ic_credit_card_outline, a.masked(), a.holder, items, -1, which -> {
            if (which == 0) {
                PaymentPrefs.setRefundIndex(this, userId, index);
                render();
            } else {
                XanhModalSheet.showConfirm(this, R.drawable.ic_warning_triangle_amber, true,
                        "Xóa " + a.masked() + "?", "Bạn có thể thêm lại sau.", "Xóa",
                        () -> { PaymentPrefs.removeAccount(this, userId, index); render(); }, "Huỷ");
            }
        });
    }

    private static String stripAccents(String s) {
        String n = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.replace('đ', 'd').replace('Đ', 'D');
    }
}
