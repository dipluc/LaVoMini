package com.example.myapplication.core.session;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Cài đặt thanh toán của từng tài khoản khách:
 * phương thức mặc định khi đặt đơn và các tài khoản ngân hàng nhận hoàn tiền.
 */
public final class PaymentPrefs {

    public static final String METHOD_COD = "COD";
    public static final String METHOD_TRANSFER = "TRANSFER";

    private static final String PREF = "giathub_payment";

    private PaymentPrefs() {}

    /** Một tài khoản ngân hàng đã lưu. */
    public static class BankAccount {
        public String bank;
        public String number;
        public String holder;

        public BankAccount(String bank, String number, String holder) {
            this.bank = bank;
            this.number = number;
            this.holder = holder;
        }

        /** "Vietcombank · •••• 6789". */
        public String masked() {
            String n = number == null ? "" : number.replaceAll("\\s", "");
            String tail = n.length() > 4 ? n.substring(n.length() - 4) : n;
            return bank + " · •••• " + tail;
        }
    }

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static String getDefaultMethod(Context c, int userId) {
        return sp(c).getString("method_" + userId, METHOD_COD);
    }

    public static void setDefaultMethod(Context c, int userId, String method) {
        sp(c).edit().putString("method_" + userId, method).apply();
    }

    public static String label(String method) {
        return METHOD_TRANSFER.equals(method) ? "Chuyển khoản (VietQR)" : "Tiền mặt khi nhận đồ";
    }

    public static List<BankAccount> getAccounts(Context c, int userId) {
        List<BankAccount> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(sp(c).getString("accounts_" + userId, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                list.add(new BankAccount(o.optString("bank"), o.optString("number"), o.optString("holder")));
            }
        } catch (Exception ignored) {
            // dữ liệu hỏng → coi như rỗng
        }
        return list;
    }

    private static void saveAccounts(Context c, int userId, List<BankAccount> list) {
        JSONArray arr = new JSONArray();
        try {
            for (BankAccount a : list) {
                arr.put(new JSONObject().put("bank", a.bank).put("number", a.number).put("holder", a.holder));
            }
        } catch (Exception ignored) {
            return;
        }
        sp(c).edit().putString("accounts_" + userId, arr.toString()).apply();
    }

    public static void addAccount(Context c, int userId, BankAccount acc) {
        List<BankAccount> list = getAccounts(c, userId);
        list.add(acc);
        saveAccounts(c, userId, list);
        if (list.size() == 1) setRefundIndex(c, userId, 0);
    }

    public static void removeAccount(Context c, int userId, int index) {
        List<BankAccount> list = getAccounts(c, userId);
        if (index < 0 || index >= list.size()) return;
        list.remove(index);
        saveAccounts(c, userId, list);
        int r = getRefundIndex(c, userId);
        if (r == index) setRefundIndex(c, userId, list.isEmpty() ? -1 : 0);
        else if (r > index) setRefundIndex(c, userId, r - 1);
    }

    /** Tài khoản nhận hoàn tiền (chỉ số trong danh sách, -1 = chưa có). */
    public static int getRefundIndex(Context c, int userId) {
        return sp(c).getInt("refund_" + userId, getAccounts(c, userId).isEmpty() ? -1 : 0);
    }

    public static void setRefundIndex(Context c, int userId, int index) {
        sp(c).edit().putInt("refund_" + userId, index).apply();
    }
}
