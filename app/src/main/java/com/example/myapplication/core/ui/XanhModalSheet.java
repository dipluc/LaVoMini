package com.example.myapplication.core.ui;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.core.widget.NestedScrollView;

import com.example.myapplication.R;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * Hệ thống modal bottom-sheet chuẩn Xanh SM dùng thống nhất trên toàn ứng dụng GiặtHub.
 */
public final class XanhModalSheet {

    private XanhModalSheet() {}

    public static class FormField {
        public final String label;
        public final String hint;
        public final String initialValue;
        public final int inputType;
        public final int minLines;

        public FormField(String label, String hint, String initialValue, int inputType, int minLines) {
            this.label = label;
            this.hint = hint;
            this.initialValue = initialValue != null ? initialValue : "";
            this.inputType = inputType;
            this.minLines = minLines;
        }
    }

    public static class OptionItem {
        @DrawableRes
        public final int iconRes;
        public final String title;
        @Nullable
        public final String subtitle;

        public OptionItem(@DrawableRes int iconRes, String title, @Nullable String subtitle) {
            this.iconRes = iconRes;
            this.title = title;
            this.subtitle = subtitle;
        }
    }

    public interface OnFormSubmitListener {
        /**
         * @return true nếu hợp lệ và tự đóng dialog, false nếu giữ mở để người dùng sửa.
         */
        boolean onSubmit(List<String> values, List<EditText> inputs);
    }

    public interface OnOptionSelectedListener {
        void onSelected(int index);
    }

    public interface OnMultiChoiceSaveListener {
        void onSaved(boolean[] checked);
    }

    public interface OnDatePickedListener {
        void onDatePicked(int year, int monthZeroBased, int dayOfMonth);
    }

    // ==================== 1. INFO MODAL ====================

    public static void showInfo(
            @NonNull Context context,
            @DrawableRes int iconRes,
            @NonNull String title,
            @NonNull String message,
            @NonNull String primaryText,
            @Nullable Runnable onPrimary) {
        showInfo(context, iconRes, title, message, primaryText, onPrimary, null, null);
    }

    public static void showInfo(
            @NonNull Context context,
            @DrawableRes int iconRes,
            @NonNull String title,
            @NonNull String message,
            @NonNull String primaryText,
            @Nullable Runnable onPrimary,
            @Nullable String secondaryText,
            @Nullable Runnable onSecondary) {
        SheetHolder h = createSheet(context, iconRes, false, title, null);

        // Mint-tinted readable message card
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundResource(R.drawable.bg_mint_soft_r15);
        int pad = dp(context, 14);
        box.setPadding(pad, pad, pad, pad);

        TextView tvMsg = new TextView(context);
        tvMsg.setText(message);
        tvMsg.setTextSize(13.5f);
        tvMsg.setLineSpacing(dp(context, 4), 1f);
        tvMsg.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
        tvMsg.setTypeface(font(context, R.font.inter_regular));
        box.addView(tvMsg);
        h.body.addView(box);

        bindFooterButtons(h, false, primaryText, () -> dismissAndRun(h, onPrimary),
                secondaryText, () -> dismissAndRun(h, onSecondary));

        showExpanded(h);
    }

    // ==================== 2. CONFIRM MODAL ====================

    public static void showConfirm(
            @NonNull Context context,
            @DrawableRes int iconRes,
            boolean isDanger,
            @NonNull String title,
            @NonNull String message,
            @NonNull String confirmText,
            @NonNull Runnable onConfirm,
            @NonNull String cancelText) {
        SheetHolder h = createSheet(context, iconRes, isDanger, title, null);

        TextView tvMsg = new TextView(context);
        tvMsg.setText(message);
        tvMsg.setTextSize(13.5f);
        tvMsg.setLineSpacing(dp(context, 4), 1f);
        tvMsg.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
        tvMsg.setTypeface(font(context, R.font.inter_regular));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(context, 4);
        h.body.addView(tvMsg, lp);

        bindFooterButtons(h, isDanger, confirmText, () -> dismissAndRun(h, onConfirm),
                cancelText, h.dialog::dismiss);

        showExpanded(h);
    }

    // ==================== 3. FORM INPUT MODAL ====================

