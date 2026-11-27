package com.example.myapplication;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.ContentValues;
import android.database.DatabaseErrorHandler;
import android.database.sqlite.SQLiteDatabase;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.myapplication.core.database.AppDatabaseHelper;
import com.example.myapplication.core.database.OrderFlow;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import java.lang.reflect.Constructor;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class OrderLifecycleSqliteTest {
    @Test public void customerShopShipperLifecycleAndUserIsolation() throws Exception {
        Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
        File file = File.createTempFile("audit-orders-", ".db", base.getCacheDir());
        Context isolated = new ContextWrapper(base) {
            @Override public Context getApplicationContext() { return this; }
            @Override public File getDatabasePath(String name) { return file; }
            @Override public SQLiteDatabase openOrCreateDatabase(String name, int mode, SQLiteDatabase.CursorFactory factory) {
                return SQLiteDatabase.openOrCreateDatabase(file, factory);
            }
            @Override public SQLiteDatabase openOrCreateDatabase(String name, int mode, SQLiteDatabase.CursorFactory factory, DatabaseErrorHandler handler) {
                return SQLiteDatabase.openOrCreateDatabase(file.getPath(), factory, handler);
            }
        };
        Constructor<AppDatabaseHelper> constructor = AppDatabaseHelper.class.getDeclaredConstructor(Context.class);
        constructor.setAccessible(true);
        AppDatabaseHelper helper = constructor.newInstance(isolated);
        try {
            int customer = (int) helper.registerUser("audit_a", "Audit A", "0900000001", "a@audit.invalid", "audit-only-password", "CUSTOMER", "");
            int other = (int) helper.registerUser("audit_b", "Audit B", "0900000002", "b@audit.invalid", "audit-only-password", "CUSTOMER", "");
            assertTrue(customer > 0); assertTrue(other > 0);
            assertEquals("", helper.getUser(customer).defaultAddress);
            ContentValues shop = new ContentValues();
            shop.put("name", "Audit shop"); shop.put("status", "OPEN"); shop.put("phone", "0900000003");
            int shopId = (int) helper.getWritableDatabase().insertOrThrow("shops", null, shop);
            long orderId = helper.insertNewOrder(customer, shopId, "Audit shop", "Giặt sấy", 2,
                    66000, 30000, "Audit pickup", "Audit return", "Tiền mặt (COD)", "", "", "");
            assertTrue(orderId > 0);
            assertEquals(1, helper.getOrdersByUserAndStatus(customer, "PENDING").size());
            assertTrue(helper.getOrdersByUserAndStatus(other, "PENDING").isEmpty());
            assertTrue(helper.getOrdersByUserAndStatus(-1, "PENDING").isEmpty());
            assertFalse(helper.advanceOrder((int) orderId, OrderFlow.DONE, "ADMIN").ok);
            assertFalse(helper.advanceOrder((int) orderId, OrderFlow.PICKED_UP, "SHIPPER").ok);
            String[] actors = {"SHOP","SHIPPER","SHIPPER","SHOP","SHOP","SHOP","SHIPPER","SHIPPER"};
            for (int i = 0; i < actors.length; i++) {
                assertTrue(helper.advanceOrder((int) orderId, OrderFlow.STEPS[i + 1], actors[i]).message,
                        helper.getOrderById((int) orderId).stage.equals(OrderFlow.STEPS[i + 1]));
                assertEquals(OrderFlow.statusOf(OrderFlow.STEPS[i + 1]), helper.getOrderById((int) orderId).status);
            }
            assertEquals(1, helper.getOrdersByUserAndStatus(customer, "COMPLETED").size());
            assertFalse(helper.advanceOrder((int) orderId, OrderFlow.NEW, "ADMIN").ok);
        } finally {
            helper.close();
            SQLiteDatabase.deleteDatabase(file);
        }
    }
}
