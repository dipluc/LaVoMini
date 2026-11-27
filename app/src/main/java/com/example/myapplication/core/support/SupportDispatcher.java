package com.example.myapplication.core.support;

import android.app.Activity;
import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.myapplication.R;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.SupportTicket;
import com.example.myapplication.core.database.User;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.ui.XanhModalSheet;

import java.util.Arrays;
import java.util.List;

/**
 * Trung tâm gửi tin nhắn hỗ trợ / sự cố / khiếu nại từ tất cả vai trò (plan) tới Admin.
 */
public final class SupportDispatcher {

    private static final int TAG_TOPBAR_SUPPORT_ID = 0x7F0A9901;

    private SupportDispatcher() {}

    /**
     * Lưu trực tiếp một yêu cầu hỗ trợ / sự cố / khiếu nại vào bảng support_tickets
     * và bắn thông báo cho Admin.
     */
    public static long submitDirect(
            @NonNull Context context,
            @Nullable String overrideRole,
            @Nullable String orderCode,
            @NonNull String category,
            @NonNull String title,
            @NonNull String content) {
        AppDatabaseHelper db = AppDatabaseHelper.getInstance(context);

        String sessionRole = SessionManager.getRole(context);
        String effectiveRole = (overrideRole != null && !overrideRole.trim().isEmpty())
                ? overrideRole.trim().toUpperCase()
                : (sessionRole != null ? sessionRole.toUpperCase() : "CUSTOMER");

        int userId = SessionManager.getUserId(context);
        User user = db.getUser(userId);
        if (user == null || (!"AUTH".equals(effectiveRole) && !"ECO".equals(effectiveRole)
                && !effectiveRole.equalsIgnoreCase(user.role))) {
            User roleUser = db.getUserByRole(effectiveRole);
            if (roleUser != null) {
                user = roleUser;
                userId = roleUser.id;
            }
        }

        String senderName = user != null ? user.name : SupportTicket.roleLabelOf(effectiveRole);
        String senderPhone = user != null ? user.phone : "";
        if ("AUTH".equals(effectiveRole)) {
            senderName = "Khách / Tài khoản cần hỗ trợ";
            senderPhone = user != null ? user.phone : "";
        }

        return db.submitSupportTicket(
                userId,
                effectiveRole,
                senderName,
                senderPhone,
                orderCode,
                category,
                title,
                content
        );
    }

    /**
     * Mở form Xanh SM để người dùng hoặc đối tác (Customer, Shipper, Shop, Staff, Auth)
     * nhập thông tin và gửi thẳng đến hộp thư Admin.
     */
    public static void showComposer(
            @NonNull Context context,
            @Nullable String overrideRole,
            @NonNull String sheetTitle,
            @NonNull String sheetSubtitle,
            @NonNull String category,
            @Nullable String defaultOrderCode,
            @Nullable String defaultContent,
            @Nullable Runnable onSent) {
        List<XanhModalSheet.FormField> fields = Arrays.asList(
                new XanhModalSheet.FormField(
                        "Mã đơn / hồ sơ liên quan",
                        "VD: GH-202611-001 (không bắt buộc)",
                        defaultOrderCode != null ? defaultOrderCode : "",
                        InputType.TYPE_CLASS_TEXT,
                        1
                ),
                new XanhModalSheet.FormField(
                        "Nội dung gửi Admin",
                        "Mô tả chi tiết vấn đề cần Admin hỗ trợ...",
                        defaultContent != null ? defaultContent : "",
                        InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
                        4
                )
        );

        XanhModalSheet.showForm(
                context,
                R.drawable.ic_support_3d,
                sheetTitle,
                sheetSubtitle,
                fields,
                "Gửi tới Admin",
                (values, inputs) -> {
                    String orderCode = values.get(0);
                    String content = values.get(1);
                    if (content.isEmpty()) {
                        inputs.get(1).setError("Vui lòng nhập nội dung cần hỗ trợ");
                        return false;
                    }
                    String title = orderCode.isEmpty()
                            ? category
                            : (category + " · " + orderCode);
                    submitDirect(context, overrideRole, orderCode, category, title, content);
                    Toast.makeText(context,
                            "Đã chuyển tin nhắn tới Admin để xử lý!",
                            Toast.LENGTH_LONG).show();
                    if (onSent != null) {
                        onSent.run();
                    }
                    return true;
                },
                null,
                null
        );
    }

