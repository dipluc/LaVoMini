package com.example.myapplication.core.navigation;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.IdRes;

import com.example.myapplication.R;

/**
 * Central place where a screen's actions are turned into navigation.
 *
 * <p>Each generated activity calls {@link #bindActions(Activity, int)} with the
 * id of its primary action; the helper resolves the target screen from the
 * flow table below and opens it.
 */
public final class Flow {

    /** screen key -> screen key of the next screen in the flow. */
    private static final String[][] ROUTES = {
            // Chỉ liệt kê màn DÙNG Flow.bindActions (đọc nextScreen). Màn tự điều hướng
            // bằng bindScreen/openScreen KHÔNG có mặt ở đây.
            {"AUTH03", "AUTH02"},
            {"AUTH05", "AUTH01"},
            {"AUTH06", "AUTH02"},
            {"AUTH07", "AUTH01"},
            {"KH09", "KH04"},
            {"KH14", "KH36"},
            {"KH15", "KH04"},
            {"KH16", "KH04"},
            {"KH18", "KH36"},
            {"KH19", "KH20"},
            {"KH20", "KH21"},
            {"KH21", "KH22"},
            {"KH23", "KH05"},
            {"KH24", "KH27"},
            {"KH26", "KH04"},
            {"KH28", "KH04"},
            {"KH29", "KH01"},
            {"KH30", "KH31"},
            {"KH40", "KH31"},
            {"KH41", "KH31"},
            {"KH42", "KH31"},
            {"KH43", "KH34"},
            {"SP03", "SP10"},
            {"SP04", "SP11"},
            {"SP05", "SP06"},
            {"SP06", "SP13"},
            {"SP07", "SP03"},
            {"SP08", "SP03"},
            {"SP10", "SP05"},
            {"SP11", "SP05"},
            {"SP12", "SP03"},
            {"SP13", "SP14"},
            {"SP14", "SP15"},
            {"SP15", "SP07"},
            {"SP16", "SP03"},
            {"SP18", "SP03"},
            {"SP19", "SP10"},
            {"SP20", "SP02"},
            {"SP21", "SP03"},
            {"SP22", "SHIPPER_DIRECTIONS"},
            {"SHOP02", "SHOP03"},
            {"SHOP03", "SHOP04"},
            {"SHOP04", "SHOP02"},
            {"SHOP05", "SHOP02"},
            {"SHOP06", "SHOP02"},
            {"SHOP07", "SHOP02"},
            {"SHOP09", "SHOP02"},
            {"SHOP10", "SHOP02"},
            {"SHOP11", "SHOP02"},
            {"NV01", "NV02"},
            {"NV02", "NV03"},
            {"NV03", "NV04"},
            {"NV04", "NV05"},
            {"NV05", "NV06"},
            {"NV06", "NV01"},
            {"AD02", "AD03"},
            {"AD03", "AD01"},
            {"AD04", "AD01"},
            {"AD05", "AD01"},
            {"AD06", "AD01"},
            {"AD09", "AD01"},
            {"AD10", "AD01"},
            {"AD11", "AD01"},
            {"AD12", "AD01"},
            {"AD13", "AD01"},
            {"AD14", "AD01"},
            {"AD_MAP", "AD01"},
            {"ECO02", "KH04"},
    };

    /** Screens whose activity lives outside the generated per-feature package. */
    private static final String[][] ACTIVITIES = {
            {"AD_MAP", "com.example.myapplication.feature.admin.AdminOperationsMapActivity"},
            {"AUTH01", "com.example.myapplication.feature.auth.Auth01Activity"},
            {"AUTH02", "com.example.myapplication.feature.auth.Auth02Activity"},
            {"AUTH03", "com.example.myapplication.feature.auth.Auth03Activity"},
            {"AUTH04", "com.example.myapplication.feature.auth.Auth04Activity"},
            {"AUTH05", "com.example.myapplication.feature.auth.Auth05Activity"},
            {"AUTH06", "com.example.myapplication.feature.auth.Auth06Activity"},
            {"AUTH07", "com.example.myapplication.feature.auth.Auth07Activity"},
            {"AUTH08", "com.example.myapplication.feature.auth.Auth08Activity"},
            {"ECO01", "com.example.myapplication.feature.ecosystem.Eco01Activity"},
            {"ECO02", "com.example.myapplication.feature.ecosystem.Eco02Activity"},
    };

