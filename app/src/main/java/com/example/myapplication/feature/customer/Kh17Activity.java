package com.example.myapplication.feature.customer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.support.SupportDispatcher;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Trung tâm hỗ trợ (KH17).
 */
public class Kh17Activity extends AppCompatActivity {

    private View cardNoShipper;
    private View cardNoShopReply;
    private View cardFailedDelivery;
    private View emptySearchCard;
    private View clearSearchBtn;
    private EditText searchInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_support_center);

        View backBtn = findViewById(R.id.back);
        if (backBtn != null) {
            backBtn.setOnClickListener(v -> Flow.navigateBack(this));
        }
        Flow.bindCommon(this);

        cardNoShipper = findViewById(R.id.khongTimDuocShipper);
        cardNoShopReply = findViewById(R.id.shopKhongPhanHoi);
        cardFailedDelivery = findViewById(R.id.giaoDoKhongThanhCong);
        emptySearchCard = findViewById(R.id.emptySearchCard);
        clearSearchBtn = findViewById(R.id.clearSearch);
        searchInput = findViewById(R.id.oNhapTimCauTraLoi);

        setupSearch();
        setupFaqDialogs();
        setupPolicyDialogs();
        setupBottomActions();
    }

    private void setupSearch() {
        if (searchInput != null) {
            searchInput.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    filterFaq(s != null ? s.toString() : "");
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        if (clearSearchBtn != null) {
            clearSearchBtn.setOnClickListener(v -> {
                if (searchInput != null) {
                    searchInput.setText("");
                }
            });
        }
    }

    private void filterFaq(String rawQuery) {
        String query = normalize(rawQuery.trim());
        if (clearSearchBtn != null) {
            clearSearchBtn.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
        }

        boolean showShipper = query.isEmpty() || containsAny(
                "khong tim duoc shipper doi gio tu mang toi shop dang lai chuyen don giat", query);
        boolean showShop = query.isEmpty() || containsAny(
                "shop khong phan hoi 15 phut chon lai shop gia lich don giat", query);
        boolean showDelivery = query.isEmpty() || containsAny(
                "giao do khong thanh cong giu tai shop hen giao lai tu lay phi hoan tien", query);

        if (cardNoShipper != null) {
            cardNoShipper.setVisibility(showShipper ? View.VISIBLE : View.GONE);
        }
        if (cardNoShopReply != null) {
            cardNoShopReply.setVisibility(showShop ? View.VISIBLE : View.GONE);
        }
        if (cardFailedDelivery != null) {
            cardFailedDelivery.setVisibility(showDelivery ? View.VISIBLE : View.GONE);
        }
        if (emptySearchCard != null) {
            boolean anyVisible = showShipper || showShop || showDelivery;
            emptySearchCard.setVisibility(anyVisible ? View.GONE : View.VISIBLE);
        }
    }

    private boolean containsAny(String haystack, String query) {
        return haystack.contains(query);
    }

    private String normalize(String input) {
        String lower = input.toLowerCase(Locale.ROOT)
                .replace('đ', 'd')
                .replace('Đ', 'd');
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    private void setupFaqDialogs() {
        if (cardNoShipper != null) {
            cardNoShipper.setOnClickListener(v -> showFaqDetail(
                    R.drawable.ic_support_shipper,
                    "Không tìm được shipper?",
                    "• Hệ thống tự động tìm lại tài xế Lavo Mini mỗi 3 phút.\n"
                            + "• Bạn có thể chuyển sang hình thức Tự mang đến shop hoặc đổi khung giờ lấy đồ trong Chi tiết đơn.\n"
                            + "• Nếu cần gấp, bấm Nhắn hỗ trợ để điều phối viên hỗ trợ gán chuyến ngay."
            ));
        }

        if (cardNoShopReply != null) {
            cardNoShopReply.setOnClickListener(v -> showFaqDetail(
                    R.drawable.ic_support_shop,
                    "Shop không phản hồi?",
                    "• Cửa hàng có tối đa 15 phút để xác nhận nhận đơn.\n"
                            + "• Sau thời gian này, bạn có thể hủy miễn phí và chọn cửa hàng khác gần bạn.\n"
                            + "• Các khoản đã thanh toán trước (nếu có) sẽ được hoàn lại tự động."
            ));
        }

        if (cardFailedDelivery != null) {
            cardFailedDelivery.setOnClickListener(v -> showFaqDetail(
                    R.drawable.ic_support_warning,
                    "Giao đồ không thành công?",
                    "• Quần áo của bạn được bảo quản sạch sẽ tại cửa hàng và không phát sinh phí giữ đồ trong 48 giờ đầu.\n"
                            + "• Bạn có thể đặt lịch giao lại hoặc chuyển sang Tự đến lấy tại quầy."
            ));
        }
    }

    private void showFaqDetail(int iconRes, String title, String message) {
        XanhModalSheet.showInfo(
                this,
                iconRes,
                title,
                message,
                "Đã hiểu",
                null,
                "Nhắn hỗ trợ",
                () -> showSupportMessageDialog(title)
        );
    }

    private void setupPolicyDialogs() {
        View cancelPolicy = findViewById(R.id.chinhSachHuyVaPhi);
        if (cancelPolicy != null) {
            cancelPolicy.setOnClickListener(v -> XanhModalSheet.showInfo(
                    this,
                    R.drawable.ic_notif_order_check,
                    "Chính sách hủy và phí",
                    "• Miễn phí hủy đơn trước khi shipper lấy đồ.\n"
                            + "• Phí lấy/trả đồ hiển thị minh bạch theo khoảng cách trước khi xác nhận.\n"
                            + "• Trọng lượng thực tế được tiệm cân và chốt minh bạch trên đơn.",
                    "Đã hiểu",
                    null
            ));
        }

        View damageClaim = findViewById(R.id.doHuHaiThatLac);
        if (damageClaim != null) {
            damageClaim.setOnClickListener(v -> showComplaintDialog());
        }

        View privacyPolicy = findViewById(R.id.quyenRiengTu);
        if (privacyPolicy != null) {
            privacyPolicy.setOnClickListener(v -> XanhModalSheet.showInfo(
                    this,
                    R.drawable.ic_shield_check_outline_gray,
                    "Chính sách quyền riêng tư",
                    "• Số điện thoại và địa chỉ chỉ được chia sẻ với cửa hàng và shipper đang phụ trách đơn của bạn.\n"
                            + "• Dữ liệu vị trí tự động ngừng chia sẻ ngay sau khi đơn hàng hoàn tất.",
                    "Đã hiểu",
                    null
            ));
        }
    }

    private void setupBottomActions() {
        View btnMessage = findViewById(R.id.nhanHoTro);
        if (btnMessage != null) {
            btnMessage.setOnClickListener(v -> showSupportMessageDialog(null));
        }

        View btnCall = findViewById(R.id.goiHoTro);
        if (btnCall != null) {
            btnCall.setOnClickListener(v -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_DIAL);
                    intent.setData(Uri.parse("tel:19001234"));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "Hotline hỗ trợ: 1900 1234", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void showSupportMessageDialog(String prefillTopic) {
        String initial = (prefillTopic != null && !prefillTopic.isEmpty())
                ? ("Cần hỗ trợ về: " + prefillTopic + "\n")
                : "";
        List<XanhModalSheet.FormField> fields = Arrays.asList(
                new XanhModalSheet.FormField(
                        "Nội dung cần hỗ trợ",
                        "Mô tả vấn đề hoặc mã đơn cần hỗ trợ...",
                        initial,
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                        4
                )
        );
        XanhModalSheet.showForm(
                this,
                R.drawable.ic_support_3d,
                "Nhắn hỗ trợ Lavo Mini",
                "Đội ngũ CSKH sẽ phản hồi trong vòng 15 phút.",
                fields,
                "Gửi yêu cầu",
                (values, inputs) -> {
                    if (values.get(0).isEmpty()) {
                        inputs.get(0).setError("Vui lòng nhập nội dung cần hỗ trợ");
                        return false;
                    }
                    String topic = (prefillTopic != null && !prefillTopic.isEmpty())
                            ? ("Hỗ trợ: " + prefillTopic)
                            : "Yêu cầu hỗ trợ từ Khách hàng";
                    SupportDispatcher.submitDirect(
                            this,
                            "CUSTOMER",
                            "",
                            "Hỗ trợ",
                            topic,
                            values.get(0)
                    );
                    Toast.makeText(this, "Đã chuyển tin nhắn hỗ trợ tới Admin!", Toast.LENGTH_LONG).show();
                    return true;
                },
                null,
                null
        );
    }

    private void showComplaintDialog() {
        List<XanhModalSheet.FormField> fields = Arrays.asList(
                new XanhModalSheet.FormField(
                        "Mã đơn hàng",
                        "VD: GH-2311-0042",
                        "",
                        InputType.TYPE_CLASS_TEXT,
                        1
                ),
                new XanhModalSheet.FormField(
                        "Mô tả chi tiết tình trạng",
                        "Mô tả đồ hư hại, thất lạc hoặc yêu cầu bồi hoàn...",
                        "",
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                        4
                )
        );
        XanhModalSheet.showForm(
                this,
                R.drawable.ic_warning_triangle_amber,
                "Gửi khiếu nại đơn giặt",
                "Cung cấp mã đơn và mô tả chi tiết để Lavo Mini xử lý bồi hoàn nhanh chóng.",
                fields,
                "Gửi khiếu nại",
                (values, inputs) -> {
                    if (values.get(1).isEmpty()) {
                        inputs.get(1).setError("Vui lòng nhập mô tả khiếu nại");
                        return false;
                    }
                    String orderCode = values.get(0);
                    String title = orderCode.isEmpty()
                            ? "Khiếu nại đồ hư hại / thất lạc"
                            : ("Khiếu nại đơn " + orderCode);
                    SupportDispatcher.submitDirect(
                            this,
                            "CUSTOMER",
                            orderCode,
                            "Khiếu nại",
                            title,
                            values.get(1)
                    );
                    Toast.makeText(this, "Đã gửi khiếu nại tới Admin! Bộ phận xử lý sẽ phản hồi sớm.", Toast.LENGTH_LONG).show();
                    return true;
                },
                null,
                null
        );
    }
}