    /**
     * Gắn hành động mở form gửi hỗ trợ cho Admin vào một view bất kỳ.
     */
    public static void bindTrigger(
            @NonNull Activity activity,
            @IdRes int viewId,
            @Nullable String overrideRole,
            @NonNull String sheetTitle,
            @NonNull String sheetSubtitle,
            @NonNull String category,
            @Nullable String defaultOrderCode) {
        View view = activity.findViewById(viewId);
        if (view != null) {
            view.setOnClickListener(v -> showComposer(
                    activity, overrideRole, sheetTitle, sheetSubtitle,
                    category, defaultOrderCode, null, null));
        }
    }

    /**
     * Gắn nút "Hỗ trợ" gọn chuẩn Xanh SM vào góc phải @id/topBar cho mọi không gian (Shop, Shipper, Staff).
     */
    public static void attachTopBarSupport(
            @NonNull Activity activity,
            @NonNull String role,
            @NonNull String defaultCategory) {
        View topBarView = activity.findViewById(R.id.topBar);
        if (!(topBarView instanceof ConstraintLayout)) return;
        ConstraintLayout topBar = (ConstraintLayout) topBarView;
        if (topBar.findViewById(TAG_TOPBAR_SUPPORT_ID) != null) return;

        LinearLayout pill = new LinearLayout(activity);
        pill.setId(TAG_TOPBAR_SUPPORT_ID);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackgroundResource(R.drawable.bg_mint_soft_r15);
        pill.setPadding(dp(activity, 10), dp(activity, 6), dp(activity, 12), dp(activity, 6));

        ImageView icon = new ImageView(activity);
        int iconSize = dp(activity, 18);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(iconSize, iconSize);
        iconLp.rightMargin = dp(activity, 5);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setImageResource(R.drawable.ic_support_3d);
        pill.addView(icon, iconLp);

        TextView label = new TextView(activity);
        label.setText("Hỗ trợ");
        label.setTextSize(12f);
        label.setTypeface(ResourcesCompat.getFont(activity, R.font.inter_semibold));
        label.setTextColor(ContextCompat.getColor(activity, R.color.brand_800));
        label.setIncludeFontPadding(false);
        pill.addView(label);

        ConstraintLayout.LayoutParams lp = new ConstraintLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        topBar.addView(pill, lp);

        ConstraintSet cs = new ConstraintSet();
        cs.clone(topBar);
        cs.connect(TAG_TOPBAR_SUPPORT_ID, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END, dp(activity, 16));
        if (topBar.findViewById(R.id.back) != null) {
            cs.connect(TAG_TOPBAR_SUPPORT_ID, ConstraintSet.TOP, R.id.back, ConstraintSet.TOP);
            cs.connect(TAG_TOPBAR_SUPPORT_ID, ConstraintSet.BOTTOM, R.id.back, ConstraintSet.BOTTOM);
        } else {
            cs.connect(TAG_TOPBAR_SUPPORT_ID, ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP, dp(activity, 36));
        }
        cs.applyTo(topBar);

        String roleTitle = SupportTicket.roleLabelOf(role);
        pill.setOnClickListener(v -> showComposer(
                activity,
                role,
                "Gửi hỗ trợ tới Admin (" + roleTitle + ")",
                "Tin nhắn sẽ chuyển trực tiếp tới hộp thư quản trị viên Lavo Mini.",
                defaultCategory,
                "",
                "",
                null
        ));
    }

    private static int dp(Context context, float dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }
}
