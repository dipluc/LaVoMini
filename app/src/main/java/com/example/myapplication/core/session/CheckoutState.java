package com.example.myapplication.core.session;

import android.content.Context;
import android.content.SharedPreferences;

public final class CheckoutState {
    private static final String PREF = "checkout_state";
    public boolean pickupByShipper = true;
    public boolean deliveryByShipper = true;
    public boolean returnToPickup = true;
    public String pickupAddress = "";
    public String deliveryAddress = "";
    public long pickupDay = 0;
    public long returnDay = 0;
    public int pickupSlot = -1;
    public int returnSlot = -1;
    public long addressSyncTs = 0;

    private Context context;
    private CheckoutState() {}

    public static CheckoutState load(Context context) {
        SharedPreferences p = context.getSharedPreferences(PREF + "_" + SessionManager.ensureCustomerSession(context), Context.MODE_PRIVATE);
        CheckoutState s = new CheckoutState();
        s.context = context.getApplicationContext();
        s.pickupByShipper = p.getBoolean("pickup_shipper", true);
        s.deliveryByShipper = p.getBoolean("delivery_shipper", true);
        s.returnToPickup = p.getBoolean("return_to_pickup", true);
        s.pickupAddress = p.getString("pickup_address", "");
        s.deliveryAddress = p.getString("delivery_address", "");
        s.pickupDay = p.getLong("pickup_day", 0);
        s.returnDay = p.getLong("return_day", 0);
        s.pickupSlot = p.getInt("pickup_slot", -1);
        s.returnSlot = p.getInt("return_slot", -1);
        s.addressSyncTs = p.getLong("address_sync_ts", 0);
        return s;
    }

    public void save(Context context) {
        context.getSharedPreferences(PREF + "_" + SessionManager.ensureCustomerSession(context), Context.MODE_PRIVATE).edit()
                .putBoolean("pickup_shipper", pickupByShipper)
                .putBoolean("delivery_shipper", deliveryByShipper)
                .putBoolean("return_to_pickup", returnToPickup)
                .putString("pickup_address", pickupAddress)
                .putString("delivery_address", deliveryAddress)
                .putLong("pickup_day", pickupDay)
                .putLong("return_day", returnDay)
                .putInt("pickup_slot", pickupSlot)
                .putInt("return_slot", returnSlot)
                .putLong("address_sync_ts", addressSyncTs)
                .apply();
    }

    public int pickupFee() { return pickupByShipper ? estimateFee(pickupAddress) : 0; }
    public int returnFee() { return deliveryByShipper ? estimateFee(resolvedReturnAddress()) : 0; }
    public double distanceKm(String address) {
        com.example.myapplication.core.database.AppDatabaseHelper db =
                com.example.myapplication.core.database.AppDatabaseHelper.getInstance(context);
        com.example.myapplication.core.database.Shop shop = db.getShopById(ShopFilterPrefs.getSelectedShopId(context));
        if (shop == null) {
            shop = db.getNearestOpenShop();
        }
        if (shop == null || (shop.latitude == 0 && shop.longitude == 0)) return Double.NaN;
        String target = address != null ? address.trim() : "";
        if (target.isEmpty()) return Double.NaN;
        int userId = SessionManager.ensureCustomerSession(context);
        SharedPreferences p = context.getSharedPreferences("giathub_addresses", Context.MODE_PRIVATE);
        for (String prefix : new String[]{"home", "work", "custom"}) {
            String saved = p.getString(prefix + "_addr_" + userId, "");
            if (target.equals(saved != null ? saved.trim() : "")
                    && p.contains(prefix + "_lat_" + userId) && p.contains(prefix + "_lon_" + userId)) {
                float[] result = new float[1];
                android.location.Location.distanceBetween(shop.latitude, shop.longitude,
                        p.getFloat(prefix + "_lat_" + userId, 0), p.getFloat(prefix + "_lon_" + userId, 0), result);
                return result[0] / 1000d;
            }
        }
        return Double.NaN;
    }
    private int estimateFee(String address) {
        OperatingConfig config = OperatingConfigStore.load(context);
        double km = distanceKm(address);
        return Double.isNaN(km) ? config.baseFee : config.fee(km);
    }
    public String deliveryValidationError() {
        OperatingConfig c = OperatingConfigStore.load(context);
        for (String address : new String[]{pickupByShipper ? pickupAddress : null, deliveryByShipper ? resolvedReturnAddress() : null}) {
            if (address == null) continue;
            if (address.trim().isEmpty()) return "Vui lòng chọn địa chỉ giao nhận.";
            if (!c.serves(address)) return "Địa chỉ ngoài khu vực phục vụ: " + c.areas;
            if (Double.isNaN(distanceKm(address))) return "Cần ghim vị trí địa chỉ và tiệm để tính phí giao nhận.";
        }
        return null;
    }
    public int deliveryFee() { return pickupFee() + returnFee(); }
    public String resolvedReturnAddress() { return returnToPickup ? pickupAddress : deliveryAddress; }
}
