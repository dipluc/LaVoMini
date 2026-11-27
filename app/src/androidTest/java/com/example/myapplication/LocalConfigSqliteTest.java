package com.example.myapplication;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.example.myapplication.core.session.OperatingConfigStore;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class LocalConfigSqliteTest {
    private void adminCommit(SQLiteDatabase db, int fee, int share, String areas, String slots) throws Exception {
        org.json.JSONObject j = new org.json.JSONObject();
        j.put("baseFee", fee); j.put("baseKm", 3); j.put("extraKmFee", 4000);
        j.put("commission", 12); j.put("shipper", share); j.put("areas", areas); j.put("slots", slots);
        ContentValues row = new ContentValues(); row.put("id", 1); row.put("value", j.toString());
        assertTrue(db.insertWithOnConflict("operating_config", null, row, SQLiteDatabase.CONFLICT_REPLACE) > 0);
    }
    @Test public void sharedReadersSeeCommittedChangesAndReopenPreservesThem() throws Exception {
        File directory = InstrumentationRegistry.getInstrumentation().getTargetContext().getCacheDir();
        if (!directory.exists()) assertTrue(directory.mkdirs());
        File file = File.createTempFile("config-test-", ".db", directory);
        try {
            try (SQLiteDatabase admin = SQLiteDatabase.openOrCreateDatabase(file, null);
                 SQLiteDatabase customer = SQLiteDatabase.openOrCreateDatabase(file, null)) {
                OperatingConfigStore.ensure(admin);
                adminCommit(admin, 15000, 80, "", "08-10,10-12,14-16,18-20");
                assertEquals(15000, OperatingConfigStore.load(customer).fee(2));
                OperatingConfigStore.snapshotRates(admin, 101);
                adminCommit(admin, 22000, 70, "Thủ Đức", "07-09,09-11,13-15,17-19");
                assertEquals(22000, OperatingConfigStore.load(customer).fee(2));
                assertEquals(26000, OperatingConfigStore.load(customer).fee(3.5));
                assertTrue(OperatingConfigStore.load(customer).serves("Thủ Đức"));
                assertFalse(OperatingConfigStore.load(customer).serves("Tân Bình"));
                assertEquals(7, OperatingConfigStore.load(customer).parseSlots()[0][0]);
                OperatingConfigStore.snapshotRates(customer, 102);
                assertEquals(80, OperatingConfigStore.rates(customer, 101)[1]);
                assertEquals(70, OperatingConfigStore.rates(customer, 102)[1]);
                // Re-reading an old order never replaces its original revenue share.
                OperatingConfigStore.snapshotRates(admin, 101);
                assertEquals(80, OperatingConfigStore.rates(customer, 101)[1]);
            }
            try (SQLiteDatabase reopened = SQLiteDatabase.openOrCreateDatabase(file, null)) {
                assertEquals(22000, OperatingConfigStore.load(reopened).baseFee);
                assertEquals(70, OperatingConfigStore.rates(reopened, 102)[1]);
            }
        } finally { SQLiteDatabase.deleteDatabase(file); }
    }
}
