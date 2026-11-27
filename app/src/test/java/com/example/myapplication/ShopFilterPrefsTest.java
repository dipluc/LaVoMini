package com.example.myapplication;

import com.example.myapplication.core.database.Shop;
import com.example.myapplication.core.session.ShopFilterPrefs;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ShopFilterPrefsTest {

    private List<Shop> sampleShops() {
        return Arrays.asList(
                new Shop(1, "Giặt Sạch 24h", "12 Nguyễn Gia Trí", "0281", 4.9, 128, 18000, 0.8, "OPEN", 10.8, 106.7, "Giặt sấy, Giặt hấp, Chăn ga"),
                new Shop(2, "Giặt Sấy Sinh Viên D2", "45 D2", "0282", 4.7, 215, 15000, 0.4, "OPEN", 10.8, 106.7, "Giặt sấy, Giặt nhanh 2h"),
                new Shop(3, "Wash & Dry Landmark", "720A ĐBP", "0283", 5.0, 88, 22000, 1.5, "OPEN", 10.8, 106.7, "Giặt hấp vest, Giặt khô, Là hơi"),
                new Shop(4, "Tiệm Giặt Cỏ May", "88 Xô Viết Nghệ Tĩnh", "0284", 4.6, 54, 17000, 2.2, "CLOSED", 10.8, 106.7, "Giặt sấy, Chăn ga")
        );
    }

    @Test
    public void defaultFilter_returnsOnlyOpenSortedByTopRated() {
        ShopFilterPrefs.FilterState filter = new ShopFilterPrefs.FilterState();
        List<Shop> result = ShopFilterPrefs.apply(sampleShops(), filter);
        assertEquals(3, result.size());
        assertEquals("Wash & Dry Landmark", result.get(0).name);
        assertEquals("Giặt Sạch 24h", result.get(1).name);
        assertEquals("Giặt Sấy Sinh Viên D2", result.get(2).name);
        assertFalse(filter.hasCustomFilter());
    }

    @Test
    public void nearestSort_ordersByAscendingDistance() {
        ShopFilterPrefs.FilterState filter = new ShopFilterPrefs.FilterState();
        filter.sortMode = ShopFilterPrefs.SORT_NEAREST;
        List<Shop> result = ShopFilterPrefs.apply(sampleShops(), filter);
        assertEquals("Giặt Sấy Sinh Viên D2", result.get(0).name);
        assertEquals("Giặt Sạch 24h", result.get(1).name);
        assertEquals("Wash & Dry Landmark", result.get(2).name);
    }

    @Test
    public void beddingAndIncludeClosed_matchesBothBeddingShops() {
        ShopFilterPrefs.FilterState filter = new ShopFilterPrefs.FilterState();
        filter.service = ShopFilterPrefs.SERVICE_BEDDING;
        filter.onlyOpen = false;
        List<Shop> result = ShopFilterPrefs.apply(sampleShops(), filter);
        assertEquals(2, result.size());
        assertEquals("Giặt Sạch 24h", result.get(0).name);
        assertEquals("Tiệm Giặt Cỏ May", result.get(1).name);
        assertTrue(filter.hasCustomFilter());
        assertEquals(2, filter.activeRuleCount());
    }

    @Test
    public void priceAndDistanceFilter_narrowsCorrectly() {
        ShopFilterPrefs.FilterState filter = new ShopFilterPrefs.FilterState();
        filter.priceRange = ShopFilterPrefs.PRICE_UNDER_20K;
        filter.maxDistanceKm = 0.5f;
        filter.sortMode = ShopFilterPrefs.SORT_LOWEST_PRICE;
        List<Shop> result = ShopFilterPrefs.apply(sampleShops(), filter);
        assertEquals(1, result.size());
        assertEquals(2, result.get(0).id);
    }

    @Test
    public void draftOrder_calculatesSubtotalWeightAndSummary() {
        ShopFilterPrefs.DraftOrder draft = new ShopFilterPrefs.DraftOrder();
        draft.washPricePerKg = 15000;
        draft.washKg = 4;
        draft.ironCount = 2;
        draft.beddingCount = 1;

        assertEquals(3, draft.getSelectedTypeCount());
        assertEquals(60000 + 70000 + 60000, draft.getLaundrySubtotal());
        assertEquals(7.0, draft.getEstimatedWeightKg(), 0.01);
        assertTrue(draft.buildServiceSummary().contains("4 kg"));
        assertTrue(draft.buildServiceSummary().contains("2 áo"));
        assertTrue(draft.buildServiceSummary().contains("1 món"));
    }
}
