package com.example.myapplication;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

/** TEMPORARY: validate the FINAL published SQL, verbatim. */
@RunWith(AndroidJUnit4.class)
public class SqliteFinalSqlTest {

    private void log(String s) {
        android.util.Log.i("FINAL", s);
    }

    // cos(10.79480 deg) = 0.98230425
    private static final double COS_LAT = 0.98230425;

    @Test
    public void finalSql() {
        SQLiteDatabase db = SQLiteDatabase.create(null);
        db.execSQL("CREATE TABLE shops (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, address TEXT, "
                + "phone TEXT, rating REAL, review_count INTEGER, price_per_kg INTEGER, distance_km REAL, "
                + "status TEXT, latitude REAL, longitude REAL, services_list TEXT, search_key TEXT, "
                + "owner_user_id INTEGER, seed_key TEXT)");
        db.execSQL("CREATE INDEX idx_shops_latlon ON shops(latitude, longitude)");
        db.execSQL("CREATE INDEX idx_shops_dist ON shops(distance_km)");

        String ins = "INSERT INTO shops(name,address,phone,rating,review_count,price_per_kg,distance_km,"
                + "status,latitude,longitude,services_list,search_key,owner_user_id,seed_key) "
                + "VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        db.execSQL(ins, new Object[]{"A", "613 Au Co", "028", 4.9, 128, 18000, 0.0, "OPEN",
                10.79480, 106.72050, "Giat say", "a", 3, "shop:a"});
        db.execSQL(ins, new Object[]{"B", "605 Au Co", "028", 4.8, 96, 20000, 0.064, "OPEN",
                10.79510, 106.72000, "Giat hap", "b", 4, "shop:b"});
        db.execSQL(ins, new Object[]{"C", "621 Au Co", "028", 4.8, 214, 16000, 0.006, "OPEN",
                10.79475, 106.72052, "Giat say", "c", 5, "shop:c"});
        db.execSQL(ins, new Object[]{"D", "99 Cu", "028", 4.0, 10, 30000, 10.6, "CLOSED",
                10.85000, 106.80000, "Khac", "d", 6, "shop:d"});

        double lat = 10.79480, lon = 106.72050;
        double radiusM = 1500.0;
        double dLat = radiusM / 111320.0;
        double dLon = radiusM / (111320.0 * Math.cos(Math.toRadians(lat)));
        double minLat = lat - dLat, maxLat = lat + dLat;
        double minLon = lon - dLon, maxLon = lon + dLon;

        // FINAL SQL 1: nearest-N, bbox prefilter, bound-param proxy in the SELECT list.
        String d2 = "((latitude - ?) * 111320.0) * ((latitude - ?) * 111320.0)"
                + " + ((longitude - ?) * 111320.0 * " + COS_LAT + ") * ((longitude - ?) * 111320.0 * " + COS_LAT + ")";
        try {
            Cursor c = db.rawQuery(
                    "SELECT id, name, (" + d2 + ") AS d2 FROM shops "
                            + "WHERE latitude BETWEEN ? AND ? AND longitude BETWEEN ? AND ? "
                            + "AND (? = 0 OR status = 'OPEN') "
                            + "ORDER BY d2 ASC, id ASC LIMIT ? OFFSET ?",
                    new String[]{String.valueOf(lat), String.valueOf(lat), String.valueOf(lon),
                            String.valueOf(lon), String.valueOf(minLat), String.valueOf(maxLat),
                            String.valueOf(minLon), String.valueOf(maxLon),
                            "1", "3", "0"});
            StringBuilder sb = new StringBuilder("FINAL1 nearest-N(onlyOpen,limit3): ");
            while (c.moveToNext()) sb.append(c.getString(1)).append(" ");
            log(sb.toString());
            c.close();
        } catch (Throwable t) {
            log("FAIL FINAL1 => " + t.getMessage());
        }

        // FINAL SQL 2: radius filter on the derived distance_km column (indexed).
        try {
            Cursor c = db.rawQuery(
                    "SELECT id, name, distance_km FROM shops WHERE distance_km <= ? "
                            + "ORDER BY distance_km ASC, id ASC",
                    new String[]{"1.5"});
            StringBuilder sb = new StringBuilder("FINAL2 radius(derived col): ");
            while (c.moveToNext()) sb.append(c.getString(1)).append(" ");
            log(sb.toString());
            c.close();
            Cursor p = db.rawQuery("EXPLAIN QUERY PLAN SELECT id FROM shops WHERE distance_km <= ? "
                    + "ORDER BY distance_km ASC", new String[]{"1.5"});
            while (p.moveToNext()) log("PLAN2 => " + p.getString(p.getColumnCount() - 1));
            p.close();
        } catch (Throwable t) {
            log("FAIL FINAL2 => " + t.getMessage());
        }

        // FINAL SQL 3: radius on the proxy expression -- text param vs CAST.
        try {
            Cursor bad = db.rawQuery("SELECT name FROM shops WHERE (" + d2 + ") <= ?",
                    new String[]{String.valueOf(lat), String.valueOf(lat), String.valueOf(lon),
                            String.valueOf(lon), String.valueOf((1000.0 + 5.0) * (1000.0 + 5.0))});
            int nBad = 0;
            while (bad.moveToNext()) nBad++;
            bad.close();
            log("FINAL3a text-param rows = " + nBad + " (WRONG: text sorts after real)");

            Cursor good = db.rawQuery("SELECT name FROM shops WHERE (" + d2 + ") <= CAST(? AS REAL)",
                    new String[]{String.valueOf(lat), String.valueOf(lat), String.valueOf(lon),
                            String.valueOf(lon), String.valueOf((1000.0 + 5.0) * (1000.0 + 5.0))});
            StringBuilder sg = new StringBuilder("FINAL3b cast-param rows: ");
            int nGood = 0;
            while (good.moveToNext()) { nGood++; sg.append(good.getString(0)).append(" "); }
            good.close();
            log(sg + "count=" + nGood + " (expect 3)");
        } catch (Throwable t) {
            log("FAIL FINAL3 => " + t.getMessage());
        }

        // FINAL SQL 4: the three sort modes.
        String[] sorts = new String[]{
                "ORDER BY rating DESC, distance_km ASC, id ASC",
                "ORDER BY distance_km ASC, id ASC",
                "ORDER BY price_per_kg ASC, distance_km ASC, id ASC"};
        String[] names = new String[]{"TOP_RATED", "NEAREST", "LOWEST_PRICE"};
        for (int i = 0; i < sorts.length; i++) {
            try {
                Cursor c = db.rawQuery("SELECT name FROM shops WHERE status='OPEN' " + sorts[i], null);
                StringBuilder sb = new StringBuilder("FINAL4 " + names[i] + ": ");
                while (c.moveToNext()) sb.append(c.getString(0)).append(" ");
                log(sb.toString());
                c.close();
            } catch (Throwable t) {
                log("FAIL FINAL4 " + names[i] + " => " + t.getMessage());
            }
        }

        // FINAL SQL 5: API-24-safe upsert -- UPDATE-if-present then INSERT-if-missing.
        try {
            ContentValues upd = new ContentValues();
            upd.put("address", "613 Au Co P13");
            int updated = db.update("shops", upd, "seed_key = ?", new String[]{"shop:a"});
            log("FINAL5 UPDATE-by-seed_key rows = " + updated + " (expect 1)");

            ContentValues insv = new ContentValues();
            insv.put("name", "A2");
            insv.put("seed_key", "shop:a2");
            insv.put("address", "x");
            insv.put("phone", "y");
            insv.put("status", "OPEN");
            insv.put("latitude", 10.7948);
            insv.put("longitude", 106.7205);
            insv.put("distance_km", 0.0);
            insv.put("rating", 4.0);
            insv.put("review_count", 1);
            insv.put("price_per_kg", 15000);
            insv.put("services_list", "z");
            insv.put("search_key", "a2");
            long inserted = db.insertWithOnConflict("shops", null, insv, SQLiteDatabase.CONFLICT_IGNORE);
            log("FINAL5 INSERT-if-missing rowid = " + inserted);

            ContentValues upd2 = new ContentValues();
            upd2.put("rating", 4.95);
            db.update("shops", upd2, "seed_key = ?", new String[]{"shop:a2"});
            Cursor c2 = db.rawQuery("SELECT rating FROM shops WHERE seed_key=?", new String[]{"shop:a2"});
            c2.moveToFirst();
            log("FINAL5 upsert-then-update rating = " + c2.getString(0));
            c2.close();
        } catch (Throwable t) {
            log("FAIL FINAL5 => " + t.getMessage());
        }

        // FINAL SQL 6: seed_ledger guard with INSERT OR REPLACE (idempotent).
        try {
            db.execSQL("CREATE TABLE seed_ledger (seed_key TEXT PRIMARY KEY, applied_at TEXT, row_count INTEGER)");
            db.execSQL("INSERT OR REPLACE INTO seed_ledger(seed_key, applied_at, row_count) VALUES(?,?,?)",
                    new Object[]{"mock:v1", "2026-11-27", 138});
            db.execSQL("INSERT OR REPLACE INTO seed_ledger(seed_key, applied_at, row_count) VALUES(?,?,?)",
                    new Object[]{"mock:v1", "2026-11-27", 138});
            Cursor c = db.rawQuery("SELECT COUNT(*), MAX(row_count) FROM seed_ledger WHERE seed_key=?",
                    new String[]{"mock:v1"});
            c.moveToFirst();
            log("FINAL6 ledger rows/max = " + c.getString(0) + "/" + c.getString(1) + " (expect 1/138)");
            c.close();
        } catch (Throwable t) {
            log("FAIL FINAL6 => " + t.getMessage());
        }

        // FINAL SQL 7: accent-folded search on search_key.
        try {
            Cursor c = db.rawQuery("SELECT name FROM shops WHERE search_key LIKE ? ESCAPE '\\' ORDER BY name ASC",
                    new String[]{"%giat%"});
            int n = 0;
            StringBuilder sb = new StringBuilder("FINAL7 search: ");
            while (c.moveToNext()) { n++; sb.append(c.getString(0)).append(" "); }
            log(sb + "count=" + n + " (expect 3)");
            c.close();
        } catch (Throwable t) {
            log("FAIL FINAL7 => " + t.getMessage());
        }

        db.close();
    }
}