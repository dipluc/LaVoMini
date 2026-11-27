package com.example.myapplication.core.session;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.example.myapplication.core.database.AppDatabaseHelper;
import org.json.JSONObject;

/** Local database source for admin settings and immutable order revenue shares. */
public final class OperatingConfigStore {
    private OperatingConfigStore() {}
    private static SQLiteDatabase database(Context context) {
        SQLiteDatabase db = AppDatabaseHelper.getInstance(context).getWritableDatabase();
        ensure(db);
        return db;
    }
    public static void ensure(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS operating_config (id INTEGER PRIMARY KEY, value TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS order_rates (id INTEGER PRIMARY KEY, commission INTEGER NOT NULL, shipper INTEGER NOT NULL)");
    }
    public static String revision(Context context) {
        try (Cursor row = database(context).rawQuery("SELECT value FROM operating_config WHERE id=1", null)) {
            return row.moveToFirst() ? row.getString(0) : "";
        }
    }
    public static int shipperEarnings(Context context, com.example.myapplication.core.database.Order order) {
        return (int) Math.round(order.deliveryFee * rates(context, order.id)[1] / 100d);
    }
    public static OperatingConfig load(Context context) { return load(database(context)); }
    public static OperatingConfig load(SQLiteDatabase db) {
        ensure(db);
        OperatingConfig c = new OperatingConfig();
        try (Cursor row = db.rawQuery("SELECT value FROM operating_config WHERE id=1", null)) {
            if (row.moveToFirst()) {
                JSONObject j = new JSONObject(row.getString(0));
                c.baseFee = j.getInt("baseFee"); c.baseKm = j.getInt("baseKm");
                c.extraKmFee = j.getInt("extraKmFee"); c.commissionPercent = j.getInt("commission");
                c.shipperPercent = j.getInt("shipper"); c.areas = j.getString("areas"); c.slots = j.getString("slots");
                c.validate();
            }
        } catch (org.json.JSONException e) { throw new IllegalStateException("Cấu hình lưu không hợp lệ", e); }
        return c;
    }
    public static boolean isSaved(Context context) {
        try (Cursor row = database(context).rawQuery("SELECT id FROM operating_config WHERE id=1", null)) {
            return row.moveToFirst();
        }
    }
    public static void save(Context context, OperatingConfig c) {
        if (!"ADMIN".equals(SessionManager.getRole(context))) throw new SecurityException("Chỉ quản trị viên được lưu cấu hình");
        c.validate();
        SQLiteDatabase db = database(context);
        db.beginTransaction();
        try {
            JSONObject j = new JSONObject();
            j.put("baseFee", c.baseFee); j.put("baseKm", c.baseKm); j.put("extraKmFee", c.extraKmFee);
            j.put("commission", c.commissionPercent); j.put("shipper", c.shipperPercent);
            j.put("areas", c.areas); j.put("slots", c.slots);
            String before = "";
            try (Cursor row = db.rawQuery("SELECT value FROM operating_config WHERE id=1", null)) {
                if (row.moveToFirst()) before = row.getString(0);
            }
            ContentValues cv = new ContentValues(); cv.put("id", 1); cv.put("value", j.toString());
            if (db.insertWithOnConflict("operating_config", null, cv, SQLiteDatabase.CONFLICT_REPLACE) < 0)
                throw new IllegalStateException("Không ghi được cấu hình");
            AppDatabaseHelper.getInstance(context).addAdminLog("CONFIG", "Cập nhật phí và khu vực",
                    "Trước: " + (before.isEmpty() ? "Mặc định" : before) + "\nSau: " + j);
            db.setTransactionSuccessful();
        } catch (org.json.JSONException e) { throw new IllegalStateException(e); }
        finally { db.endTransaction(); }
    }
    public static void snapshotRates(SQLiteDatabase db, long orderId) {
        OperatingConfig c = load(db);
        ContentValues cv = new ContentValues(); cv.put("id", orderId);
        cv.put("commission", c.commissionPercent); cv.put("shipper", c.shipperPercent);
        db.insertWithOnConflict("order_rates", null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }
    public static int[] rates(Context context, int orderId) { return rates(database(context), orderId); }
    public static int[] rates(SQLiteDatabase db, int orderId) {
        ensure(db);
        try (Cursor row = db.rawQuery("SELECT commission,shipper FROM order_rates WHERE id=?", new String[]{String.valueOf(orderId)})) {
            if (row.moveToFirst()) return new int[]{row.getInt(0), row.getInt(1)};
        }
        // Legacy orders were created under the former fixed 12% / 80% policy.
        return new int[]{12, 80};
    }
}
