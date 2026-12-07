package edu.ewubd.autopulse;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;

public class WorkshopDB extends SQLiteOpenHelper {

    private static final String DB_NAME = "AutoPulseWorkshop.db";
    private static final int DB_VERSION = 4;

    public static class RevenueStats {
        public int totalBookings;
        public int activeBookings;
        public int completedBookings;
        public int cancelledBookings;
        public int expressBookings;
        public int totalGmv;
        public int totalPlatformFees;
        public int totalDiscounts;
    }

    public WorkshopDB(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createVehicles = "CREATE TABLE vehicles ("
                + "ID TEXT PRIMARY KEY,"
                + "ownerPhone TEXT,"
                + "make TEXT,"
                + "model TEXT,"
                + "year TEXT,"
                + "plateNumber TEXT,"
                + "fuelType TEXT,"
                + "mileage INTEGER,"
                + "lastServiceDate TEXT"
                + ")";
        db.execSQL(createVehicles);

        String createBookings = "CREATE TABLE bookings ("
                + "ID TEXT PRIMARY KEY,"
                + "ownerPhone TEXT,"
                + "customerName TEXT,"
                + "vehiclePlate TEXT,"
                + "vehicleModel TEXT,"
                + "serviceType TEXT,"
                + "workshopBranch TEXT,"
                + "bookingDate TEXT,"
                + "timeSlot TEXT,"
                + "priority INTEGER,"
                + "status TEXT,"
                + "promoCode TEXT,"
                + "baseCost INTEGER,"
                + "discountAmount INTEGER,"
                + "platformFee INTEGER,"
                + "totalCost INTEGER,"
                + "notes TEXT,"
                + "aiDiagnosis TEXT,"
                + "rating INTEGER,"
                + "createdAt INTEGER"
                + ")";
        db.execSQL(createBookings);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 4) {
            db.execSQL("DROP TABLE IF EXISTS bookings");
            db.execSQL("DROP TABLE IF EXISTS vehicles");
            onCreate(db);
        }
    }

    // ==================== VEHICLES ====================

    public void upsertVehicle(Vehicle v) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cols = new ContentValues();
        cols.put("ID", v.id);
        cols.put("ownerPhone", v.ownerPhone);
        cols.put("make", v.make);
        cols.put("model", v.model);
        cols.put("year", v.year);
        cols.put("plateNumber", v.plateNumber);
        cols.put("fuelType", v.fuelType);
        cols.put("mileage", v.mileage);
        cols.put("lastServiceDate", v.lastServiceDate);

        int rows = db.update("vehicles", cols, "ID=?", new String[]{v.id});
        if (rows == 0) {
            db.insert("vehicles", null, cols);
        }
        db.close();
    }

    public Vehicle upsertVehicleIfMissingByPlate(String ownerPhone, String modelDisplay, String plateNumber) {
        if (plateNumber == null || plateNumber.trim().isEmpty()) return null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT ID FROM vehicles WHERE LOWER(plateNumber)=LOWER(?)", new String[]{plateNumber.trim()});
        boolean exists = (c != null && c.getCount() > 0);
        if (c != null) c.close();
        db.close();

        if (!exists) {
            String make = "Customer";
            String model = modelDisplay == null || modelDisplay.trim().isEmpty() ? "Car" : modelDisplay.trim();
            String[] parts = model.split("\\s+", 2);
            if (parts.length == 2) {
                make = parts[0];
                model = parts[1];
            }
            Vehicle v = new Vehicle(
                    "VH" + System.currentTimeMillis(),
                    ownerPhone == null ? "" : ownerPhone,
                    make,
                    model,
                    "2020",
                    plateNumber.trim(),
                    "Octane / Petrol",
                    0,
                    "Registered on Booking"
            );
            upsertVehicle(v);
            return v;
        }
        return null;
    }

    public void deleteVehicle(String id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete("vehicles", "ID=?", new String[]{id});
        db.close();
    }

    public ArrayList<Vehicle> getAllVehicles() {
        return getVehiclesByOwner(null);
    }

    public ArrayList<Vehicle> getVehiclesByOwner(String ownerPhone) {
        ArrayList<Vehicle> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c;
        if (ownerPhone != null && !ownerPhone.trim().isEmpty()) {
            c = db.rawQuery("SELECT * FROM vehicles WHERE ownerPhone = ? ORDER BY make ASC, model ASC",
                    new String[]{ownerPhone.trim()});
        } else {
            c = db.rawQuery("SELECT * FROM vehicles ORDER BY make ASC, model ASC", null);
        }
        if (c != null) {
            while (c.moveToNext()) {
                list.add(new Vehicle(
                        c.getString(0),
                        c.getString(1),
                        c.getString(2),
                        c.getString(3),
                        c.getString(4),
                        c.getString(5),
                        c.getString(6),
                        c.getInt(7),
                        c.getString(8)
                ));
            }
            c.close();
        }
        db.close();
        return list;
    }

    // ==================== BOOKINGS ====================

    public void upsertBooking(ServiceBooking b) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cols = new ContentValues();
        cols.put("ID", b.id);
        cols.put("ownerPhone", b.ownerPhone);
        cols.put("customerName", b.customerName == null ? "" : b.customerName);
        cols.put("vehiclePlate", b.vehiclePlate);
        cols.put("vehicleModel", b.vehicleModel);
        cols.put("serviceType", b.serviceType);
        cols.put("workshopBranch", b.workshopBranch);
        cols.put("bookingDate", b.bookingDate);
        cols.put("timeSlot", b.timeSlot);
        cols.put("priority", b.priority);
        cols.put("status", b.status);
        cols.put("promoCode", b.promoCode);
        cols.put("baseCost", b.baseCost);
        cols.put("discountAmount", b.discountAmount);
        cols.put("platformFee", b.platformFee);
        cols.put("totalCost", b.totalCost);
        cols.put("notes", b.notes);
        cols.put("aiDiagnosis", b.aiDiagnosis);
        cols.put("rating", b.rating);
        cols.put("createdAt", b.createdAt);

        int rows = db.update("bookings", cols, "ID=?", new String[]{b.id});
        if (rows == 0) {
            db.insert("bookings", null, cols);
        }
        db.close();
    }

    public void updateBookingStatus(String id, String newStatus) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cols = new ContentValues();
        cols.put("status", newStatus);
        db.update("bookings", cols, "ID=?", new String[]{id});
        db.close();
    }

    public void updateBookingRating(String id, int rating) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cols = new ContentValues();
        cols.put("rating", rating);
        db.update("bookings", cols, "ID=?", new String[]{id});
        db.close();
    }

    public void deleteBooking(String id) {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete("bookings", "ID=?", new String[]{id});
        db.close();
    }

    public ServiceBooking getBookingById(String id) {
        if (id == null) return null;
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT * FROM bookings WHERE ID=?", new String[]{id});
        ServiceBooking booking = null;
        if (c != null) {
            if (c.moveToFirst()) {
                booking = cursorToBooking(c);
            }
            c.close();
        }
        db.close();
        return booking;
    }

    public ArrayList<ServiceBooking> queryBookings(String searchKeyword, String statusFilter) {
        return queryBookings(searchKeyword, statusFilter, null);
    }

    public ArrayList<ServiceBooking> queryBookings(String searchKeyword, String statusFilter, String ownerPhoneFilter) {
        ArrayList<ServiceBooking> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        StringBuilder sql = new StringBuilder("SELECT * FROM bookings WHERE 1=1");
        ArrayList<String> args = new ArrayList<>();

        if (ownerPhoneFilter != null && !ownerPhoneFilter.trim().isEmpty()) {
            sql.append(" AND ownerPhone = ?");
            args.add(ownerPhoneFilter.trim());
        }

        if (statusFilter != null && !statusFilter.isEmpty() && !"All".equalsIgnoreCase(statusFilter)) {
            if ("SOS".equalsIgnoreCase(statusFilter)) {
                sql.append(" AND priority = 2");
            } else if ("Active".equalsIgnoreCase(statusFilter)) {
                sql.append(" AND status IN ('Pending', 'Diagnostic', 'In Service Bay', 'Quality Check')");
            } else if ("Cancel".equalsIgnoreCase(statusFilter) || "Cancelled".equalsIgnoreCase(statusFilter)) {
                sql.append(" AND status = ?");
                args.add(ServiceBooking.STATUS_CANCELLED);
            } else {
                sql.append(" AND status = ?");
                args.add(statusFilter);
            }
        }

        if (searchKeyword != null && !searchKeyword.trim().isEmpty()) {
            String like = "%" + searchKeyword.trim() + "%";
            sql.append(" AND (vehiclePlate LIKE ? OR vehicleModel LIKE ? OR serviceType LIKE ? OR workshopBranch LIKE ? OR status LIKE ? OR customerName LIKE ? OR ownerPhone LIKE ?)");
            args.add(like);
            args.add(like);
            args.add(like);
            args.add(like);
            args.add(like);
            args.add(like);
            args.add(like);
        }

        sql.append(" ORDER BY createdAt DESC");
        Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]));
        if (c != null) {
            while (c.moveToNext()) {
                list.add(cursorToBooking(c));
            }
            c.close();
        }
        db.close();
        return list;
    }

    public ArrayList<ServiceBooking> getHistoryBookings(String historyFilter, String ownerPhoneFilter) {
        ArrayList<ServiceBooking> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        StringBuilder sql = new StringBuilder("SELECT * FROM bookings WHERE 1=1");
        ArrayList<String> args = new ArrayList<>();

        if (ownerPhoneFilter != null && !ownerPhoneFilter.trim().isEmpty()) {
            sql.append(" AND ownerPhone = ?");
            args.add(ownerPhoneFilter.trim());
        }

        if ("Completed".equalsIgnoreCase(historyFilter)) {
            sql.append(" AND status = ?");
            args.add(ServiceBooking.STATUS_COMPLETED);
        } else if ("Cancelled".equalsIgnoreCase(historyFilter)) {
            sql.append(" AND status = ?");
            args.add(ServiceBooking.STATUS_CANCELLED);
        } else {
            sql.append(" AND status IN ('Completed', 'Cancelled')");
        }

        sql.append(" ORDER BY createdAt DESC");
        Cursor c = db.rawQuery(sql.toString(), args.toArray(new String[0]));
        if (c != null) {
            while (c.moveToNext()) {
                list.add(cursorToBooking(c));
            }
            c.close();
        }
        db.close();
        return list;
    }

    public RevenueStats getRevenueStats() {
        RevenueStats stats = new RevenueStats();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery("SELECT status, totalCost, platformFee, discountAmount, priority FROM bookings", null);
        if (c != null) {
            while (c.moveToNext()) {
                String st = c.getString(0);
                int total = c.getInt(1);
                int fee = c.getInt(2);
                int disc = c.getInt(3);
                int priority = c.getInt(4);

                stats.totalBookings++;
                if (ServiceBooking.STATUS_CANCELLED.equalsIgnoreCase(st)) {
                    stats.cancelledBookings++;
                } else if (ServiceBooking.STATUS_COMPLETED.equalsIgnoreCase(st)) {
                    stats.completedBookings++;
                } else {
                    stats.activeBookings++;
                }
                if (!ServiceBooking.STATUS_CANCELLED.equalsIgnoreCase(st)) {
                    stats.totalGmv += total;
                    stats.totalPlatformFees += fee;
                    stats.totalDiscounts += disc;
                    if (priority == ServiceBooking.PRIORITY_EXPRESS) {
                        stats.expressBookings++;
                    }
                }
            }
            c.close();
        }
        db.close();
        return stats;
    }

    public void seedDemoDataIfEmpty(String ownerPhone, String customerName) {
        ArrayList<Vehicle> existingVehicles = getAllVehicles();
        if (existingVehicles.isEmpty()) {
            upsertVehicle(new Vehicle(
                    "VH_DEMO_1", ownerPhone, "Toyota", "Axio", "2018",
                    "Dhaka-Metro-Ga-34-8821", "Hybrid", 68400, "2026-08-15"
            ));
            upsertVehicle(new Vehicle(
                    "VH_DEMO_2", ownerPhone, "Honda", "Civic", "2020",
                    "Dhaka-Metro-Gha-19-4410", "Octane / Petrol", 42150, "2026-10-02"
            ));
        }

        ArrayList<ServiceBooking> existingBookings = queryBookings(null, "All", null);
        if (existingBookings.isEmpty()) {
            String cname = (customerName == null || customerName.trim().isEmpty()) ? "Demo Customer" : customerName.trim();
            long now = System.currentTimeMillis();
            upsertBooking(new ServiceBooking(
                    "BK_DEMO_1", ownerPhone, cname, "Dhaka-Metro-Ga-34-8821", "2018 Toyota Axio",
                    "Periodic Maintenance (Oil & Filter)", "Aftabnagar AutoPulse Hub (EWU Gate)",
                    "2026-12-05", "11:00 AM - 12:30 PM", ServiceBooking.PRIORITY_EXPRESS,
                    ServiceBooking.STATUS_IN_BAY, "FIRST20",
                    2500, 500, 150, 2650,
                    "Synthetic 0W-20 oil + hybrid battery filter check",
                    "Routine 70k km hybrid service recommended", 0, now - 3600000
            ));
            upsertBooking(new ServiceBooking(
                    "BK_DEMO_2", ownerPhone, cname, "Dhaka-Metro-Gha-19-4410", "2020 Honda Civic",
                    "Brake Pad & Suspension Repair", "Gulshan-2 Master Diagnostics",
                    "2026-11-28", "04:00 PM - 05:30 PM", ServiceBooking.PRIORITY_STANDARD,
                    ServiceBooking.STATUS_COMPLETED, "",
                    3200, 0, 160, 3360,
                    "Front brake rotor resurfacing & ceramic pads",
                    "AI Detected: Worn front brake pads (91% confidence)", 5, now - 86400000L * 6
            ));
        }
    }

    private ServiceBooking cursorToBooking(Cursor c) {
        return new ServiceBooking(
                c.getString(0),
                c.getString(1),
                c.getString(2),
                c.getString(3),
                c.getString(4),
                c.getString(5),
                c.getString(6),
                c.getString(7),
                c.getString(8),
                c.getInt(9),
                c.getString(10),
                c.getString(11),
                c.getInt(12),
                c.getInt(13),
                c.getInt(14),
                c.getInt(15),
                c.getString(16),
                c.getString(17),
                c.getInt(18),
                c.getLong(19)
        );
    }
}
