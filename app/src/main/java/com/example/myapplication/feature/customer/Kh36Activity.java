package com.example.myapplication.feature.customer;

import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.session.CheckoutState;
import com.example.myapplication.core.session.ShopFilterPrefs;

import java.util.Locale;

/**
 * KH36 · Kiểm tra trước khi đặt.
 * Đồng bộ tiệm đã chọn, chi tiết giỏ đồ và địa chỉ khách hàng trước khi ghi đơn vào SQLite.
 */
public class Kh36Activity extends AppCompatActivity {

    private static final String PREF_ADDRESSES = "giathub_addresses";
    // Tài khoản nhận chuyển khoản (demo) — khớp với thẻ hiển thị trong layout.
    private static final String BANK_CODE = "VCB";
    private static final String BANK_ACCOUNT = "0071000123456";
    private static final String BANK_HOLDER = "CONG TY LAVO MINI";
    private static final String DEFAULT_HOME_ADDR = "";
    private static final String DEFAULT_WORK_ADDR = "";

    private String renderedConfigRevision;
    private boolean isBankTransfer = false;
    private String payRef = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_checkout_review);

        Flow.bindCommon(this);
        renderedConfigRevision = com.example.myapplication.core.session.OperatingConfigStore.revision(this);

        View back = findViewById(R.id.back);
        if (back != null) {
            back.setOnClickListener(v -> Flow.navigateBack(this));
        }

        int userId = SessionManager.ensureCustomerSession(this);
        if (userId <= 0) {
            Flow.openScreen(this, "AUTH01");
            finish();
            return;
        }
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        Shop shop = db.getShopById(ShopFilterPrefs.getSelectedShopId(this));
        String shopName = shop != null ? shop.name : "Chưa chọn tiệm";
        ShopFilterPrefs.DraftOrder draft = ShopFilterPrefs.loadDraftOrder(this);

        CheckoutState checkout = CheckoutState.load(this);
        String pickupAddr = checkout.pickupAddress.isEmpty() ? resolveActiveAddress(userId, db) : checkout.pickupAddress;
        String deliveryAddr = checkout.resolvedReturnAddress().isEmpty() ? pickupAddr : checkout.resolvedReturnAddress();
        int deliveryFee = checkout.deliveryFee();
        int laundrySubtotal = draft.getLaundrySubtotal();
        int totalAmount = laundrySubtotal + deliveryFee;

        bindSummary(shopName, draft, pickupAddr, deliveryAddr, checkout, laundrySubtotal, deliveryFee, totalAmount);
        payRef = "LAVO" + String.format(Locale.US, "%06d", (System.currentTimeMillis() / 1000L) % 1000000L);
        bindBankInfo(totalAmount);
        setupPaymentToggle();
        // Chọn sẵn phương thức mặc định của tài khoản (cài ở Tài khoản › Thanh toán).
        if (com.example.myapplication.core.session.PaymentPrefs.METHOD_TRANSFER.equals(
                com.example.myapplication.core.session.PaymentPrefs.getDefaultMethod(this, userId))) {
            View bank = findViewById(R.id.chuyenKhoan2);
            if (bank != null) bank.performClick();
        }

        View btnConfirm = findViewById(R.id.xacNhanDat159000d);
        if (btnConfirm != null) {
            btnConfirm.setOnClickListener(v -> {
                if (refreshChangedConfig()) return;
                if (draft.getSelectedTypeCount() == 0 || draft.getLaundrySubtotal() <= 0) {
                    android.widget.Toast.makeText(this, "Vui lòng chọn dịch vụ trước khi đặt đơn.", android.widget.Toast.LENGTH_LONG).show();
                    Flow.openScreen(this, "KH31");
                    return;
                }
                Shop latestShop = db.getShopById(ShopFilterPrefs.getSelectedShopId(this));
                if (latestShop == null || !"OPEN".equalsIgnoreCase(latestShop.status)) {
                    android.widget.Toast.makeText(this, "Tiệm không còn nhận đơn. Vui lòng chọn tiệm khác.", android.widget.Toast.LENGTH_LONG).show();
                    return;
                }
                if (shop == null) {
                    android.widget.Toast.makeText(this, "Vui lòng chọn tiệm giặt", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                String deliveryError = checkout.deliveryValidationError();
                if (deliveryError != null) {
                    android.widget.Toast.makeText(this, deliveryError, android.widget.Toast.LENGTH_LONG).show();
                    return;
                }
                if (checkout.deliveryFee() != deliveryFee) {
                    android.widget.Toast.makeText(this, "Phí giao nhận đã thay đổi. Vui lòng kiểm tra lại đơn.", android.widget.Toast.LENGTH_LONG).show();
                    recreate();
                    return;
                }
                long orderId = db.insertNewOrder(
                        userId,
                        shop.id,
                        shopName,
                        draft.buildServiceSummary(),
                        draft.getEstimatedWeightKg(),
                        totalAmount,
                        deliveryFee,
                        pickupAddr,
                        deliveryAddr,
                        isBankTransfer ? "Chuyển khoản · " + payRef : "Tiền mặt (COD)",
                        "",
                        "",
                        ""
                );
                if (orderId <= 0) {
                    android.widget.Toast.makeText(this, "Không thể tạo đơn. Vui lòng thử lại.", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }
                v.setEnabled(false);
                android.content.Intent sent = new android.content.Intent(this, Kh37Activity.class);
                sent.putExtra("order_id", (int) orderId);
                startActivity(sent);
                finish();
            });
        }
    }

    @Override protected void onResume() {
        super.onResume();
        refreshChangedConfig();
    }

    private boolean refreshChangedConfig() {
        if (renderedConfigRevision == null || renderedConfigRevision.equals(
                com.example.myapplication.core.session.OperatingConfigStore.revision(this))) return false;
        android.widget.Toast.makeText(this, "Cấu hình đã thay đổi. Vui lòng kiểm tra lại phí và lịch giao nhận.",
                android.widget.Toast.LENGTH_LONG).show();
        Flow.openScreen(this, "KH34");
        finish();
        return true;
    }

    private void bindSummary(String shopName, ShopFilterPrefs.DraftOrder draft,
                             String pickupAddr, String deliveryAddr, CheckoutState checkout,
                             int laundrySubtotal, int deliveryFee, int totalAmount) {
        TextView tvShopHeader = findViewById(R.id.giatSach24hDonMoi2);
        if (tvShopHeader != null) tvShopHeader.setText(shopName + " · Đơn mới");

        TextView tvTypes = findViewById(R.id.n2DichVuCungMotCuaHang);
        if (tvTypes != null) {
            tvTypes.setText(draft.getSelectedTypeCount() + " dịch vụ · Cùng một cửa hàng");
        }

        TextView tvRow1 = findViewById(R.id.giatSay5Kg18000d2);
        TextView tvRow1Price = findViewById(R.id.n90000d);
        TextView tvRow2 = findViewById(R.id.giatHap1Ao35000d2);
        TextView tvRow2Price = findViewById(R.id.n35000d);

        if (draft.washKg > 0) {
            if (tvRow1 != null) {
                tvRow1.setVisibility(View.VISIBLE);
                tvRow1.setText("Giặt sấy · " + draft.washKg + " kg × " + formatVnd(draft.washPricePerKg));
            }
            if (tvRow1Price != null) {
                tvRow1Price.setVisibility(View.VISIBLE);
                tvRow1Price.setText(formatVnd(draft.getWashTotal()));
            }
        } else {
            if (tvRow1 != null) tvRow1.setVisibility(View.GONE);
            if (tvRow1Price != null) tvRow1Price.setVisibility(View.GONE);
        }

        if (draft.ironCount > 0) {
            if (tvRow2 != null) {
                tvRow2.setVisibility(View.VISIBLE);
                tvRow2.setText("Giặt hấp · " + draft.ironCount + " món × " + formatVnd(draft.ironPricePerItem)
                        + (draft.beddingCount > 0 ? " + Chăn, ga · " + draft.beddingCount + " món" : ""));
            }
            if (tvRow2Price != null) {
                tvRow2Price.setVisibility(View.VISIBLE);
                tvRow2Price.setText(formatVnd(draft.getIronTotal() + draft.getBeddingTotal()));
            }
        } else if (draft.beddingCount > 0) {
            if (tvRow2 != null) {
                tvRow2.setVisibility(View.VISIBLE);
                tvRow2.setText("Chăn, ga · " + draft.beddingCount + " món × " + formatVnd(draft.beddingPricePerItem));
            }
            if (tvRow2Price != null) {
                tvRow2Price.setVisibility(View.VISIBLE);
                tvRow2Price.setText(formatVnd(draft.getBeddingTotal()));
            }
        } else {
            if (tvRow2 != null) tvRow2.setVisibility(View.GONE);
            if (tvRow2Price != null) tvRow2Price.setVisibility(View.GONE);
        }

        TextView tvLaundry1 = findViewById(R.id.n125000d);
        TextView tvLaundry2 = findViewById(R.id.n125000d2);
        if (tvLaundry1 != null) tvLaundry1.setText(formatVnd(laundrySubtotal));
        if (tvLaundry2 != null) tvLaundry2.setText(formatVnd(laundrySubtotal));

        TextView tvRoute = findViewById(R.id.layTaiNhaTraTaiCongTy2);
        if (tvRoute != null) {
            int comma = pickupAddr.indexOf(',');
            String shortAddr = comma > 0 ? pickupAddr.substring(0, comma).trim() : pickupAddr;
            tvRoute.setText("Lấy: " + shortAddr + " · Trả: " + deliveryAddr);
        }

        text(R.id.n15000d, formatVnd(checkout.pickupFee()));
        text(R.id.n19000d, formatVnd(checkout.returnFee()));
        text(R.id.phiLay08Km2, checkout.pickupByShipper ? "Phí lấy" : "Tự mang đến tiệm");
        text(R.id.phiGiaoTra40Km2, checkout.deliveryByShipper ? "Phí giao trả" : "Tự lấy tại tiệm");
        java.text.SimpleDateFormat date = new java.text.SimpleDateFormat("dd/MM HH:mm", new Locale("vi", "VN"));
        if (checkout.pickupDay > 0 && checkout.returnDay > 0) {
            java.util.Calendar pickup = java.util.Calendar.getInstance();
            pickup.setTimeInMillis(checkout.pickupDay);
            pickup.set(java.util.Calendar.HOUR_OF_DAY, com.example.myapplication.core.session.OperatingConfigStore.load(this).parseSlots()[Math.max(0, Math.min(3, checkout.pickupSlot))][0]);
            java.util.Calendar delivery = java.util.Calendar.getInstance();
            delivery.setTimeInMillis(checkout.returnDay);
            delivery.set(java.util.Calendar.HOUR_OF_DAY, com.example.myapplication.core.session.OperatingConfigStore.load(this).parseSlots()[checkout.returnSlot == 1 ? 3 : 2][0]);
            text(R.id.ghiChuDuocGiuTheoTungLoai2, "Lấy " + date.format(pickup.getTime()) + " · Trả " + date.format(delivery.getTime()));
        }

        TextView tvTotal = findViewById(R.id.n159000d);
        if (tvTotal != null) tvTotal.setText(formatVnd(totalAmount));

        TextView tvConfirm = findViewById(R.id.xacNhanDat159000d);
        if (tvConfirm != null) tvConfirm.setText("Xác nhận đặt · " + formatVnd(totalAmount));
    }

    private void bindBankInfo(int totalAmount) {
        TextView tvContent = findViewById(R.id.bankContent);
        if (tvContent != null) tvContent.setText(payRef);
        TextView tvAmount = findViewById(R.id.bankAmount);
        if (tvAmount != null) tvAmount.setText(formatVnd(totalAmount));
        // Chưa có tài khoản nhận tiền đã xác minh: không dựng QR từ dữ liệu mẫu.
    }

    /** Tải mã VietQR thật từ img.vietqr.io (đã nhúng sẵn số tiền + nội dung CK). */
    private void loadVietQr(int amount) {
        final ImageView qr = findViewById(R.id.bankQr);
        if (qr == null) return;
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String url = "https://img.vietqr.io/image/" + BANK_CODE + "-" + BANK_ACCOUNT + "-qr_only.png"
                        + "?amount=" + amount
                        + "&addInfo=" + URLEncoder.encode(payRef, "UTF-8")
                        + "&accountName=" + URLEncoder.encode(BANK_HOLDER, "UTF-8");
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.connect();
                if (conn.getResponseCode() == 200) {
                    final Bitmap bmp = BitmapFactory.decodeStream(conn.getInputStream());
                    if (bmp != null) runOnUiThread(() -> qr.setImageBitmap(bmp));
                }
            } catch (Exception ignored) {
                // Không có mạng: giữ nền trắng, phần số TK + nội dung CK bên dưới vẫn đủ để chuyển khoản tay.
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void setupPaymentToggle() {
        TextView btnCod = findViewById(R.id.tienMatCod2);
        TextView btnBank = findViewById(R.id.chuyenKhoan2);
        View bankCard = findViewById(R.id.bankTransferCard);
        if (btnCod == null || btnBank == null) return;

        btnCod.setOnClickListener(v -> {
            isBankTransfer = false;
            btnCod.setBackgroundResource(R.drawable.bg_teal_dark_r15);
            btnCod.setTextColor(getColor(R.color.surface_card));
            btnBank.setBackgroundResource(R.drawable.bg_segmented_unselected);
            btnBank.setTextColor(getColor(R.color.text_secondary));
            if (bankCard != null) bankCard.setVisibility(View.GONE);
        });

        btnBank.setOnClickListener(v -> {
            isBankTransfer = false;
            if (bankCard != null) bankCard.setVisibility(View.GONE);
            android.widget.Toast.makeText(this, "Chưa cấu hình tài khoản nhận chuyển khoản. Vui lòng chọn COD.", android.widget.Toast.LENGTH_LONG).show();
        });
    }

    private String resolveActiveAddress(int userId, AppDatabaseHelper db) {
        User user = db.getUser(userId);
        String dbAddr = (user != null && user.defaultAddress != null && !user.defaultAddress.trim().isEmpty())
                ? user.defaultAddress.trim() : DEFAULT_HOME_ADDR;

        SharedPreferences p = getSharedPreferences(PREF_ADDRESSES, MODE_PRIVATE);
        String homeAddr = p.getString("home_addr_" + userId, dbAddr);
        String workAddr = p.getString("work_addr_" + userId, DEFAULT_WORK_ADDR);
        boolean workDeleted = p.getBoolean("work_deleted_" + userId, false);
        String customAddr = p.getString("custom_addr_" + userId, "");
        boolean customDeleted = p.getBoolean("custom_deleted_" + userId, true) || customAddr.trim().isEmpty();
        String defaultKey = p.getString("default_key_" + userId, "HOME");
        if ("WORK".equals(defaultKey) && !workDeleted) {
            return workAddr;
        }
        if ("CUSTOM".equals(defaultKey) && !customDeleted) {
            return customAddr;
        }
        return homeAddr;
    }

    private void text(int id, String value) { ((TextView) findViewById(id)).setText(value); }

    private String formatVnd(int amount) {
        return String.format(Locale.US, "%,dđ", amount).replace(',', '.');
    }
}