    private Flow() {
    }

    /**
     * Binds common navigation elements found across screens (back button, bottom nav).
     *
     * @param activity the hosting activity
     */
    public static void bindCommon(Activity activity) {
        // 1. Back button (arrow on top bar)
        View backArrow = activity.findViewById(R.id.back);
        if (backArrow != null) {
            backArrow.setOnClickListener(v -> navigateBack(activity));
        }

        // 2. Customer Bottom navigation items
        View navHome = activity.findViewById(R.id.navHome);
        if (navHome != null) {
            navHome.setOnClickListener(v -> openHome(activity));
        }

        View navOrders = activity.findViewById(R.id.navOrders);
        if (navOrders != null) {
            navOrders.setOnClickListener(v -> openScreen(activity, "KH04"));
        }

        View navNotifications = activity.findViewById(R.id.navNotifications);
        if (navNotifications != null) {
            navNotifications.setOnClickListener(v -> openScreen(activity, "KH11"));
        }

        View navAccount = activity.findViewById(R.id.navAccount);
        if (navAccount != null) {
            navAccount.setOnClickListener(v -> openScreen(activity, "KH12"));
        }

        // 3. Role-based persona bottom navigation
        // Shop Bottom navigation
        if (activity.findViewById(R.id.thietLap) != null && activity.findViewById(R.id.tongQuan) != null) {
            bindShopNav(activity);
        }
        // Admin Bottom navigation
        else if (activity.findViewById(R.id.quanTri) != null && activity.findViewById(R.id.doiTac) != null) {
            bindAdminNav(activity);
        }
        // Shipper Bottom navigation
        else if (activity.findViewById(R.id.chuyen) != null && activity.findViewById(R.id.thuNhap) != null) {
            bindShipperNav(activity);
        }
        // Staff Bottom navigation
        else if (activity.findViewById(R.id.congViec) != null && activity.findViewById(R.id.lichGiat) != null) {
            bindStaffNav(activity);
        }
    }

    public static void bindShopNav(Activity activity) {
        String key = screenKeyOf(activity);
        boolean isOrders = "SHOP03".equals(key) || "SHOP04".equals(key);
        boolean isSchedule = "SHOP05".equals(key);
        boolean isSettings = "SHOP07".equals(key);
        boolean isOverview = !isOrders && !isSchedule && !isSettings;

        bindRoleNavTab(activity, R.id.tongQuan, R.id.navWrapTongQuan, R.id.iconTongQuan, R.id.tongQuan2,
                R.drawable.ic_home_outline_gray, isOverview, "SHOP02");
        bindRoleNavTab(activity, R.id.don, R.id.navWrapDon, R.id.iconDon, R.id.don2,
                R.drawable.ic_receipt_gray, isOrders, "SHOP03");
        bindRoleNavTab(activity, R.id.lich, R.id.navWrapLich, R.id.iconLich, R.id.lich2,
                R.drawable.ic_laundry_schedule_3d, isSchedule, "SHOP05");
        bindRoleNavTab(activity, R.id.thietLap, R.id.navWrapThietLap, R.id.iconThietLap, R.id.thietLap2,
                R.drawable.ic_storefront_outline_gray, isSettings, "SHOP07");
    }

    public static void bindShipperNav(Activity activity) {
        String key = screenKeyOf(activity);
        boolean isIncome = "SP08".equals(key) || "SP18".equals(key);
        boolean isProfile = "SP17".equals(key) || "SP20".equals(key) || "SP21".equals(key);
        boolean isTrips = !isIncome && !isProfile;

        bindRoleNavTab(activity, R.id.chuyen, R.id.navWrapChuyen, R.id.iconChuyen, R.id.chuyen2,
                R.drawable.ic_route_pins_gray, isTrips, "SP03");
        bindRoleNavTab(activity, R.id.thuNhap, R.id.navWrapThuNhap, R.id.iconThuNhap, R.id.thuNhap2,
                R.drawable.ic_banknote_outline, isIncome, "SP08");
        bindRoleNavTab(activity, R.id.hoSo, R.id.navWrapHoSo, R.id.iconHoSo, R.id.hoSo2,
                R.drawable.ic_user_avatar_white, isProfile, "SP17");
    }