    public static void showForm(
            @NonNull Context context,
            @DrawableRes int iconRes,
            @NonNull String title,
            @Nullable String subtitle,
            @NonNull List<FormField> fields,
            @NonNull String primaryText,
            @NonNull OnFormSubmitListener onSubmit,
            @Nullable String extraActionText,
            @Nullable Runnable onExtraAction) {
        SheetHolder h = createSheet(context, iconRes, false, title, subtitle);

        List<EditText> editTexts = new ArrayList<>();
        for (int i = 0; i < fields.size(); i++) {
            FormField f = fields.get(i);

            TextView tvLabel = new TextView(context);
            tvLabel.setText(f.label);
            tvLabel.setTextSize(12.5f);
            tvLabel.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
            tvLabel.setTypeface(font(context, R.font.inter_semibold));
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) labelLp.topMargin = dp(context, 12);
            labelLp.bottomMargin = dp(context, 6);
            h.body.addView(tvLabel, labelLp);

            EditText et = new EditText(context);
            et.setBackgroundResource(R.drawable.bg_input_field);
            int padH = dp(context, 14);
            int padV = dp(context, 12);
            et.setPadding(padH, padV, padH, padV);
            et.setHint(f.hint);
            et.setText(f.initialValue);
            if (!f.initialValue.isEmpty()) {
                et.setSelection(f.initialValue.length());
            }
            et.setTextSize(14f);
            et.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            et.setHintTextColor(ContextCompat.getColor(context, R.color.text_tertiary));
            et.setTypeface(font(context, R.font.inter_regular));
            et.setInputType(f.inputType != 0 ? f.inputType : InputType.TYPE_CLASS_TEXT);
            if (f.minLines > 1) {
                et.setMinLines(f.minLines);
                et.setGravity(Gravity.TOP | Gravity.START);
                et.setSingleLine(false);
            } else {
                et.setSingleLine(true);
            }
            LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (f.minLines <= 1) {
                et.setMinHeight(dp(context, 48));
            }
            h.body.addView(et, etLp);
            editTexts.add(et);
        }

        if (extraActionText != null && !extraActionText.isEmpty() && onExtraAction != null) {
            h.btnNeutral.setVisibility(View.VISIBLE);
            h.btnNeutral.setText(extraActionText);
            h.btnNeutral.setOnClickListener(v -> dismissAndRun(h, onExtraAction));
        }

        bindFooterButtons(h, false, primaryText, () -> {
            List<String> values = new ArrayList<>();
            for (EditText et : editTexts) {
                values.add(et.getText() != null ? et.getText().toString().trim() : "");
            }
            if (onSubmit.onSubmit(values, editTexts)) {
                h.dialog.dismiss();
            }
        }, "Đóng", h.dialog::dismiss);

