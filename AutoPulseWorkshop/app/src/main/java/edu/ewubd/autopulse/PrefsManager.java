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
    }

    private String rolePrefix(String role) {
        return ROLE_OWNER.equals(role) ? "OWNER_" : "CUST_";
    }

    public void saveAccount(String role, String fullName, String phone, String pass, boolean remPhone, boolean remPass) {
        String p = rolePrefix(role);
        SharedPreferences.Editor e = sp.edit();
        e.putString(p + "FULL-NAME", fullName);
        e.putString(p + "PHONE", phone);
        e.putString(p + "PASS", pass);
        e.putBoolean(p + "REM-PHONE", remPhone);
        e.putBoolean(p + "REM-PASS", remPass);
        e.putString("ACTIVE_ROLE", role);
        e.putBoolean("IS_LOGGED_IN", true);
        if (!sp.contains(p + "TIER")) {
            e.putString(p + "TIER", TIER_FREE);
        }
        e.apply();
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
        return sp.getString(rolePrefix(role) + "FULL-NAME", ROLE_OWNER.equals(role) ? "Workshop Owner" : "Car Owner");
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
        return sp.getString(rolePrefix(role) + "PASS", null);
    }

    public boolean isRememberPhone(String role) {
        return sp.getBoolean(rolePrefix(role) + "REM-PHONE", false);
    }

    public boolean isRememberPass(String role) {
        return sp.getBoolean(rolePrefix(role) + "REM-PASS", false);
    }

    public String getMembershipTier() {
        String tier = sp.getString(rolePrefix(getActiveRole()) + "TIER", TIER_FREE);
        return TIER_PREMIUM.equals(tier) ? TIER_PREMIUM : TIER_FREE;
    }

    public void setMembershipTier(String tier) {
        String normalized = TIER_PREMIUM.equals(tier) ? TIER_PREMIUM : TIER_FREE;
        sp.edit().putString(rolePrefix(getActiveRole()) + "TIER", normalized).apply();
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
