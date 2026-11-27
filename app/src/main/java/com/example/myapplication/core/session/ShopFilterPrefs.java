package com.example.myapplication.core.session;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.myapplication.core.database.Shop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Lưu trạng thái bộ lọc shop, kiểu sắp xếp, tiệm đang chọn và dịch vụ chọn nhanh từ Trang chủ.
 */
public final class ShopFilterPrefs {

    private static final String PREF_NAME = "giathub_home_state";

    private static final String KEY_SERVICE = "filter_service";
    private static final String KEY_PRICE = "filter_price";
    private static final String KEY_DISTANCE = "filter_distance_km";
    private static final String KEY_RATING = "filter_min_rating";
    private static final String KEY_ONLY_OPEN = "filter_only_open";
    private static final String KEY_SORT = "filter_sort";
    private static final String KEY_SELECTED_SHOP_ID = "selected_shop_id";
    private static final String KEY_SELECTED_SERVICE = "selected_service_preset";

    public static final String SERVICE_ALL = "ALL";
    public static final String SERVICE_WASH_DRY = "WASH_DRY";
    public static final String SERVICE_IRON = "IRON";
    public static final String SERVICE_BEDDING = "BEDDING";

    public static final String PRICE_ALL = "ALL";
    public static final String PRICE_UNDER_20K = "UNDER_20K";
    public static final String PRICE_20_30K = "20_30K";

    public static final String SORT_TOP_RATED = "TOP_RATED";
    public static final String SORT_NEAREST = "NEAREST";
    public static final String SORT_LOWEST_PRICE = "LOWEST_PRICE";

    private ShopFilterPrefs() {}

    public static class FilterState {
        public String service = SERVICE_ALL;
        public String priceRange = PRICE_ALL;
        public float maxDistanceKm = 0f; // 0 = không giới hạn
        public float minRating = 0f;     // 0 = tất cả
        public boolean onlyOpen = true;
        public String sortMode = SORT_TOP_RATED;

        public boolean hasCustomFilter() {
            return !SERVICE_ALL.equals(service)
                    || !PRICE_ALL.equals(priceRange)
                    || maxDistanceKm > 0f
                    || minRating > 0f
                    || !onlyOpen
                    || SORT_LOWEST_PRICE.equals(sortMode);
        }

