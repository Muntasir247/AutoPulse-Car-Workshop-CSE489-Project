package edu.ewubd.autopulse;

import android.content.Context;
import android.content.SharedPreferences;

public class PrefsManager {
    private static final String PREFS_NAME = "AutoPulsePrefs";

    public static final String ROLE_CUSTOMER = "CUSTOMER";
    public static final String ROLE_OWNER = "OWNER";

    public static final String TIER_FREE = "FREE";
    public static final String TIER_PREMIUM = "PREMIUM";

    private final SharedPreferences sp;

    public PrefsManager(Context context) {
        this.sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (!sp.getBoolean("V4_CLEAN_RESET", false)) {
            sp.edit().clear().putBoolean("V4_CLEAN_RESET", true).apply();
        }
    }

    private String rolePrefix(String role) {
        return ROLE_OWNER.equals(role) ? "OWNER_" : "CUST_";
    }

    private String custKey(String phone, String field) {
        String cleanPhone = phone == null ? "" : phone.trim();
        return "CUST_ACC_" + cleanPhone + "_" + field;
    }

    public boolean hasLocalOwner() {
        return sp.getString("OWNER_PHONE", null) != null;
    }

    public void saveAccount(String role, String fullName, String phone, String pass, boolean remPhone, boolean remPass) {
        String cleanPhone = phone == null ? "" : phone.trim();
        SharedPreferences.Editor e = sp.edit();

        if (ROLE_OWNER.equals(role)) {
            e.putString("OWNER_FULL-NAME", fullName);
            e.putString("OWNER_PHONE", cleanPhone);
            e.putString("OWNER_PASS", pass);
            e.putBoolean("OWNER_REM-PHONE", remPhone);
            e.putBoolean("OWNER_REM-PASS", remPass);
            if (!sp.contains("OWNER_TIER")) {
                e.putString("OWNER_TIER", TIER_FREE);
            }
        } else {
            // Multiple customers stored individually by phone
            e.putString(custKey(cleanPhone, "NAME"), fullName);
            e.putString(custKey(cleanPhone, "PASS"), pass);
            if (!sp.contains(custKey(cleanPhone, "TIER"))) {
                e.putString(custKey(cleanPhone, "TIER"), TIER_FREE);
            }
            e.putString("CUST_FULL-NAME", fullName);
            e.putString("CUST_PHONE", cleanPhone);
            e.putString("CUST_PASS", pass);
            e.putBoolean("CUST_REM-PHONE", remPhone);
            e.putBoolean("CUST_REM-PASS", remPass);
        }

        e.putString("ACTIVE_ROLE", role);
        e.putString("ACTIVE_PHONE", cleanPhone);
        e.putBoolean("IS_LOGGED_IN", true);
        e.apply();
    }

    public boolean verifyLocalCustomer(String phone, String pin) {
        if (phone == null || pin == null) return false;
        String cleanPhone = phone.trim();
        String storedPin = sp.getString(custKey(cleanPhone, "PASS"), null);
        if (storedPin != null) {
            return pin.equals(storedPin);
        }
        String lastPhone = sp.getString("CUST_PHONE", null);
        String lastPin = sp.getString("CUST_PASS", null);
        return cleanPhone.equals(lastPhone) && pin.equals(lastPin);
    }

    public boolean hasLocalCustomer(String phone) {
        if (phone == null) return false;
        String cleanPhone = phone.trim();
        if (sp.getString(custKey(cleanPhone, "PASS"), null) != null) return true;
        return cleanPhone.equals(sp.getString("CUST_PHONE", null));
    }

    public void activateCustomerSession(String phone, boolean remPhone, boolean remPass) {
        String cleanPhone = phone == null ? "" : phone.trim();
        String name = sp.getString(custKey(cleanPhone, "NAME"), sp.getString("CUST_FULL-NAME", "Car Owner"));
        String pass = sp.getString(custKey(cleanPhone, "PASS"), sp.getString("CUST_PASS", ""));
        sp.edit()
                .putString("CUST_PHONE", cleanPhone)
                .putString("CUST_FULL-NAME", name)
                .putString("CUST_PASS", pass)
                .putBoolean("CUST_REM-PHONE", remPhone)
                .putBoolean("CUST_REM-PASS", remPass)
                .putString("ACTIVE_ROLE", ROLE_CUSTOMER)
                .putString("ACTIVE_PHONE", cleanPhone)
                .putBoolean("IS_LOGGED_IN", true)
                .apply();
    }

