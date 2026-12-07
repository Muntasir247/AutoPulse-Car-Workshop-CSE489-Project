package edu.ewubd.autopulse;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SupabaseSyncManager {

    private static final ExecutorService executor = Executors.newFixedThreadPool(2);

    public interface SyncCallback {
        void onComplete(boolean success, String message);
    }

    public interface LoginRemoteCallback {
        void onResult(boolean foundAndMatched, String message);
    }

    public interface OwnerCheckCallback {
        void onResult(boolean ownerExists);
    }

    private static boolean isConfigured() {
        return BuildConfig.SUPABASE_URL != null && !BuildConfig.SUPABASE_URL.isEmpty()
                && BuildConfig.SUPABASE_ANON_KEY != null && !BuildConfig.SUPABASE_ANON_KEY.isEmpty();
    }

    private static String userRowId(String role, String phone) {
        return (PrefsManager.ROLE_OWNER.equals(role) ? "OWNER_" : "CUST_") + (phone == null ? "" : phone.trim());
    }

    public static void checkRemoteOwnerExists(Context context, OwnerCheckCallback callback) {
        Handler mainHandler = new Handler(Looper.getMainLooper());
        if (!isConfigured() || !NetworkChangeReceiver.isOnline(context)) {
            mainHandler.post(() -> callback.onResult(false));
            return;
        }
        executor.execute(() -> {
            boolean exists = false;
            try {
                String resp = request("GET", "/rest/v1/app_users?role=eq.OWNER&select=id&limit=1", null, false);
                if (resp != null) {
                    JSONArray arr = new JSONArray(resp);
                    exists = arr.length() > 0;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            boolean finalExists = exists;
            mainHandler.post(() -> callback.onResult(finalExists));
        });
    }

    public static void syncUser(String role, String fullName, String phone, String pin, String tier, SyncCallback callback) {
        if (!isConfigured() || phone == null || phone.trim().isEmpty()) {
            postResult(callback, false, "Local only");
            return;
        }
        executor.execute(() -> {
            try {
                JSONObject row = new JSONObject();
                row.put("id", userRowId(role, phone));
                row.put("role", role);
                row.put("full_name", fullName == null ? "" : fullName);
                row.put("phone", phone.trim());
                row.put("pin", pin == null ? "" : pin);
                row.put("membership_tier", tier == null ? PrefsManager.TIER_FREE : tier);
                row.put("updated_at", System.currentTimeMillis());

                boolean ok = upsertRow("app_users", row);
                postResult(callback, ok, ok ? "User synced to Supabase" : "Saved locally");
            } catch (Exception e) {
                e.printStackTrace();
                postResult(callback, false, "Saved locally");
            }
        });
    }

    public static void verifyRemoteLogin(Context context, String role, String phone, String pin, LoginRemoteCallback callback) {
        Handler mainHandler = new Handler(Looper.getMainLooper());
        if (!isConfigured() || !NetworkChangeReceiver.isOnline(context)) {
            mainHandler.post(() -> callback.onResult(false, "Offline"));
            return;
        }
        executor.execute(() -> {
            try {
                String id = URLEncoder.encode(userRowId(role, phone), "UTF-8");
                String resp = request("GET", "/rest/v1/app_users?id=eq." + id + "&limit=1", null, false);
                if (resp != null) {
                    JSONArray arr = new JSONArray(resp);
                    if (arr.length() > 0) {
                        JSONObject obj = arr.getJSONObject(0);
                        String remotePin = obj.optString("pin", "");
                        if (pin.equals(remotePin)) {
                            String fullName = obj.optString("full_name", "User");
                            String tier = obj.optString("membership_tier", PrefsManager.TIER_FREE);
                            PrefsManager prefs = new PrefsManager(context);
                            prefs.saveAccount(role, fullName, phone, pin, true, false);
                            prefs.setMembershipTier(tier);
                            mainHandler.post(() -> callback.onResult(true, "Logged in via Supabase"));
                            return;
                        }
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            mainHandler.post(() -> callback.onResult(false, "Invalid credentials or not found"));
        });
    }

    public static void upsertVehicle(Vehicle v, SyncCallback callback) {
        if (!isConfigured() || v == null) {
            postResult(callback, false, "Local only");
            return;
        }
        executor.execute(() -> {
            try {
                boolean ok = upsertRow("vehicles", vehicleToJson(v));
                postResult(callback, ok, ok ? "Vehicle synced to Supabase" : "Saved locally");
            } catch (Exception e) {
                e.printStackTrace();
                postResult(callback, false, "Saved locally");
            }
        });
    }

    public static void deleteVehicle(String vehicleId, SyncCallback callback) {
        if (!isConfigured() || vehicleId == null) {
            postResult(callback, false, "Local only");
            return;
        }
        executor.execute(() -> {
            try {
                String id = URLEncoder.encode(vehicleId, "UTF-8");
                String resp = request("DELETE", "/rest/v1/vehicles?id=eq." + id, null, false);
                boolean ok = resp != null;
                postResult(callback, ok, ok ? "Removed from Supabase" : "Removed locally");
            } catch (Exception e) {
                e.printStackTrace();
                postResult(callback, false, "Removed locally");
            }
        });
    }

    public static void upsertBooking(ServiceBooking b, SyncCallback callback) {
        if (!isConfigured() || b == null) {
            postResult(callback, false, "Local only");
            return;
        }
        executor.execute(() -> {
            try {
                boolean ok = upsertRow("bookings", bookingToJson(b));
                postResult(callback, ok, ok ? "Booking synced to Supabase" : "Saved locally");
            } catch (Exception e) {
                e.printStackTrace();
                postResult(callback, false, "Saved locally");
            }
        });
    }

    public static void pullAllFromRemote(Context context, SyncCallback callback) {
        if (!isConfigured() || !NetworkChangeReceiver.isOnline(context)) {
            postResult(callback, false, "Offline mode");
            return;
        }
        executor.execute(() -> {
            try {
                PrefsManager prefs = new PrefsManager(context);
                WorkshopDB db = new WorkshopDB(context);
                boolean isOwner = prefs.isOwner();
                String phone = prefs.getPhone();
                String encodedPhone = URLEncoder.encode(phone, "UTF-8");

                // 1. Pull Vehicles (all for Owner, own phone only for Customer)
                String vehiclePath = isOwner
                        ? "/rest/v1/vehicles?select=*"
                        : "/rest/v1/vehicles?owner_phone=eq." + encodedPhone + "&select=*";
                String vehiclesJson = request("GET", vehiclePath, null, false);
                int remoteVehicleCount = 0;
                if (vehiclesJson != null) {
                    JSONArray arr = new JSONArray(vehiclesJson);
                    remoteVehicleCount = arr.length();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.getJSONObject(i);
                        Vehicle v = new Vehicle(
                                o.optString("id"),
                                o.optString("owner_phone", ""),
                                o.optString("make", ""),
                                o.optString("model", ""),
                                o.optString("year", ""),
                                o.optString("plate_number", ""),
                                o.optString("fuel_type", "Octane / Petrol"),
                                o.optInt("mileage", 0),
                                o.optString("last_service_date", "")
                        );
                        db.upsertVehicle(v);
                    }
                }

                // 2. Pull Bookings (all for Owner, own phone only for Customer)
                String bookingPath = isOwner
                        ? "/rest/v1/bookings?select=*&order=created_at.desc"
                        : "/rest/v1/bookings?owner_phone=eq." + encodedPhone + "&select=*&order=created_at.desc";
                String bookingsJson = request("GET", bookingPath, null, false);
                int remoteBookingCount = 0;
                if (bookingsJson != null) {
                    JSONArray arr = new JSONArray(bookingsJson);
                    remoteBookingCount = arr.length();
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.getJSONObject(i);
                        ServiceBooking b = new ServiceBooking(
                                o.optString("id"),
                                o.optString("owner_phone", ""),
                                o.optString("customer_name", ""),
                                o.optString("vehicle_plate", ""),
                                o.optString("vehicle_model", ""),
                                o.optString("service_type", ""),
                                o.optString("workshop_branch", ""),
                                o.optString("booking_date", ""),
                                o.optString("time_slot", ""),
                                o.optInt("priority", 0),
                                o.optString("status", ServiceBooking.STATUS_PENDING),
                                o.optString("promo_code", ""),
                                o.optInt("base_cost", 0),
                                o.optInt("discount_amount", 0),
                                o.optInt("platform_fee", 0),
                                o.optInt("total_cost", 0),
                                o.optString("notes", ""),
                                o.optString("ai_diagnosis", ""),
                                o.optInt("rating", 0),
                                o.optLong("created_at", System.currentTimeMillis())
                        );
                        db.upsertBooking(b);
                    }
                }

                // 3. Push local-only rows for this user if remote has none yet
                if (remoteVehicleCount == 0) {
                    ArrayList<Vehicle> localVehicles = isOwner ? db.getAllVehicles() : db.getVehiclesByOwner(phone);
                    for (Vehicle v : localVehicles) {
                        upsertRow("vehicles", vehicleToJson(v));
                    }
                }
                if (remoteBookingCount == 0) {
                    ArrayList<ServiceBooking> localBookings = db.queryBookings(null, "All", isOwner ? null : phone);
                    for (ServiceBooking b : localBookings) {
                        upsertRow("bookings", bookingToJson(b));
                    }
                }

                // 4. Refresh active user's membership tier from Supabase
                if (!phone.isEmpty()) {
                    String uid = URLEncoder.encode(userRowId(prefs.getActiveRole(), phone), "UTF-8");
                    String userJson = request("GET", "/rest/v1/app_users?id=eq." + uid + "&limit=1", null, false);
                    if (userJson != null) {
                        JSONArray ua = new JSONArray(userJson);
                        if (ua.length() > 0) {
                            String tier = ua.getJSONObject(0).optString("membership_tier", PrefsManager.TIER_FREE);
                            prefs.setMembershipTier(tier);
                        }
                    }
                }

                db.close();
                postResult(callback, true, "Synced with Supabase");
            } catch (Exception e) {
                e.printStackTrace();
                postResult(callback, false, "Using local cache");
            }
        });
    }

    private static JSONObject vehicleToJson(Vehicle v) throws Exception {
        JSONObject row = new JSONObject();
        row.put("id", v.id);
        row.put("owner_phone", v.ownerPhone == null ? "" : v.ownerPhone);
        row.put("make", v.make == null ? "" : v.make);
        row.put("model", v.model == null ? "" : v.model);
        row.put("year", v.year == null ? "" : v.year);
        row.put("plate_number", v.plateNumber == null ? "" : v.plateNumber);
        row.put("fuel_type", v.fuelType == null ? "" : v.fuelType);
        row.put("mileage", v.mileage);
        row.put("last_service_date", v.lastServiceDate == null ? "" : v.lastServiceDate);
        return row;
    }

    private static JSONObject bookingToJson(ServiceBooking b) throws Exception {
        JSONObject row = new JSONObject();
        row.put("id", b.id);
        row.put("owner_phone", b.ownerPhone == null ? "" : b.ownerPhone);
        row.put("customer_name", b.customerName == null ? "" : b.customerName);
        row.put("vehicle_plate", b.vehiclePlate == null ? "" : b.vehiclePlate);
        row.put("vehicle_model", b.vehicleModel == null ? "" : b.vehicleModel);
        row.put("service_type", b.serviceType == null ? "" : b.serviceType);
        row.put("workshop_branch", b.workshopBranch == null ? "" : b.workshopBranch);
        row.put("booking_date", b.bookingDate == null ? "" : b.bookingDate);
        row.put("time_slot", b.timeSlot == null ? "" : b.timeSlot);
        row.put("priority", b.priority);
        row.put("status", b.status == null ? ServiceBooking.STATUS_PENDING : b.status);
        row.put("promo_code", b.promoCode == null ? "" : b.promoCode);
        row.put("base_cost", b.baseCost);
        row.put("discount_amount", b.discountAmount);
        row.put("platform_fee", b.platformFee);
        row.put("total_cost", b.totalCost);
        row.put("notes", b.notes == null ? "" : b.notes);
        row.put("ai_diagnosis", b.aiDiagnosis == null ? "" : b.aiDiagnosis);
        row.put("rating", b.rating);
        row.put("created_at", b.createdAt);
        return row;
    }

    private static boolean upsertRow(String table, JSONObject row) {
        String resp = request("POST", "/rest/v1/" + table + "?on_conflict=id", row.toString(), true);
        return resp != null;
    }

    private static String request(String method, String pathAndQuery, String jsonBody, boolean isUpsert) {
        HttpURLConnection conn = null;
        try {
            String baseUrl = BuildConfig.SUPABASE_URL.endsWith("/")
                    ? BuildConfig.SUPABASE_URL.substring(0, BuildConfig.SUPABASE_URL.length() - 1)
                    : BuildConfig.SUPABASE_URL;
            URL url = new URL(baseUrl + pathAndQuery);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setRequestProperty("apikey", BuildConfig.SUPABASE_ANON_KEY);
            conn.setRequestProperty("Authorization", "Bearer " + BuildConfig.SUPABASE_ANON_KEY);
            conn.setRequestProperty("Accept", "application/json");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(12000);

            if (isUpsert) {
                conn.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal");
            }
            if (jsonBody != null) {
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
                }
            }

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                InputStream is = conn.getInputStream();
                if (is == null) return "";
                BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                return sb.toString();
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    private static void postResult(SyncCallback callback, boolean ok, String msg) {
        if (callback == null) return;
        new Handler(Looper.getMainLooper()).post(() -> callback.onComplete(ok, msg));
    }
}