    public static void bindStaffNav(Activity activity) {
        String key = screenKeyOf(activity);
        boolean isSchedule = "NV02".equals(key) || "NV03".equals(key);
        boolean isHandover = "NV05".equals(key) || "NV06".equals(key);
        boolean isQueue = !isSchedule && !isHandover;

        bindRoleNavTab(activity, R.id.congViec, R.id.navWrapCongViec, R.id.iconCongViec, R.id.congViec2,
                R.drawable.ic_laundry_work_tasks_3d, isQueue, "NV01");
        bindRoleNavTab(activity, R.id.lichGiat, R.id.navWrapLichGiat, R.id.iconLichGiat, R.id.lichGiat2,
                R.drawable.ic_laundry_schedule_3d, isSchedule, "NV03");
        bindRoleNavTab(activity, R.id.hoSo, R.id.navWrapHoSo, R.id.iconHoSo, R.id.hoSo2,
                R.drawable.ic_laundry_handover_3d, isHandover, "NV06");
    }

    public static void bindAdminNav(Activity activity) {
        String key = screenKeyOf(activity);
        boolean isPartners = "AD02".equals(key) || "AD03".equals(key);
        boolean isOrders = "AD05".equals(key) || "AD06".equals(key) || "AD15".equals(key);
        boolean isGovernance = "AD04".equals(key) || "AD09".equals(key) || "AD10".equals(key) || "AD11".equals(key) || "AD12".equals(key);
        boolean isOverview = !isPartners && !isOrders && !isGovernance;

        bindRoleNavTab(activity, R.id.tongQuan, R.id.navWrapTongQuan, R.id.iconTongQuan, R.id.tongQuan2,
                R.drawable.ic_home_outline_gray, isOverview, "AD01");
        bindRoleNavTab(activity, R.id.doiTac, R.id.navWrapDoiTac, R.id.iconDoiTac, R.id.doiTac2,
                R.drawable.ic_people_group_filled, isPartners, "AD02");
        bindRoleNavTab(activity, R.id.don, R.id.navWrapDon, R.id.iconDon, R.id.don2,
                R.drawable.ic_receipt_gray, isOrders, "AD05");
        bindRoleNavTab(activity, R.id.quanTri, R.id.navWrapQuanTri, R.id.iconQuanTri, R.id.quanTri2,
                R.drawable.ic_shield_check_outline_gray, isGovernance, "AD04");
    }

    private static void bindRoleNavTab(
            Activity activity,
            @IdRes int tabId,
            @IdRes int wrapId,
            @IdRes int iconId,
            @IdRes int labelId,
            int iconRes,
            boolean selected,
            String targetScreen) {
        View tab = activity.findViewById(tabId);
        if (tab == null) return;

        View wrap = activity.findViewById(wrapId);
        View icon = activity.findViewById(iconId);
        TextView label = activity.findViewById(labelId);

        boolean isIllustratedIcon = iconRes == R.drawable.ic_laundry_work_tasks_3d
                || iconRes == R.drawable.ic_laundry_schedule_3d
                || iconRes == R.drawable.ic_laundry_handover_3d;
        if (icon != null) {
            icon.setBackgroundResource(iconRes);
            androidx.core.view.ViewCompat.setBackgroundTintList(icon,
                    isIllustratedIcon ? null : android.content.res.ColorStateList.valueOf(
                            activity.getColor(selected ? R.color.white : R.color.text_muted)));
        }
        if (wrap != null) {
            if (selected) {
                wrap.setBackgroundResource(R.drawable.bg_nav_icon_selected);
            } else {
                wrap.setBackground(null);
            }
        }
        if (label != null) {
            label.setTextColor(activity.getColor(selected ? R.color.brand_800 : R.color.text_muted));
            label.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(
                    activity, selected ? R.font.inter_semibold : R.font.inter_medium));
        }