    public void setRememberFlags(String role, boolean remPhone, boolean remPass) {
        String p = rolePrefix(role);
        sp.edit()
                .putBoolean(p + "REM-PHONE", remPhone)
                .putBoolean(p + "REM-PASS", remPass)
                .apply();
    }

    public void setActiveRole(String role) {
        sp.edit().putString("ACTIVE_ROLE", ROLE_OWNER.equals(role) ? ROLE_OWNER : ROLE_CUSTOMER).apply();
    }

    public String getActiveRole() {
        return sp.getString("ACTIVE_ROLE", ROLE_CUSTOMER);
    }

    public boolean isOwner() {
        return ROLE_OWNER.equals(getActiveRole());
    }

    public boolean isCustomer() {
        return !isOwner();
    }

    public void setLoggedIn(boolean loggedIn) {
        sp.edit().putBoolean("IS_LOGGED_IN", loggedIn).apply();
    }

    public boolean isLoggedIn() {
        return sp.getBoolean("IS_LOGGED_IN", false);
    }

    public boolean hasAnyAccount() {
        return getPhone(ROLE_CUSTOMER) != null || getPhone(ROLE_OWNER) != null;
    }

    public String getFullName(String role) {
        if (ROLE_OWNER.equals(role)) {
            return sp.getString("OWNER_FULL-NAME", "Workshop Owner");
        }
        String phone = getPhone(ROLE_CUSTOMER);
        if (phone != null) {
            String perPhone = sp.getString(custKey(phone, "NAME"), null);
            if (perPhone != null) return perPhone;
        }
        return sp.getString("CUST_FULL-NAME", "Car Owner");
    }

    public String getFullName() {
        return getFullName(getActiveRole());
    }

    public String getPhone(String role) {
        return sp.getString(rolePrefix(role) + "PHONE", null);
    }

    public String getPhone() {
        String p = getPhone(getActiveRole());
        return p == null ? "" : p;
    }

    public String getPassword(String role) {
        if (ROLE_OWNER.equals(role)) {
            return sp.getString("OWNER_PASS", null);
        }
        String phone = getPhone(ROLE_CUSTOMER);
        if (phone != null) {
            String perPhone = sp.getString(custKey(phone, "PASS"), null);
            if (perPhone != null) return perPhone;
        }
        return sp.getString("CUST_PASS", null);
    }

    public boolean isRememberPhone(String role) {
        return sp.getBoolean(rolePrefix(role) + "REM-PHONE", false);
    }

    public boolean isRememberPass(String role) {
        return sp.getBoolean(rolePrefix(role) + "REM-PASS", false);
    }

    public String getMembershipTier() {
        if (isOwner()) {
            String tier = sp.getString("OWNER_TIER", TIER_FREE);
            return TIER_PREMIUM.equals(tier) ? TIER_PREMIUM : TIER_FREE;
        }
        String phone = getPhone();
        String tier = sp.getString(custKey(phone, "TIER"), sp.getString("CUST_TIER", TIER_FREE));
        return TIER_PREMIUM.equals(tier) ? TIER_PREMIUM : TIER_FREE;
    }

    public void setMembershipTier(String tier) {
        String normalized = TIER_PREMIUM.equals(tier) ? TIER_PREMIUM : TIER_FREE;
        if (isOwner()) {
            sp.edit().putString("OWNER_TIER", normalized).apply();
        } else {
            String phone = getPhone();
            sp.edit()
                    .putString(custKey(phone, "TIER"), normalized)
                    .putString("CUST_TIER", normalized)
                    .apply();
        }
    }

    public boolean isPremium() {
        return TIER_PREMIUM.equals(getMembershipTier());
    }

    public String getMembershipLabel() {
        if (isPremium()) {
            return isOwner()
                    ? "PREMIUM (Analytics + Featured Perks)"
                    : "PREMIUM (AI + 20% Off + Free Express/SOS)";
        }
        return "FREE";
    }

    public boolean isNotificationsEnabled() {
        return sp.getBoolean("NOTIF_ENABLED", true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        sp.edit().putBoolean("NOTIF_ENABLED", enabled).apply();
    }

    public boolean hasDemoSeeded() {
        return sp.getBoolean("DEMO_SEEDED", false);
    }

    public void setDemoSeeded(boolean seeded) {
        sp.edit().putBoolean("DEMO_SEEDED", seeded).apply();
    }
}
