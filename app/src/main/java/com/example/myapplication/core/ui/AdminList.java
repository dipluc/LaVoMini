package com.example.myapplication.core.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.myapplication.R;

import java.util.Locale;

/**
 * Dựng danh sách thẻ động cho các màn Admin (thay cho các thẻ mẫu cứng trong layout).
 */
public final class AdminList {

    /** Màu nhãn trạng thái: {chữ, nền}. */
    public static final int[] TONE_OK = {0xFF075058, 0xFFE5F9F6};
    public static final int[] TONE_WARN = {0xFF8A5A00, 0xFFFFF4DD};
    public static final int[] TONE_DANGER = {0xFFB3261E, 0xFFFDECEA};
    public static final int[] TONE_MUTED = {0xFF5F6B6A, 0xFFEEF2F1};

    private AdminList() {}

    /**
     * Ẩn các thẻ mẫu và chèn một vùng chứa dọc vào đúng chỗ thẻ mẫu đầu tiên.
     */
    public static LinearLayout replaceSamples(View... samples) {
        View first = null;
        for (View v : samples) {
            if (v == null) continue;
            if (first == null) first = v;
            v.setVisibility(View.GONE);
        }
        if (first == null || !(first.getParent() instanceof ViewGroup)) return null;
        ViewGroup parent = (ViewGroup) first.getParent();
        LinearLayout box = new LinearLayout(first.getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        ViewGroup.LayoutParams src = first.getLayoutParams();
        ViewGroup.LayoutParams lp;
        if (src instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            LinearLayout.LayoutParams s = (LinearLayout.LayoutParams) src;
            l.setMargins(s.leftMargin, 0, s.rightMargin, 0);
            lp = l;
        } else {
            lp = new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        parent.addView(box, parent.indexOfChild(first), lp);
        return box;
    }

    /** Một thẻ: nhãn trạng thái + tiêu đề + mô tả. */
    public static View card(Context c, String badge, int[] tone, String title, String sub, View.OnClickListener onClick) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_white_r15);
        int p = dp(c, 14);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 10);
        card.setLayoutParams(lp);

        if (badge != null && !badge.isEmpty()) {
            TextView b = new TextView(c);
            b.setText(badge.toUpperCase(new Locale("vi", "VN")));
            b.setTextSize(10.5f);
            b.setTypeface(font(c, R.font.inter_semibold));
            b.setTextColor(tone[0]);
            b.setBackground(pill(tone[1], dp(c, 8)));
            b.setPadding(dp(c, 8), dp(c, 3), dp(c, 8), dp(c, 3));
            b.setIncludeFontPadding(false);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.bottomMargin = dp(c, 8);
            card.addView(b, blp);
        }
        TextView t = new TextView(c);
        t.setText(title);
        t.setTextSize(14.5f);
        t.setTypeface(font(c, R.font.inter_semibold));
        t.setTextColor(ContextCompat.getColor(c, R.color.text_primary));
        card.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = new TextView(c);
            s.setText(sub);
            s.setTextSize(12.5f);
            s.setLineSpacing(dp(c, 2), 1f);
            s.setTypeface(font(c, R.font.inter_medium));
            s.setTextColor(ContextCompat.getColor(c, R.color.text_tertiary));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dp(c, 4);
            card.addView(s, slp);
        }
        if (onClick != null) {
            card.setClickable(true);
            card.setFocusable(true);
            card.setOnClickListener(onClick);
        }
        return card;
    }

    /** Dòng trống khi không có dữ liệu. */
    public static View empty(Context c, String text) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(13f);
        t.setGravity(android.view.Gravity.CENTER);
        t.setTypeface(font(c, R.font.inter_medium));
        t.setTextColor(ContextCompat.getColor(c, R.color.text_tertiary));
        t.setBackgroundResource(R.drawable.bg_white_r15);
        int p = dp(c, 20);
        t.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 10);
        t.setLayoutParams(lp);
        return t;
    }

    /** Gọi lại mỗi khi nội dung ô tìm kiếm đổi. */
    public static void onSearch(EditText et, Runnable onChange) {
        if (et == null) return;
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { onChange.run(); }
        });
    }

    public static boolean matches(String query, String... fields) {
        if (query == null || query.trim().isEmpty()) return true;
        String q = query.trim().toLowerCase(Locale.ROOT);
        for (String f : fields) {
            if (f != null && f.toLowerCase(Locale.ROOT).contains(q)) return true;
        }
        return false;
    }

    public static String money(int v) {
        return String.format(Locale.US, "%,dđ", v).replace(',', '.');
    }

    private static android.graphics.drawable.GradientDrawable pill(int color, int radius) {
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }

    private static Typeface font(Context c, int res) {
        try {
            return ResourcesCompat.getFont(c, res);
        } catch (Exception e) {
            return Typeface.DEFAULT;
        }
    }

    private static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }
}
