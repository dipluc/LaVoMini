package com.example.myapplication;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.myapplication.core.session.SessionManager;
import com.example.myapplication.core.session.ShopFilterPrefs;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class DraftIsolationTest {
    @Test public void switchingAccountsDoesNotShareCartOrSelectedShop() {
        Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String prefix = "audit_" + System.nanoTime() + "_";
        Set<String> files = new HashSet<>();
        Context isolated = new ContextWrapper(base) {
            @Override public SharedPreferences getSharedPreferences(String name, int mode) {
                files.add(prefix + name);
                return base.getSharedPreferences(prefix + name, mode);
            }
        };
        try {
            SessionManager.setUserId(isolated, 101);
            ShopFilterPrefs.setSelectedShopId(isolated, 11);
            ShopFilterPrefs.saveDraftOrder(isolated, 3, 2, 0, 20000);
            SessionManager.setUserId(isolated, 102);
            assertEquals(0, ShopFilterPrefs.loadDraftOrder(isolated).getSelectedTypeCount());
            assertNotEquals(11, ShopFilterPrefs.getSelectedShopId(isolated));
            ShopFilterPrefs.setSelectedShopId(isolated, 22);
            ShopFilterPrefs.saveDraftOrder(isolated, 1, 0, 0, 18000);
            SessionManager.setUserId(isolated, 101);
            assertEquals(11, ShopFilterPrefs.getSelectedShopId(isolated));
            assertEquals(3, ShopFilterPrefs.loadDraftOrder(isolated).washKg);
            assertEquals(2, ShopFilterPrefs.loadDraftOrder(isolated).ironCount);
        } finally {
            for (String file : files) base.deleteSharedPreferences(file);
        }
    }
}