        tab.setOnClickListener(v -> {
            if (selected && screenKeyOf(activity).equalsIgnoreCase(targetScreen)) {
                View scroll = activity.findViewById(R.id.contentScroll);
                if (scroll != null) scroll.scrollTo(0, 0);
            } else {
                openScreen(activity, targetScreen);
            }
        });
    }

    /**
     * Binds and synchronizes the 4-item floating bottom navigation bar with active state styling.
     *
     * @param activity     the current hosting activity
     * @param activeTabKey "HOME", "ORDERS", "NOTIFICATIONS", or "ACCOUNT"
     */
    public static void bindBottomNav(Activity activity, String activeTabKey) {
        bindNavItem(activity, R.id.navHome, R.string.nav_home, R.drawable.ic_nav_home,
                "HOME".equalsIgnoreCase(activeTabKey), "HOME");
        bindNavItem(activity, R.id.navOrders, R.string.nav_orders, R.drawable.ic_nav_orders,
                "ORDERS".equalsIgnoreCase(activeTabKey), "KH04");
        bindNavItem(activity, R.id.navNotifications, R.string.nav_notifications, R.drawable.ic_nav_notifications,
                "NOTIFICATIONS".equalsIgnoreCase(activeTabKey), "KH11");
        bindNavItem(activity, R.id.navAccount, R.string.nav_account, R.drawable.ic_nav_account,
                "ACCOUNT".equalsIgnoreCase(activeTabKey), "KH12");
    }

    private static void bindNavItem(Activity activity, int includeId, int labelRes, int iconRes, boolean selected, String target) {
        View item = activity.findViewById(includeId);
        if (item == null) return;
        TextView label = item.findViewById(R.id.navLabel);
        if (label != null) {
            label.setText(labelRes);
        }
        android.widget.ImageView icon = item.findViewById(R.id.navIcon);
        if (icon != null) {
            icon.setImageResource(iconRes);
        }
        View iconWrapper = item.findViewById(R.id.navIconWrapper);
        if (selected) {
            if (iconWrapper != null) {
                iconWrapper.setBackgroundResource(R.drawable.bg_nav_icon_selected);
            }
            if (label != null) {
                label.setTextColor(activity.getColor(R.color.brand_800));
            }
            if (icon != null) {
                icon.setColorFilter(activity.getColor(R.color.white));
            }
            item.setOnClickListener(v -> {
                View scroll = activity.findViewById(R.id.contentScroll);
                if (scroll != null) scroll.scrollTo(0, 0);
            });
        } else {
            if (iconWrapper != null) {
                iconWrapper.setBackground(null);
            }
            if (label != null) {
                label.setTextColor(activity.getColor(R.color.text_muted));
            }
            if (icon != null) {
                icon.setColorFilter(activity.getColor(R.color.text_muted));
            }
            item.setOnClickListener(v -> {
                if ("HOME".equalsIgnoreCase(target)) {
                    openHome(activity);
                } else {
                    Intent intent = intentFor(activity, target);
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                        activity.startActivity(intent);
                        if (!activity.getClass().equals(com.example.myapplication.feature.home.HomeActivity.class)) {
                            activity.finish();
                        }
                    }
                }
            });
        }
    }

    /**
     * Navigates back cleanly. If this is the task root, safely opens HomeActivity.
     */
    public static void navigateBack(Activity activity) {
        if (activity.isTaskRoot()) {
            openHome(activity);
        } else {
            activity.finish();
        }
    }

    /**
     * Opens HomeActivity with clear-top flags so the back stack remains tidy.
     */
    public static void openHome(Activity activity) {
        Intent intent = new Intent(activity, com.example.myapplication.feature.home.HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
        if (!activity.getClass().equals(com.example.myapplication.feature.home.HomeActivity.class)) {
            activity.finish();
        }
    }

    /**
     * Clears user session and logs out cleanly to Auth01Activity.
     */
    public static void logout(Activity activity) {
        com.example.myapplication.core.session.SessionManager.clear(activity);
        Intent intent = intentFor(activity, "AUTH01");
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(intent);
        }
        activity.finish();
    }

    /**
     * Opens a screen by its screen key (e.g. "KH01", "SP01", "AD01").
     */
    public static void openScreen(Activity activity, String screenKey) {
        if (screenKeyOf(activity).equalsIgnoreCase(screenKey)) {
            return;
        }
        Intent intent = intentFor(activity, screenKey);
        if (intent != null) {
            activity.startActivity(intent);
        }
    }

    /** Chặn phân quyền: chỉ vai trò cho phép mới ở lại màn hình, còn lại về AUTH01. */
    public static boolean requireRole(Activity activity, String... allowed) {
        // Đường dẫn kiểm thử tự động / chụp ảnh: bypass gate để dựng được màn hình.
        if (com.example.myapplication.BuildConfig.DEBUG && activity.getIntent() != null
                && activity.getIntent().getBooleanExtra(EXTRA_BYPASS_ROLE, false)) {
            return true;
        }
        String cur = com.example.myapplication.core.session.SessionManager.getRole(activity);
        for (String a : allowed) {
            com.example.myapplication.core.database.User sessionUser =
                    com.example.myapplication.core.database.AppDatabaseHelper.getInstance(activity).getUser(
                            com.example.myapplication.core.session.SessionManager.getUserId(activity));
            if (sessionUser != null && cur.equalsIgnoreCase(a) && cur.equalsIgnoreCase(sessionUser.role)) {
                String approval = com.example.myapplication.core.database.AppDatabaseHelper.getInstance(activity).getApprovalStatus(sessionUser.id);
                if (!"LOCKED".equals(approval) && !"DELETED".equals(approval)) return true;
            }
        }
        Intent intent = intentFor(activity, "AUTH01");
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            activity.startActivity(intent);
        }
        activity.finish();
        return false;
    }

    /** Extra dùng cho công cụ kiểm thử tự động (không dùng trong luồng thật). */
    public static final String EXTRA_BYPASS_ROLE = "debug_bypass_role";

    /**
     * Opens a specific screen of a role and records the role in the session.
     *
     * @param activity  hosting activity
     * @param role      role key (CUSTOMER, SHIPPER, SHOP, STAFF, ADMIN, AUTH, ECO)
     * @param screenKey screen to open, e.g. "SP13"
     */
    public static void openRoleScreen(Activity activity, String role, String screenKey) {
        com.example.myapplication.core.session.SessionManager.syncUserForRole(activity, role);
        openScreen(activity, screenKey);
    }

    /**
     * Opens entry screen for a specific role persona.
     * Đồng thời lưu vai trò vào Session để phân quyền toàn app.
     */
    public static void openRole(Activity activity, String role) {
        com.example.myapplication.core.session.SessionManager.syncUserForRole(activity, role);
        // Màn hạ cánh sau đăng nhập PHẢI khớp với Auth01Activity.signIn() — một nguồn duy nhất.
        // (shipper → trang chủ chuyến SP03, shop → tổng quan SHOP02, thay vì màn onboarding.)
        switch (role.toUpperCase()) {
            case "SHIPPER":
                openScreen(activity, "SP03");
                break;
            case "SHOP":
                openScreen(activity, "SHOP02");
                break;
            case "ADMIN":
                openScreen(activity, "AD01");
                break;
            case "AUTH":
                openScreen(activity, "AUTH01");
                break;
            case "ECO":
                openScreen(activity, "ECO01");
                break;
            case "CUSTOMER":
            default:
                openHome(activity);
                break;
        }
    }

    /**
     * Makes the given action open the next screen of the flow.
     *
     * @param activity the hosting activity
     * @param actionId id of the primary action view
     */
    public static void bindActions(Activity activity, @IdRes int actionId) {
        bindCommon(activity);
        View action = activity.findViewById(actionId);
        if (action == null) {
            return;
        }
        action.setOnClickListener(view -> {
            String next = nextScreen(screenKeyOf(activity));
            if (next == null) {
                return;
            }
            Intent intent = intentFor(activity, next);
            if (intent != null) {
                activity.startActivity(intent);
            }
        });
    }

    /**
     * Makes the given link go back to the previous screen of the flow.
     *
     * @param activity the hosting activity
     * @param backId id of the back link view
     */
    public static void bindBack(Activity activity, @IdRes int backId) {
        bindCommon(activity);
        View back = activity.findViewById(backId);
        if (back == null) {
            return;
        }
        back.setOnClickListener(view -> navigateBack(activity));
    }

    /** Bind a view to a screen action that is not part of the linear route. */
    public static void bindScreen(Activity activity, @IdRes int viewId, String screenKey) {
        View view = activity.findViewById(viewId);
        if (view != null) view.setOnClickListener(v -> openScreen(activity, screenKey));
    }

    /** The screen key of the activity, derived from its class name. */
    public static String screenKeyOf(Activity activity) {
        String name = activity.getClass().getSimpleName();
        if (name.endsWith("Activity")) {
            name = name.substring(0, name.length() - "Activity".length());
        }
        return name.toUpperCase();
    }

    /** The screen key that follows the given one in the flow. */
    public static String nextScreen(String key) {
        for (String[] route : ROUTES) {
            if (route[0].equals(key)) {
                return route[1];
            }
        }
        return null;
    }


    /** Builds an intent that opens the given screen. */
    public static Intent intentFor(Activity activity, String key) {
        if ("XANH_MAP".equalsIgnoreCase(key) || "MAP".equalsIgnoreCase(key)) {
            return new Intent(activity, com.example.myapplication.feature.customer.XanhMapActivity.class);
        }
        if ("SHIPPER_DIRECTIONS".equalsIgnoreCase(key)) {
            return new Intent(activity, com.example.myapplication.feature.shipper.ShipperDirectionsActivity.class);
        }
        String className = activityClass(key);
        if (className == null) {
            return null;
        }
        try {
            Class<?> target = Class.forName(className);
            return new Intent(activity, target);
        } catch (ClassNotFoundException error) {
            return null;
        }
    }

    /** Resolves the generated activity class of a screen key. */
    public static String activityClass(String key) {
        for (String[] entry : ACTIVITIES) {
            if (entry[0].equals(key)) {
                return entry[1];
            }
        }
        String simple = key.charAt(0)
                + key.substring(1).toLowerCase() + "Activity";
        return "com.example.myapplication.feature." + featureOf(key) + "."
                + simple;
    }

    /** Maps a screen prefix onto the Android package that holds its activity. */
    private static String featureOf(String key) {
        if (key == null || key.length() < 2) {
            return "misc";
        }
        String prefix = key.substring(0, 2).toUpperCase();
        switch (prefix) {
            case "AU":
                return "auth";
            case "KH":
                return "customer";
            case "SP":
                return "shipper";
            case "SH":
                return "shop";
            case "NV":
                return "staff";
            case "AD":
                return "admin";
            case "EC":
                return "ecosystem";
            default:
                return "misc";
        }
    }

    /** Sets the enabled state and alpha of a button-like view. */
    public static void setEnabled(TextView view, boolean enabled) {
        view.setEnabled(enabled);
        view.setAlpha(enabled ? 1f : 0.5f);
    }

    /** Binds an interactive Xanh SM segmented control (pill track + active dark teal pill). */
    public static void bindSegmentedBar(
            Activity activity,
            @IdRes int[] tabIds,
            @IdRes int[] textIds,
            int initialIndex,
            java.util.function.IntConsumer onSelect) {
        if (tabIds == null || textIds == null || tabIds.length != textIds.length) return;
        final int[] active = {initialIndex};
        Runnable apply = () -> {
            for (int i = 0; i < tabIds.length; i++) {
                View tab = activity.findViewById(tabIds[i]);
                TextView tv = activity.findViewById(textIds[i]);
                boolean sel = (i == active[0]);
                if (tab != null) {
                    if (sel) {
                        tab.setBackgroundResource(R.drawable.bg_teal_dark_r13);
                    } else {
                        tab.setBackground(null);
                    }
                }
                if (tv != null) {
                    tv.setTextColor(activity.getColor(sel ? R.color.white : R.color.text_tertiary));
                    tv.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(
                            activity, sel ? R.font.inter_semibold : R.font.inter_medium));
                }
            }
        };
        apply.run();
        for (int i = 0; i < tabIds.length; i++) {
            final int idx = i;
            View tab = activity.findViewById(tabIds[i]);
            if (tab != null) {
                tab.setOnClickListener(v -> {
                    if (active[0] != idx) {
                        active[0] = idx;
                        apply.run();
                    }
                    if (onSelect != null) {
                        onSelect.accept(idx);
                    }
                });
            }
        }
    }

    /** Shows a lightweight informational toast when a secondary pill/action is tapped. */
    public static void bindToast(Activity activity, @IdRes int viewId, String message) {
        View view = activity.findViewById(viewId);
        if (view != null) {
            view.setOnClickListener(v ->
                    android.widget.Toast.makeText(activity, message, android.widget.Toast.LENGTH_SHORT).show());
        }
    }
}
