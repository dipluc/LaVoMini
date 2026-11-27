package com.example.myapplication.feature.customer;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Order;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * KH08 · Phương thức thanh toán.
 * Hỗ trợ chuyển đổi giữa Tiền mặt (COD) và Chuyển khoản VietQR, sao chép mã đơn và đính kèm ảnh minh chứng.
 */
public class Kh08Activity extends AppCompatActivity {

    private boolean isTransferMode = true;
    private boolean receiptAttached = false;
    private String transferMemo = "GH23110042";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_payment_method);

        Flow.bindCommon(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        bindLatestOrderSummary();
        setupMethodSwitcher();
        setupCopyAndUpload();
        setupPrimaryAction();
        applyPaymentMode();
    }

    private void bindLatestOrderSummary() {
        int userId = SessionManager.ensureCustomerSession(this);
        List<Order> runningOrders = AppDatabaseHelper.getInstance(this).getOrdersByUserAndStatus(userId, "RUNNING");
        if (runningOrders.isEmpty()) {
            return;
        }
        Order order = runningOrders.get(0);
        TextView subtitle = findViewById(R.id.gh23110042GiatSach24h);
        TextView amountTv = findViewById(R.id.n123600d);
        TextView memoTv = findViewById(R.id.gh23110042);

        if (subtitle != null) {
            subtitle.setText(order.orderCode + " · " + order.shopName);
        }
        if (amountTv != null) {
            int total = order.totalPrice + order.deliveryFee;
            String formatted = NumberFormat.getNumberInstance(new Locale("vi", "VN")).format(total) + "đ";
            amountTv.setText(formatted);
        }
        if (memoTv != null && order.orderCode != null) {
            transferMemo = order.orderCode.replace("-", "");
            memoTv.setText(transferMemo);
        }
    }

    private void setupMethodSwitcher() {
        View cashTab = findViewById(R.id.tienMat);
        View transferTab = findViewById(R.id.chuyenKhoan);
        View switchRow = findViewById(R.id.phuongThucKhac);

        if (cashTab != null) {
            cashTab.setOnClickListener(v -> {
                isTransferMode = false;
                applyPaymentMode();
            });
        }
        if (transferTab != null) {
            transferTab.setOnClickListener(v -> {
                isTransferMode = true;
                applyPaymentMode();
            });
        }
        if (switchRow != null) {
            switchRow.setOnClickListener(v -> {
                isTransferMode = !isTransferMode;
                applyPaymentMode();
            });
        }
    }

    private void applyPaymentMode() {
        View cashTab = findViewById(R.id.tienMat);
        View transferTab = findViewById(R.id.chuyenKhoan);
        TextView cashText = findViewById(R.id.tienMat2);
        TextView transferText = findViewById(R.id.chuyenKhoan2);
        ImageView ivCashTab = findViewById(R.id.ivCashTab);
        ImageView ivTransferTab = findViewById(R.id.ivTransferTab);

        if (cashTab != null) {
            cashTab.setBackgroundResource(isTransferMode ? R.drawable.bg_white_r15 : R.drawable.bg_teal_dark_r15);
        }
        if (transferTab != null) {
            transferTab.setBackgroundResource(isTransferMode ? R.drawable.bg_teal_dark_r15 : R.drawable.bg_white_r15);
        }
        if (cashText != null) {
            cashText.setTextColor(getColor(isTransferMode ? R.color.text_tertiary : R.color.white));
        }
        if (transferText != null) {
            transferText.setTextColor(getColor(isTransferMode ? R.color.white : R.color.text_tertiary));
        }
        if (ivCashTab != null) {
            ivCashTab.setColorFilter(getColor(isTransferMode ? R.color.text_tertiary : R.color.white));
        }
        if (ivTransferTab != null) {
            ivTransferTab.setColorFilter(getColor(isTransferMode ? R.color.white : R.color.text_tertiary));
        }

        View qrCard = findViewById(R.id.maQrMinhHoa);
        View codCard = findViewById(R.id.codInfoCard);
        View infoBanner = findViewById(R.id.thongTin);
        View uploadRow = findViewById(R.id.taiAnhMinhChungChuyenKhoan);

        if (qrCard != null) qrCard.setVisibility(isTransferMode ? View.VISIBLE : View.GONE);
        if (codCard != null) codCard.setVisibility(isTransferMode ? View.GONE : View.VISIBLE);
        if (infoBanner != null) infoBanner.setVisibility(isTransferMode ? View.VISIBLE : View.GONE);
        if (uploadRow != null) uploadRow.setVisibility(isTransferMode ? View.VISIBLE : View.GONE);

        ImageView modeIcon = findViewById(R.id.ivPaymentModeIcon);
        TextView statusBadge = findViewById(R.id.choXacNhanThuCong);
        TextView title = findViewById(R.id.chuyenKhoanChoDonGiat2);
        TextView altMethod = findViewById(R.id.tienMatKhiNhanDo);
        TextView primaryBtn = findViewById(R.id.toiDaChuyenKhoan);
        TextView bottomHint = findViewById(R.id.chuaThanhToanCoTheChonCod);

        if (modeIcon != null) {
            if (isTransferMode) {
                modeIcon.setImageResource(R.drawable.ic_account_payment);
                modeIcon.setBackground(null);
                modeIcon.setPadding(0, 0, 0, 0);
                modeIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                androidx.core.widget.ImageViewCompat.setImageTintList(modeIcon, null);
            } else {
                modeIcon.setImageResource(R.drawable.ic_banknote_outline);
                modeIcon.setBackgroundResource(R.drawable.bg_icon_tile);
                int pad = Math.round(10 * getResources().getDisplayMetrics().density);
                modeIcon.setPadding(pad, pad, pad, pad);
                androidx.core.widget.ImageViewCompat.setImageTintList(
                        modeIcon, android.content.res.ColorStateList.valueOf(getColor(R.color.brand_800)));
            }
        }
        if (statusBadge != null) {
            statusBadge.setText(isTransferMode ? "CHỜ XÁC NHẬN THỦ CÔNG" : "THANH TOÁN KHI NHẬN ĐỒ");
        }
        if (title != null) {
            title.setText(isTransferMode ? "Chuyển khoản cho đơn giặt" : "Thanh toán tiền mặt (COD)");
        }
        if (altMethod != null) {
            altMethod.setText(isTransferMode ? "Tiền mặt khi nhận đồ" : "Chuyển khoản QR");
        }
        if (primaryBtn != null) {
            primaryBtn.setText(isTransferMode ? "Tôi đã chuyển khoản" : "Xác nhận thanh toán tiền mặt");
        }
        if (bottomHint != null) {
            bottomHint.setText(isTransferMode
                    ? "Chưa thanh toán · Có thể chọn COD"
                    : "Đã chọn COD · Thanh toán trực tiếp khi giao đồ");
        }
    }

    private void setupCopyAndUpload() {
        View memoRow = findViewById(R.id.noiDung);
        if (memoRow != null) {
            memoRow.setOnClickListener(v -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("Nội dung chuyển khoản", transferMemo));
                }
                Toast.makeText(this, "Đã sao chép nội dung: " + transferMemo, Toast.LENGTH_SHORT).show();
            });
        }

        View uploadBtn = findViewById(R.id.taiAnhMinhChungChuyenKhoan);
        ImageView ivReceipt = findViewById(R.id.ivReceiptStatus);
        TextView tvBadge = findViewById(R.id.tvReceiptBadge);
        if (uploadBtn != null) {
            uploadBtn.setOnClickListener(v -> {
                receiptAttached = !receiptAttached;
                if (ivReceipt != null) {
                    ivReceipt.setImageResource(receiptAttached
                            ? R.drawable.ic_check_circle_outline_teal
                            : R.drawable.ic_camera_add_outline);
                    ivReceipt.setColorFilter(getColor(receiptAttached
                            ? R.color.status_success
                            : R.color.brand_800));
                }
                if (tvBadge != null) {
                    tvBadge.setText(receiptAttached ? "Đã đính kèm ✓" : "Tải ảnh");
                    tvBadge.setTextColor(getColor(receiptAttached
                            ? R.color.status_success
                            : R.color.brand_800));
                }
                Toast.makeText(this, receiptAttached
                        ? "Đã đính kèm ảnh minh chứng chuyển khoản"
                        : "Đã gỡ ảnh minh chứng", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void setupPrimaryAction() {
        View payBtn = findViewById(R.id.toiDaChuyenKhoan);
        if (payBtn != null) {
            payBtn.setOnClickListener(v -> {
                if (!isTransferMode) {
                    Toast.makeText(this, "Đã lưu phương thức thanh toán tiền mặt (COD)", Toast.LENGTH_SHORT).show();
                    Flow.navigateBack(this);
                } else {
                    Flow.openScreen(this, "KH24");
                }
            });
        }
    }
}
