package com.example.myapplication.feature.shipper;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.NotificationItem;
import com.example.myapplication.core.database.Review;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.navigation.Flow;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.support.SupportDispatcher;
import com.example.myapplication.core.ui.ReviewCardBinder;

import java.util.List;
import java.util.Locale;

/**
 * SP17 · Hồ sơ đối tác.
 * Hiển thị thông tin thật, điểm sao trung bình cập nhật từ bảng reviews và các đánh giá khách gửi cho shipper.
 */
public class Sp17Activity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shipper_profile);
        if (!Flow.requireRole(this, "SHIPPER", "ADMIN")) return;

        Flow.bindCommon(this);
        Flow.bindScreen(this, R.id.tamNghiNhanChuyen, "SP21");
        Flow.bindScreen(this, R.id.giayToVaHoSo, "SP20");
        Flow.bindScreen(this, R.id.thuNhapVaCod, "SP08");
        Flow.bindScreen(this, R.id.thongBaoDoiTac, "SP16");
        View toCustomer = findViewById(R.id.chuyenVeKhongGianKhachHang);
        if (toCustomer != null) {
            toCustomer.setOnClickListener(v -> Flow.openRole(this, "CUSTOMER"));
        }
        SupportDispatcher.bindTrigger(
                this,
                R.id.anToanVaHoTro,
                "SHIPPER",
                "An toàn & Hỗ trợ Shipper",
                "Gửi báo cáo an toàn hoặc yêu cầu hỗ trợ tới Admin Lavo Mini.",
                "Hỗ trợ shipper",
                ""
        );
        View logout = findViewById(R.id.dangXuatTaiKhoan);
        if (logout != null) {
            logout.setOnClickListener(v -> Flow.logout(this));
        }

        View ratingRow = findViewById(R.id.danhGiaDoiTac);
        if (ratingRow != null) {
            ratingRow.setOnClickListener(v -> {
                NestedScrollView scroll = findViewById(R.id.contentScroll);
                View title = findViewById(R.id.danhGiaTuKhachHangTitle);
                if (scroll != null && title != null) {
                    scroll.smoothScrollTo(0, title.getTop());
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindProfileAndReviews();
    }

    private void bindProfileAndReviews() {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(this);
        int userId = SessionManager.getUserId(this);
        User me = db.getUser(userId);
        if (me == null || !"SHIPPER".equalsIgnoreCase(me.role)) {
            me = db.getUserByRole("SHIPPER");
        }
        if (me == null) {
            // Chưa có tài khoản shipper nào — không để lộ dữ liệu mẫu cứng.
            setText(R.id.daDuyetDuocTuNhanChuyen, "CHƯA CÓ HỒ SƠ SHIPPER");
            setText(R.id.tranQuocHuy, "Chưa đăng nhập shipper");
            setText(R.id.sp0018DoiTacGiaoNhan, "Đăng ký làm đối tác giao nhận để tạo hồ sơ.");
            setText(R.id.n0902345678, "—");
            setText(R.id.xeMay59G112345, "—");
            setText(R.id.binhThanh, "—");
            setText(R.id.n6789, "—");
            setText(R.id.n49, "★ —");
            setText(R.id.n2TinMoi, "Xem tất cả  ›");
            return;
        }

        // Trạng thái duyệt thật.
        String approval = db.getApprovalStatus(me.id);
        setText(R.id.daDuyetDuocTuNhanChuyen,
                "APPROVED".equalsIgnoreCase(approval) ? "✓ ĐÃ DUYỆT · ĐƯỢC TỰ NHẬN CHUYẾN"
                        : "REJECTED".equalsIgnoreCase(approval) ? "✕ HỒ SƠ BỊ TỪ CHỐI"
                        : "⏳ ĐANG CHỜ ADMIN DUYỆT");

        setText(R.id.tranQuocHuy, me.name);
        setText(R.id.sp0018DoiTacGiaoNhan, String.format(Locale.US, "SP-%04d · Đối tác giao nhận", me.id));
        setText(R.id.n0902345678, me.phone != null && !me.phone.isEmpty() ? me.phone : "—");
        // Lúc đăng ký, phương tiện được lưu vào default_address.
        setText(R.id.xeMay59G112345, me.defaultAddress != null && !me.defaultAddress.isEmpty()
                ? me.defaultAddress : "Chưa cập nhật");
        // App chưa có cột khu vực / tài khoản nhận tiền riêng.
        setText(R.id.binhThanh, "Chưa cập nhật");
        setText(R.id.n6789, "Chưa cập nhật");

        int unread = 0;
        for (NotificationItem n : db.getNotificationsForUser(me.id)) {
            if (!n.isRead) unread++;
        }
        setText(R.id.n2TinMoi, unread > 0 ? unread + " tin mới  ›" : "Xem tất cả  ›");

        List<Review> reviews = db.getReviewsForShipper(me.name);
        TextView tvRating = findViewById(R.id.n49);
        if (tvRating != null) {
            double rating = me.rating > 0 ? me.rating : 5.0;
            String label = !reviews.isEmpty()
                    ? String.format(Locale.US, "★ %.1f (%d đánh giá)", rating, reviews.size()).replace('.', ',')
                    : String.format(Locale.US, "★ %.1f (Chưa có lượt mới)", rating).replace('.', ',');
            tvRating.setText(label);
        }

        LinearLayout container = findViewById(R.id.shipperReviewsContainer);
        View emptyCard = findViewById(R.id.emptyShipperReviewsCard);
        if (container == null) return;
        container.removeAllViews();
        if (reviews.isEmpty()) {
            if (emptyCard != null) emptyCard.setVisibility(View.VISIBLE);
            return;
        }
        if (emptyCard != null) emptyCard.setVisibility(View.GONE);
        for (Review r : reviews) {
            container.addView(ReviewCardBinder.inflateForShipper(this, container, r));
        }
    }

    private void setText(int id, String value) {
        TextView tv = findViewById(id);
        if (tv != null && value != null) tv.setText(value);
    }
}
