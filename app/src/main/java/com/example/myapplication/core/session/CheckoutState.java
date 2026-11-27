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

    private CheckoutState() {}

    public static CheckoutState load(Context context) {
        SharedPreferences p = context.getSharedPreferences(PREF + "_" + SessionManager.ensureCustomerSession(context), Context.MODE_PRIVATE);
        CheckoutState s = new CheckoutState();
        s.pickupByShipper = p.getBoolean("pickup_shipper", true);
        s.deliveryByShipper = p.getBoolean("delivery_shipper", true);
        s.returnToPickup = p.getBoolean("return_to_pickup", true);
        s.pickupAddress = p.getString("pickup_address", "");
        s.deliveryAddress = p.getString("delivery_address", "");
        s.pickupDay = p.getLong("pickup_day", 0);
        s.returnDay = p.getLong("return_day", 0);
        s.pickupSlot = p.getInt("pickup_slot", -1);
        s.returnSlot = p.getInt("return_slot", -1);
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
                .apply();
    }

    public int pickupFee() { return pickupByShipper ? 15000 : 0; }
    public int returnFee() { return deliveryByShipper ? (returnToPickup ? 15000 : 19000) : 0; }
    public int deliveryFee() { return pickupFee() + returnFee(); }
    public String resolvedReturnAddress() { return returnToPickup ? pickupAddress : deliveryAddress; }
}
