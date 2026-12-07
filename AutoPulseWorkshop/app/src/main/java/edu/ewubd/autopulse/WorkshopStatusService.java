package edu.ewubd.autopulse;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import java.util.concurrent.atomic.AtomicBoolean;

public class WorkshopStatusService extends Service {

    public static final String ACTION_BOOKING_UPDATED = "edu.ewubd.autopulse.ACTION_BOOKING_UPDATED";
    public static final String EXTRA_BOOKING_ID = "BOOKING_ID";
    public static final String EXTRA_NEW_STATUS = "NEW_STATUS";

    private Handler handler;
    private final AtomicBoolean isRunning = new AtomicBoolean(false);

    @Override
    public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        final String bookingId = intent.getStringExtra(EXTRA_BOOKING_ID);
        if (bookingId == null || bookingId.isEmpty()) {
            stopSelf();
            return START_NOT_STICKY;
        }

        if (isRunning.getAndSet(true)) {
            return START_NOT_STICKY;
        }

        // Background thread simulates live workshop bay telemetry & advances status every 6 seconds
        Thread worker = new Thread(() -> {
            try {
                for (int step = 0; step < 4; step++) {
                    Thread.sleep(6000);

                    WorkshopDB db = new WorkshopDB(getApplicationContext());
                    ServiceBooking booking = db.getBookingById(bookingId);
                    if (booking == null
                            || ServiceBooking.STATUS_COMPLETED.equalsIgnoreCase(booking.status)
                            || ServiceBooking.STATUS_CANCELLED.equalsIgnoreCase(booking.status)) {
                        db.close();
                        break;
                    }

                    String nextStatus = booking.getNextStatus();
                    db.updateBookingStatus(bookingId, nextStatus);
                    booking.status = nextStatus;
                    db.close();
                    SupabaseSyncManager.upsertBooking(booking, null);

                    // Notify Activities via explicit package Broadcast
                    Intent broadcast = new Intent(ACTION_BOOKING_UPDATED);
                    broadcast.setPackage(getPackageName());
                    broadcast.putExtra(EXTRA_BOOKING_ID, bookingId);
                    broadcast.putExtra(EXTRA_NEW_STATUS, nextStatus);
                    sendBroadcast(broadcast);

                    // Trigger Android system Notification
                    String title = ServiceBooking.STATUS_COMPLETED.equalsIgnoreCase(nextStatus)
                            ? "Car Service Completed!"
                            : "Bay Update: " + nextStatus;
                    String msg = booking.vehicleModel + " (" + booking.vehiclePlate + ") moved to: "
                            + nextStatus + " at " + booking.workshopBranch;
                    NotificationHelper.showBookingNotification(getApplicationContext(), bookingId, title, msg);

                    if (ServiceBooking.STATUS_COMPLETED.equalsIgnoreCase(nextStatus)) {
                        break;
                    }
                }
            } catch (InterruptedException ignored) {
            } finally {
                isRunning.set(false);
                handler.post(this::stopSelf);
            }
        });
        worker.start();

        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
