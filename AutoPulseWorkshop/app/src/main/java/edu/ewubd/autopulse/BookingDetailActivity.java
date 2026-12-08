package edu.ewubd.autopulse;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class BookingDetailActivity extends AppCompatActivity {

    private String bookingId;
    private ServiceBooking booking;
    private PrefsManager prefs;

    private LinearLayout llCustomerInfoCard, llOwnerBayControls, llCustomerRating, llDetailBottomActions;
    private TextView tvDetailCustomerName, tvDetailCustomerPhone, tvDetailStatus, tvDetailVehicle, tvDetailService, tvDetailBranchSlot,
            tvDetailNotes, tvDetailAi, tvInvBase, tvInvFee, tvInvDiscount, tvInvTotal, tvRatingStatus;
    private ProgressBar pbDetailProgress;

    private final BroadcastReceiver statusReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String updatedId = intent.getStringExtra(WorkshopStatusService.EXTRA_BOOKING_ID);
            if (bookingId != null && bookingId.equals(updatedId)) {
                loadBookingDetails();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_detail);
        EdgeToEdgeHelper.applyInsets(this);

        prefs = new PrefsManager(this);
        bookingId = getIntent().getStringExtra("BOOKING_ID");
        if (bookingId == null || bookingId.isEmpty()) {
            finish();
            return;
        }

        bindViews();
        ContextCompat.registerReceiver(
                this,
                statusReceiver,
                new IntentFilter(WorkshopStatusService.ACTION_BOOKING_UPDATED),
                ContextCompat.RECEIVER_NOT_EXPORTED
        );
    }

    private void bindViews() {
        llCustomerInfoCard = findViewById(R.id.llCustomerInfoCard);
        tvDetailCustomerName = findViewById(R.id.tvDetailCustomerName);
        tvDetailCustomerPhone = findViewById(R.id.tvDetailCustomerPhone);
        llOwnerBayControls = findViewById(R.id.llOwnerBayControls);
        llCustomerRating = findViewById(R.id.llCustomerRating);
        llDetailBottomActions = findViewById(R.id.llDetailBottomActions);
        tvDetailStatus = findViewById(R.id.tvDetailStatus);
        pbDetailProgress = findViewById(R.id.pbDetailProgress);
        tvDetailVehicle = findViewById(R.id.tvDetailVehicle);
        tvDetailService = findViewById(R.id.tvDetailService);
        tvDetailBranchSlot = findViewById(R.id.tvDetailBranchSlot);
        tvDetailNotes = findViewById(R.id.tvDetailNotes);
        tvDetailAi = findViewById(R.id.tvDetailAi);
        tvInvBase = findViewById(R.id.tvInvBase);
        tvInvFee = findViewById(R.id.tvInvFee);
        tvInvDiscount = findViewById(R.id.tvInvDiscount);
        tvInvTotal = findViewById(R.id.tvInvTotal);
        tvRatingStatus = findViewById(R.id.tvRatingStatus);

        findViewById(R.id.ivBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnStartLiveTracker).setOnClickListener(v -> {
            if (!prefs.isOwner()) return;
            Intent svc = new Intent(BookingDetailActivity.this, WorkshopStatusService.class);
            svc.putExtra(WorkshopStatusService.EXTRA_BOOKING_ID, bookingId);
            startService(svc);
            Toast.makeText(this, "Live Bay Tracking Service started", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnAdvanceStage).setOnClickListener(v -> {
            if (!prefs.isOwner()) return;
            advanceSingleStage();
        });

        findViewById(R.id.btnRate3).setOnClickListener(v -> submitRating(3));
        findViewById(R.id.btnRate4).setOnClickListener(v -> submitRating(4));
        findViewById(R.id.btnRate5).setOnClickListener(v -> submitRating(5));
        findViewById(R.id.btnCallWorkshop).setOnClickListener(v -> BookingActivity.dialWorkshop(this));

        findViewById(R.id.btnEditBooking).setOnClickListener(v -> {
            Intent editIntent = new Intent(BookingDetailActivity.this, BookingActivity.class);
            editIntent.putExtra("EDIT_BOOKING_ID", bookingId);
            startActivity(editIntent);
        });

        findViewById(R.id.btnCancelBooking).setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Cancel Booking")
                    .setMessage("Are you sure you want to cancel this booking?")
                    .setPositiveButton("Yes, Cancel", (d, w) -> {
                        WorkshopDB db = new WorkshopDB(this);
                        db.updateBookingStatus(bookingId, ServiceBooking.STATUS_CANCELLED);
                        ServiceBooking updated = db.getBookingById(bookingId);
                        db.close();
                        if (updated != null) {
                            SupabaseSyncManager.upsertBooking(updated, null);
                        }
                        NotificationHelper.showBookingNotification(
                                this,
                                bookingId,
                                "Booking Cancelled",
                                (booking != null ? booking.vehicleModel : "Vehicle") + " booking has been cancelled."
                        );
                        Toast.makeText(this, "Booking cancelled", Toast.LENGTH_SHORT).show();
                        loadBookingDetails();
                    })
                    .setNegativeButton("Keep Booking", null)
                    .show();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        loadBookingDetails();
    }

    private void loadBookingDetails() {
        WorkshopDB db = new WorkshopDB(this);
        booking = db.getBookingById(bookingId);
        db.close();

        if (booking == null) {
            finish();
            return;
        }

        boolean isOwner = prefs.isOwner();
        boolean isFinished = ServiceBooking.STATUS_COMPLETED.equalsIgnoreCase(booking.status);
        boolean isClosed = ServiceBooking.STATUS_COMPLETED.equalsIgnoreCase(booking.status)
                || ServiceBooking.STATUS_CANCELLED.equalsIgnoreCase(booking.status);

        if (isOwner) {
            llCustomerInfoCard.setVisibility(View.VISIBLE);
            String cName = (booking.customerName == null || booking.customerName.trim().isEmpty())
                    ? "Customer" : booking.customerName.trim();
            String cPhone = (booking.ownerPhone == null || booking.ownerPhone.trim().isEmpty())
                    ? "Not provided" : booking.ownerPhone.trim();
            tvDetailCustomerName.setText("Name: " + cName);
            tvDetailCustomerPhone.setText("Phone: " + cPhone);
        } else {
            llCustomerInfoCard.setVisibility(View.GONE);
        }

        // Bay progression controls are Workshop Owner only (and only while not closed)
        llOwnerBayControls.setVisibility((isOwner && !isClosed) ? View.VISIBLE : View.GONE);

        // Rating is Customer only, and only after work is Completed
        llCustomerRating.setVisibility((!isOwner && isFinished) ? View.VISIBLE : View.GONE);

        // Edit & Cancel available for both Customer and Owner unless already Completed or Cancelled
        llDetailBottomActions.setVisibility(isClosed ? View.GONE : View.VISIBLE);

        int pct = booking.getProgressPercent();
        tvDetailStatus.setText("Status: " + booking.status + " (" + pct + "%)");
        pbDetailProgress.setProgress(pct);

        tvDetailVehicle.setText(booking.vehicleModel + " (" + booking.vehiclePlate + ")");
        tvDetailService.setText("Service: " + booking.serviceType + " • " + booking.getPriorityLabel());
        tvDetailBranchSlot.setText(booking.workshopBranch + "\n" + booking.bookingDate + " • " + booking.timeSlot);
        tvDetailNotes.setText("Notes: " + (booking.notes == null || booking.notes.isEmpty() ? "None" : booking.notes));

        if (booking.aiDiagnosis == null || booking.aiDiagnosis.isEmpty()) {
            tvDetailAi.setVisibility(View.GONE);
        } else {
            tvDetailAi.setVisibility(View.VISIBLE);
            tvDetailAi.setText("AI Diagnosis: " + booking.aiDiagnosis);
        }

        tvInvBase.setText(booking.baseCost + " BDT");
        tvInvFee.setText(booking.platformFee + " BDT");
        tvInvDiscount.setText("-" + booking.discountAmount + " BDT");
        tvInvTotal.setText(booking.totalCost + " BDT");

        if (booking.rating > 0) {
            tvRatingStatus.setText("Your Rating: " + booking.rating + " / 5 Stars (Thank you!)");
        } else {
            tvRatingStatus.setText("Rate Service Quality");
        }
    }

    private void advanceSingleStage() {
        if (booking == null) return;
        String next = booking.getNextStatus();
        if (next.equals(booking.status)) {
            Toast.makeText(this, "Service already completed!", Toast.LENGTH_SHORT).show();
            return;
        }
        WorkshopDB db = new WorkshopDB(this);
        db.updateBookingStatus(bookingId, next);
        db.close();
        booking.status = next;
        SupabaseSyncManager.upsertBooking(booking, null);
        NotificationHelper.showBookingNotification(
                this,
                bookingId,
                "Service Update: " + next,
                booking.vehicleModel + " is now: " + next
        );
        loadBookingDetails();
    }

    private void submitRating(int stars) {
        if (prefs.isOwner()) return;
        WorkshopDB db = new WorkshopDB(this);
        db.updateBookingRating(bookingId, stars);
        db.close();
        if (booking != null) {
            booking.rating = stars;
            SupabaseSyncManager.upsertBooking(booking, null);
        }
        loadBookingDetails();
        Toast.makeText(this, "Rated " + stars + " stars!", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(statusReceiver);
        } catch (Exception ignored) {}
    }
}