        showExpanded(h);
    }

    // ==================== 4. OPTIONS / SINGLE CHOICE MODAL ====================

    public static void showOptions(
            @NonNull Context context,
            @DrawableRes int iconRes,
            @NonNull String title,
            @Nullable String subtitle,
            @NonNull List<OptionItem> options,
            int selectedIndex,
            @NonNull OnOptionSelectedListener onSelect) {
        SheetHolder h = createSheet(context, iconRes, false, title, subtitle);

        for (int i = 0; i < options.size(); i++) {
            final int index = i;
            OptionItem item = options.get(i);
            boolean selected = (i == selectedIndex);

            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12));
            row.setBackground(createOptionCardDrawable(context, selected));

            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) rowLp.topMargin = dp(context, 8);

            if (item.iconRes != 0) {
                ImageView iv = new ImageView(context);
                int iconBox = dp(context, 40);
                LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(iconBox, iconBox);
                ivLp.rightMargin = dp(context, 12);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                iv.setImageResource(item.iconRes);
                if (isFullColorIcon(item.iconRes)) {
                    int p = dp(context, 2);
                    iv.setPadding(p, p, p, p);
                    iv.setBackgroundResource(R.drawable.bg_white_r10);
                    iv.setClipToOutline(true);
                    ImageViewCompat.setImageTintList(iv, null);
                } else {
                    iv.setPadding(dp(context, 8), dp(context, 8), dp(context, 8), dp(context, 8));
                    iv.setBackgroundResource(selected ? R.drawable.bg_avatar_circle : R.drawable.bg_icon_tile);
                    ImageViewCompat.setImageTintList(iv, ColorStateList.valueOf(
                            ContextCompat.getColor(context, R.color.brand_800)));
                }
                row.addView(iv, ivLp);
            }

            LinearLayout textCol = new LinearLayout(context);
            textCol.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);

            TextView tvTitle = new TextView(context);
            tvTitle.setText(item.title);
            tvTitle.setTextSize(14f);
            tvTitle.setTypeface(font(context, selected ? R.font.inter_semibold : R.font.inter_medium));
            tvTitle.setTextColor(ContextCompat.getColor(context,
                    selected ? R.color.brand_800 : R.color.text_primary));
            textCol.addView(tvTitle);

            if (item.subtitle != null && !item.subtitle.isEmpty()) {
                TextView tvSub = new TextView(context);
                tvSub.setText(item.subtitle);
                tvSub.setTextSize(12f);
                tvSub.setTypeface(font(context, R.font.inter_regular));
                tvSub.setTextColor(ContextCompat.getColor(context, R.color.text_tertiary));
                LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                subLp.topMargin = dp(context, 2);
                textCol.addView(tvSub, subLp);
            }
            row.addView(textCol, colLp);

            ImageView trailing = new ImageView(context);
            int trailSize = dp(context, selected ? 18 : 13);
            LinearLayout.LayoutParams trailLp = new LinearLayout.LayoutParams(trailSize, trailSize);
            trailLp.leftMargin = dp(context, 10);
            if (selected) {
                trailing.setImageResource(R.drawable.ic_check_circle_outline_teal);
                ImageViewCompat.setImageTintList(trailing, ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.brand_800)));
            } else {
                trailing.setImageResource(R.drawable.ic_chevron_right_gray);
                ImageViewCompat.setImageTintList(trailing, ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.text_tertiary)));
            }
            row.addView(trailing, trailLp);

            row.setOnClickListener(v -> dismissAndRun(h, () -> onSelect.onSelected(index)));

            h.body.addView(row, rowLp);
        }

        // Measure synchronously before show() so BottomSheet anchors cleanly at the bottom
        int screenW = context.getResources().getDisplayMetrics().widthPixels;
        int screenH = context.getResources().getDisplayMetrics().heightPixels;
        int maxPx = (int) (screenH * 0.56f);
        h.body.measure(
                View.MeasureSpec.makeMeasureSpec(screenW - dp(context, 40), View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        );
        if (h.body.getMeasuredHeight() > maxPx) {
            ViewGroup.LayoutParams lp = h.scrollBody.getLayoutParams();
            lp.height = maxPx;
            h.scrollBody.setLayoutParams(lp);
        }

        showExpanded(h);
    }

    // ==================== 5. MULTI-CHOICE MODAL ====================

    public static void showMultiChoice(
            @NonNull Context context,
            @DrawableRes int iconRes,
            @NonNull String title,
            @Nullable String subtitle,
            @NonNull String[] labels,
            @NonNull boolean[] initialChecked,
            @NonNull String primaryText,
            @NonNull OnMultiChoiceSaveListener onSave) {
        SheetHolder h = createSheet(context, iconRes, false, title, subtitle);

        boolean[] working = initialChecked.clone();
        for (int i = 0; i < labels.length; i++) {
            final int index = i;

            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(context, 14), dp(context, 13), dp(context, 14), dp(context, 13));
            row.setBackground(createOptionCardDrawable(context, working[index]));

            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) rowLp.topMargin = dp(context, 8);

            ImageView cb = new ImageView(context);
            int cbSize = dp(context, 22);
            LinearLayout.LayoutParams cbLp = new LinearLayout.LayoutParams(cbSize, cbSize);
            cbLp.rightMargin = dp(context, 12);
            cb.setImageResource(working[index] ? R.drawable.ic_checkbox_checked_cyan : R.drawable.ic_checkbox_unchecked);
            row.addView(cb, cbLp);

            TextView tv = new TextView(context);
            tv.setText(labels[i]);
            tv.setTextSize(13.5f);
            tv.setLineSpacing(dp(context, 2), 1f);
            tv.setTypeface(font(context, R.font.inter_medium));
            tv.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            row.setOnClickListener(v -> {
                working[index] = !working[index];
                cb.setImageResource(working[index] ? R.drawable.ic_checkbox_checked_cyan : R.drawable.ic_checkbox_unchecked);
                row.setBackground(createOptionCardDrawable(context, working[index]));
            });

            h.body.addView(row, rowLp);
        }

        bindFooterButtons(h, false, primaryText, () -> dismissAndRun(h, () -> onSave.onSaved(working)),
                "Đóng", h.dialog::dismiss);

        showExpanded(h);
    }

    // ==================== 6. DATE PICKER MODAL ====================

    public static void showDatePicker(
            @NonNull Context context,
            @DrawableRes int iconRes,
            @NonNull String title,
            int initialYear,
            int initialMonthZeroBased,
            int initialDayOfMonth,
            @NonNull OnDatePickedListener onDatePicked) {
        SheetHolder h = createSheet(context, iconRes, false, title, "Cuộn để chọn ngày, tháng, năm sinh");

        DatePicker picker = new DatePicker(new android.view.ContextThemeWrapper(
                context, android.R.style.Theme_Holo_Light_Dialog_NoActionBar));
        picker.setCalendarViewShown(false);
        picker.setSpinnersShown(true);
        picker.init(initialYear, initialMonthZeroBased, initialDayOfMonth, null);

        LinearLayout wrap = new LinearLayout(context);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setGravity(Gravity.CENTER);
        wrap.setBackgroundResource(R.drawable.bg_input_field);
        wrap.setPadding(dp(context, 8), dp(context, 6), dp(context, 8), dp(context, 6));
        wrap.addView(picker, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        h.body.addView(wrap);

        bindFooterButtons(h, false, "Xác nhận", () -> dismissAndRun(h,
                () -> onDatePicked.onDatePicked(picker.getYear(), picker.getMonth(), picker.getDayOfMonth())),
                "Hủy", h.dialog::dismiss);

        showExpanded(h);
    }

    // ==================== INTERNAL HELPERS ====================

    private static class SheetHolder {
        final BottomSheetDialog dialog;
        final NestedScrollView scrollBody;
        final LinearLayout body;
        final TextView btnPrimary;
        final TextView btnSecondary;
        final TextView btnNeutral;
        final View footer;

        SheetHolder(BottomSheetDialog dialog, NestedScrollView scrollBody, LinearLayout body,
                    TextView btnPrimary, TextView btnSecondary, TextView btnNeutral, View footer) {
            this.dialog = dialog;
            this.scrollBody = scrollBody;
            this.body = body;
            this.btnPrimary = btnPrimary;
            this.btnSecondary = btnSecondary;
            this.btnNeutral = btnNeutral;
            this.footer = footer;
        }
    }

    private static SheetHolder createSheet(
            @NonNull Context context,
            @DrawableRes int iconRes,
            boolean isDanger,
            @NonNull String title,
            @Nullable String subtitle) {
        BottomSheetDialog dialog = new BottomSheetDialog(context, R.style.XanhBottomSheetDialogTheme);
        View root = LayoutInflater.from(context).inflate(R.layout.layout_xanh_modal_sheet, null, false);
        dialog.setContentView(root);

        ImageView ivIcon = root.findViewById(R.id.ivModalIcon);
        TextView tvTitle = root.findViewById(R.id.tvModalTitle);
        TextView tvSub = root.findViewById(R.id.tvModalSubtitle);
        View btnClose = root.findViewById(R.id.btnModalClose);
        NestedScrollView scrollBody = root.findViewById(R.id.modalScrollBody);
        LinearLayout body = root.findViewById(R.id.modalBodyContainer);
        TextView btnNeutral = root.findViewById(R.id.btnModalNeutral);
        View footer = root.findViewById(R.id.modalFooter);
        TextView btnSecondary = root.findViewById(R.id.btnModalSecondary);
        TextView btnPrimary = root.findViewById(R.id.btnModalPrimary);

        if (iconRes != 0) {
            ivIcon.setImageResource(iconRes);
        }
        if (isFullColorIcon(iconRes)) {
            ivIcon.setPadding(0, 0, 0, 0);
            ivIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            ivIcon.setBackground(null);
            ImageViewCompat.setImageTintList(ivIcon, null);
        } else if (isDanger) {
            ivIcon.setBackgroundResource(R.drawable.bg_icon_tile_danger);
            ImageViewCompat.setImageTintList(ivIcon, ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.status_error)));
        } else {
            ivIcon.setBackgroundResource(R.drawable.bg_icon_tile);
            ImageViewCompat.setImageTintList(ivIcon, ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.brand_800)));
        }

        tvTitle.setText(title);
        if (subtitle != null && !subtitle.isEmpty()) {
            tvSub.setText(subtitle);
            tvSub.setVisibility(View.VISIBLE);
        } else {
            tvSub.setVisibility(View.GONE);
        }

        btnClose.setOnClickListener(v -> dialog.dismiss());

        return new SheetHolder(dialog, scrollBody, body, btnPrimary, btnSecondary, btnNeutral, footer);
    }

    private static void bindFooterButtons(
            SheetHolder h,
            boolean isDanger,
            @NonNull String primaryText,
            @NonNull Runnable onPrimary,
            @Nullable String secondaryText,
            @Nullable Runnable onSecondary) {
        Context ctx = h.dialog.getContext();
        h.footer.setVisibility(View.VISIBLE);

        h.btnPrimary.setVisibility(View.VISIBLE);
        h.btnPrimary.setText(primaryText);
        if (isDanger) {
            h.btnPrimary.setBackgroundResource(R.drawable.bg_button_danger);
            h.btnPrimary.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        } else {
            h.btnPrimary.setBackgroundResource(R.drawable.bg_cyan_primary_r13);
            h.btnPrimary.setTextColor(ContextCompat.getColor(ctx, R.color.brand_800));
        }
        h.btnPrimary.setOnClickListener(v -> onPrimary.run());

        if (secondaryText != null && !secondaryText.isEmpty() && onSecondary != null) {
            h.btnSecondary.setVisibility(View.VISIBLE);
            h.btnSecondary.setText(secondaryText);
            h.btnSecondary.setOnClickListener(v -> onSecondary.run());
        } else {
            h.btnSecondary.setVisibility(View.GONE);
        }
    }

    private static void dismissAndRun(SheetHolder h, @Nullable Runnable action) {
        if (action != null) {
            Context ctx = h.dialog.getContext();
            h.dialog.setOnDismissListener(d -> new Handler(Looper.getMainLooper()).post(() -> {
                if (!isContextAlive(ctx)) return;
                action.run();
            }));
        }
        h.dialog.dismiss();
    }

    private static boolean isContextAlive(@Nullable Context ctx) {
        Context c = ctx;
        while (c instanceof ContextWrapper) {
            if (c instanceof Activity) {
                Activity act = (Activity) c;
                return !act.isFinishing() && !act.isDestroyed();
            }
            c = ((ContextWrapper) c).getBaseContext();
        }
        return true;
    }

    private static void showExpanded(SheetHolder h) {
        h.dialog.setOnShowListener(d -> {
            FrameLayout bs = h.dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bs != null) {
                bs.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bs);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });
        h.dialog.show();
    }

    private static GradientDrawable createOptionCardDrawable(Context context, boolean selected) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(context, 15));
        if (selected) {
            d.setColor(ContextCompat.getColor(context, R.color.brand_100));
            d.setStroke(dp(context, 1.5f), ContextCompat.getColor(context, R.color.brand_400));
        } else {
            d.setColor(ContextCompat.getColor(context, R.color.surface_field));
            d.setStroke(dp(context, 1), ContextCompat.getColor(context, R.color.surface_input_border));
        }
        return d;
    }

    private static Typeface font(Context context, int fontRes) {
        return ResourcesCompat.getFont(context, fontRes);
    }

    private static boolean isFullColorIcon(@DrawableRes int iconRes) {
        return iconRes == R.drawable.ic_service_wash_dry
                || iconRes == R.drawable.ic_service_iron
                || iconRes == R.drawable.ic_service_bedding
                || iconRes == R.drawable.ic_service_delivery
                || iconRes == R.drawable.ic_support_shipper
                || iconRes == R.drawable.ic_support_shop
                || iconRes == R.drawable.ic_support_warning
                || iconRes == R.drawable.ic_notif_co2
                || iconRes == R.drawable.ic_notif_support
                || iconRes == R.drawable.ic_support_3d
                || iconRes == R.drawable.ic_notif_order_check
                || iconRes == R.drawable.ic_account_mailbox
                || iconRes == R.drawable.ic_account_bell
                || iconRes == R.drawable.ic_account_address
                || iconRes == R.drawable.ic_account_payment
                || iconRes == R.drawable.ic_address_home
                || iconRes == R.drawable.ic_address_work
                || iconRes == R.drawable.ic_shop_schedule
                || iconRes == R.drawable.ic_shop_services
                || iconRes == R.drawable.ic_shop_staff;
    }

    private static int dp(Context context, float dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }
}