        public int activeRuleCount() {
            int count = 0;
            if (!SERVICE_ALL.equals(service)) count++;
            if (!PRICE_ALL.equals(priceRange)) count++;
            if (maxDistanceKm > 0f) count++;
            if (minRating > 0f) count++;
            if (!onlyOpen) count++;
            if (SORT_LOWEST_PRICE.equals(sortMode)) count++;
            return count;
        }
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREF_NAME + "_" + SessionManager.getUserId(ctx), Context.MODE_PRIVATE);
    }

    public static FilterState load(Context ctx) {
        SharedPreferences p = prefs(ctx);
        FilterState s = new FilterState();
        s.service = p.getString(KEY_SERVICE, SERVICE_ALL);
        s.priceRange = p.getString(KEY_PRICE, PRICE_ALL);
        s.maxDistanceKm = p.getFloat(KEY_DISTANCE, 0f);
        s.minRating = p.getFloat(KEY_RATING, 0f);
        s.onlyOpen = p.getBoolean(KEY_ONLY_OPEN, true);
        s.sortMode = p.getString(KEY_SORT, SORT_TOP_RATED);
        return s;
    }

    public static void save(Context ctx, FilterState s) {
        prefs(ctx).edit()
                .putString(KEY_SERVICE, s.service)
                .putString(KEY_PRICE, s.priceRange)
                .putFloat(KEY_DISTANCE, s.maxDistanceKm)
                .putFloat(KEY_RATING, s.minRating)
                .putBoolean(KEY_ONLY_OPEN, s.onlyOpen)
                .putString(KEY_SORT, s.sortMode)
                .apply();
    }

    public static void reset(Context ctx) {
        FilterState s = new FilterState();
        save(ctx, s);
    }

    public static void setSortAndOpen(Context ctx, boolean onlyOpen, String sortMode) {
        FilterState s = load(ctx);
        s.onlyOpen = onlyOpen;
        s.sortMode = sortMode;
        save(ctx, s);
    }

    public static List<Shop> apply(List<Shop> source, FilterState filter) {
        List<Shop> out = new ArrayList<>();
        if (source == null) return out;

        for (Shop shop : source) {
            if (filter.onlyOpen && !"OPEN".equalsIgnoreCase(shop.status)) {
                continue;
            }
            if (!matchesService(shop, filter.service)) {
                continue;
            }
            if (PRICE_UNDER_20K.equals(filter.priceRange) && shop.pricePerKg >= 20000) {
                continue;
            }
            if (PRICE_20_30K.equals(filter.priceRange)
                    && (shop.pricePerKg < 20000 || shop.pricePerKg > 30000)) {
                continue;
            }
            if (filter.maxDistanceKm > 0f && shop.distanceKm > filter.maxDistanceKm) {
                continue;
            }
            if (filter.minRating > 0f && shop.rating < filter.minRating) {
                continue;
            }
            out.add(shop);
        }

        Comparator<Shop> comparator;
        if (SORT_TOP_RATED.equals(filter.sortMode)) {
            comparator = (a, b) -> {
                int cmp = Double.compare(b.rating, a.rating);
                return cmp != 0 ? cmp : Double.compare(a.distanceKm, b.distanceKm);
            };
        } else if (SORT_LOWEST_PRICE.equals(filter.sortMode)) {
            comparator = (a, b) -> {
                int cmp = Integer.compare(a.pricePerKg, b.pricePerKg);
                return cmp != 0 ? cmp : Double.compare(a.distanceKm, b.distanceKm);
            };
        } else {
            comparator = (a, b) -> Double.compare(a.distanceKm, b.distanceKm);
        }
        Collections.sort(out, comparator);
        return out;
    }

    public static boolean matchesService(Shop shop, String serviceKey) {
        if (serviceKey == null || SERVICE_ALL.equals(serviceKey)) return true;
        String text = shop.servicesList == null ? "" : shop.servicesList.toLowerCase(Locale.ROOT);
        if (SERVICE_WASH_DRY.equals(serviceKey)) {
            return text.contains("giặt sấy") || text.contains("giặt") || text.contains("sinh học");
        }
        if (SERVICE_IRON.equals(serviceKey)) {
            return text.contains("giặt hấp") || text.contains("hấp")
                    || text.contains("giặt khô") || text.contains("là hơi") || text.contains("vest");
        }
        if (SERVICE_BEDDING.equals(serviceKey)) {
            return text.contains("chăn") || text.contains("ga")
                    || text.contains("mền") || text.contains("nệm") || text.contains("rèm");
        }
        return true;
    }

    public static void setSelectedShopId(Context ctx, int shopId) {
        prefs(ctx).edit().putInt(KEY_SELECTED_SHOP_ID, shopId).apply();
    }

    public static int getSelectedShopId(Context ctx) {
        return prefs(ctx).getInt(KEY_SELECTED_SHOP_ID, 1);
    }

    public static void setSelectedServicePreset(Context ctx, String servicePreset) {
        prefs(ctx).edit().putString(KEY_SELECTED_SERVICE,
                servicePreset == null ? "" : servicePreset).apply();
    }

    public static String getSelectedServicePreset(Context ctx) {
        return prefs(ctx).getString(KEY_SELECTED_SERVICE, "");
    }

    private static final String KEY_DRAFT_WASH_KG = "draft_wash_kg";
    private static final String KEY_DRAFT_IRON_COUNT = "draft_iron_count";
    private static final String KEY_DRAFT_BEDDING_COUNT = "draft_bedding_count";
    private static final String KEY_DRAFT_WASH_PRICE = "draft_wash_price";

    public static class DraftOrder {
        public int washKg = 0;
        public int ironCount = 0;
        public int beddingCount = 0;
        public int washPricePerKg = 18000;
        public int ironPricePerItem = 35000;
        public int beddingPricePerItem = 60000;

        public int getWashTotal() {
            return Math.max(0, washKg) * washPricePerKg;
        }

        public int getIronTotal() {
            return Math.max(0, ironCount) * ironPricePerItem;
        }

        public int getBeddingTotal() {
            return Math.max(0, beddingCount) * beddingPricePerItem;
        }

        public int getSelectedTypeCount() {
            int count = 0;
            if (washKg > 0) count++;
            if (ironCount > 0) count++;
            if (beddingCount > 0) count++;
            return count;
        }

        public int getLaundrySubtotal() {
            return getWashTotal() + getIronTotal() + getBeddingTotal();
        }

        public double getEstimatedWeightKg() {
            double w = washKg + (ironCount * 0.5) + (beddingCount * 2.0);
            return w > 0 ? w : 1.0;
        }

        public String buildServiceSummary() {
            List<String> parts = new ArrayList<>();
            if (washKg > 0) parts.add("Giặt sấy (" + washKg + " kg)");
            if (ironCount > 0) parts.add("Giặt hấp (" + ironCount + " áo)");
            if (beddingCount > 0) parts.add("Chăn ga (" + beddingCount + " món)");
            if (parts.isEmpty()) return "Giặt sấy thường";
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.size(); i++) {
                if (i > 0) sb.append(" + ");
                sb.append(parts.get(i));
            }
            return sb.toString();
        }
    }

    public static void saveDraftOrder(Context ctx, int washKg, int ironCount,
                                      int beddingCount, int washPricePerKg) {
        prefs(ctx).edit()
                .putInt(KEY_DRAFT_WASH_KG, Math.max(0, washKg))
                .putInt(KEY_DRAFT_IRON_COUNT, Math.max(0, ironCount))
                .putInt(KEY_DRAFT_BEDDING_COUNT, Math.max(0, beddingCount))
                .putInt(KEY_DRAFT_WASH_PRICE, washPricePerKg > 0 ? washPricePerKg : 18000)
                .apply();
    }

    public static DraftOrder loadDraftOrder(Context ctx) {
        SharedPreferences p = prefs(ctx);
        DraftOrder d = new DraftOrder();
        d.washKg = p.getInt(KEY_DRAFT_WASH_KG, 0);
        d.ironCount = p.getInt(KEY_DRAFT_IRON_COUNT, 0);
        d.beddingCount = p.getInt(KEY_DRAFT_BEDDING_COUNT, 0);
        d.washPricePerKg = p.getInt(KEY_DRAFT_WASH_PRICE, 18000);
        return d;
    }
}
