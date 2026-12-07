package edu.ewubd.autopulse;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class HomeActivity extends AppCompatActivity {

    private static final int REQ_NOTIF_PERM = 201;

    private TextView tvWelcomeUser, tvRoleSubtitle, tvEmptyBookings;
    private Button btnPlanBadge, btnQuickLeft, btnQuickMid, btnBookNew;
    private EditText etSearch;
    private ListView lvBookings;
    private BookingAdapter adapter;
    private final ArrayList<ServiceBooking> bookings = new ArrayList<>();
    private String currentFilter = "All";
    private PrefsManager prefs;

    private final BroadcastReceiver bookingUpdateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String newStatus = intent.getStringExtra(WorkshopStatusService.EXTRA_NEW_STATUS);
            refreshDashboard();
            if (newStatus != null) {
                Toast.makeText(HomeActivity.this, "Live Bay Update: " + newStatus, Toast.LENGTH_SHORT).show();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        EdgeToEdgeHelper.applyInsets(this);

        prefs = new PrefsManager(this);

        tvWelcomeUser = findViewById(R.id.tvWelcomeUser);
        tvRoleSubtitle = findViewById(R.id.tvRoleSubtitle);
        btnPlanBadge = findViewById(R.id.btnPlanBadge);
        btnQuickLeft = findViewById(R.id.btnQuickLeft);
        btnQuickMid = findViewById(R.id.btnQuickMid);
        btnBookNew = findViewById(R.id.btnBookNew);
        tvEmptyBookings = findViewById(R.id.tvEmptyBookings);
        etSearch = findViewById(R.id.etSearch);
        lvBookings = findViewById(R.id.lvBookings);

        adapter = new BookingAdapter(this, bookings);
        lvBookings.setAdapter(adapter);

        requestNotificationPermissionIfNeeded();
        setupClickListeners();
        setupFilterButtons();
        ContextCompat.registerReceiver(
                this,
                bookingUpdateReceiver,
                new IntentFilter(WorkshopStatusService.ACTION_BOOKING_UPDATED),
                ContextCompat.RECEIVER_NOT_EXPORTED
        );
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS},
                        REQ_NOTIF_PERM
                );
            }
        }
    }

    private void setupClickListeners() {
        btnBookNew.setOnClickListener(v -> {
            Intent i = new Intent(HomeActivity.this, BookingActivity.class);
            if (prefs.isOwner()) {
                i.putExtra("IS_WALKIN", true);
            }
            startActivity(i);
        });

        btnQuickLeft.setOnClickListener(v -> {
            if (prefs.isOwner()) {
                if (!prefs.isPremium()) {
                    showUpgradeDialog(
                            "Premium Owner Feature",
                            "Revenue Analytics & Featured Workshop Perks require a PREMIUM Owner plan (999 BDT/mo)."
                    );
                } else {
                    startActivity(new Intent(HomeActivity.this, OwnerAnalyticsActivity.class));
                }
            } else {
                if (!prefs.isPremium()) {
                    showUpgradeDialog(
                            "Premium Feature",
                            "AI Mechanic is available for PREMIUM customers only. Upgrade to PREMIUM (999 BDT/mo) to unlock AI Mechanic, 20% service discount, and free Express Bay & SOS!"
                    );
                } else {
                    startActivity(new Intent(HomeActivity.this, AiMechanicActivity.class));
                }
            }
        });

        btnQuickMid.setOnClickListener(v -> {
            if (prefs.isOwner()) {
                startActivity(new Intent(HomeActivity.this, GarageActivity.class));
            } else {
                startActivity(new Intent(HomeActivity.this, BookingHistoryActivity.class));
            }
        });

        btnPlanBadge.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, BusinessPlanActivity.class))
        );

        findViewById(R.id.btnSearch).setOnClickListener(v -> refreshDashboard());

        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            prefs.setLoggedIn(false);
            startActivity(new Intent(HomeActivity.this, LoginActivity.class));
            finish();
        });

        lvBookings.setOnItemClickListener((parent, view, position, id) -> {
            ServiceBooking selected = bookings.get(position);
            Intent i = new Intent(HomeActivity.this, BookingDetailActivity.class);
            i.putExtra("BOOKING_ID", selected.id);
            startActivity(i);
        });

        lvBookings.setOnItemLongClickListener((parent, view, position, id) -> {
            ServiceBooking selected = bookings.get(position);
            if (ServiceBooking.STATUS_CANCELLED.equalsIgnoreCase(selected.status)
                    || ServiceBooking.STATUS_COMPLETED.equalsIgnoreCase(selected.status)) {
                Toast.makeText(HomeActivity.this, "Completed or cancelled bookings cannot be cancelled.", Toast.LENGTH_SHORT).show();
                return true;
            }
            new AlertDialog.Builder(HomeActivity.this)
                    .setTitle("Cancel Booking")
                    .setMessage("Are you sure you want to cancel booking for " + selected.vehicleModel + "?")
                    .setPositiveButton("Yes, Cancel", (dialog, which) -> {
                        WorkshopDB db = new WorkshopDB(HomeActivity.this);
                        db.updateBookingStatus(selected.id, ServiceBooking.STATUS_CANCELLED);
                        ServiceBooking updated = db.getBookingById(selected.id);
                        db.close();
                        if (updated != null) {
                            SupabaseSyncManager.upsertBooking(updated, null);
                        }
                        refreshDashboard();
                        Toast.makeText(HomeActivity.this, "Booking cancelled", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Keep", null)
                    .show();
            return true;
        });
    }

    private void showUpgradeDialog(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Upgrade to Premium", (d, w) ->
                        startActivity(new Intent(HomeActivity.this, BusinessPlanActivity.class))
                )
                .setNegativeButton("Not Now", null)
                .show();
    }

    private void setupFilterButtons() {
        LinearLayout llFilter = findViewById(R.id.llFilterButtons);
        for (int i = 0; i < llFilter.getChildCount(); i++) {
            View child = llFilter.getChildAt(i);
            if (child instanceof Button) {
                Button btn = (Button) child;
                btn.setOnClickListener(v -> {
                    currentFilter = btn.getText().toString().trim();
                    updateFilterButtonStyles();
                    refreshDashboard();
                });
            }
        }
        updateFilterButtonStyles();
    }

    private void updateFilterButtonStyles() {
        LinearLayout llFilter = findViewById(R.id.llFilterButtons);
        for (int i = 0; i < llFilter.getChildCount(); i++) {
            View child = llFilter.getChildAt(i);
            if (child instanceof Button) {
                Button btn = (Button) child;
                String label = btn.getText().toString().trim();
                boolean isSelected = label.equalsIgnoreCase(currentFilter);
                if (isSelected) {
                    btn.setBackgroundResource(R.drawable.bg_btn_primary);
                    btn.setTextColor(ContextCompat.getColor(this, R.color.white));
                } else {
                    btn.setBackgroundResource(R.drawable.bg_btn_outline);
                    if ("SOS".equalsIgnoreCase(label) || "Cancel".equalsIgnoreCase(label)) {
                        btn.setTextColor(ContextCompat.getColor(this, R.color.red_urgent));
                    } else {
                        btn.setTextColor(ContextCompat.getColor(this, R.color.navy_primary));
                    }
                }
            }
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        refreshDashboard();
        SupabaseSyncManager.pullAllFromRemote(this, (ok, msg) -> {
            if (ok) refreshDashboard();
        });
    }

    private void refreshDashboard() {
        boolean owner = prefs.isOwner();
        boolean premium = prefs.isPremium();

        tvWelcomeUser.setText("Hi, " + prefs.getFullName());
        tvRoleSubtitle.setText(owner ? "Workshop Owner Portal" : "Customer Portal");
        btnPlanBadge.setText(premium ? "PREMIUM" : "FREE");
        btnPlanBadge.setBackgroundResource(premium ? R.drawable.bg_btn_primary : R.drawable.bg_btn_navy);

        if (owner) {
            btnQuickLeft.setText("Analytics");
            btnQuickMid.setText("My Garage");
            btnBookNew.setText("+ Walk-in Booking");
        } else {
            btnQuickLeft.setText("AI Mechanic");
            btnQuickMid.setText("Booking History");
            btnBookNew.setText("+ Book Service");
        }

        WorkshopDB db = new WorkshopDB(this);
        String keyword = etSearch.getText().toString().trim();
        String ownerPhoneFilter = owner ? null : prefs.getPhone();
        ArrayList<ServiceBooking> loaded = db.queryBookings(keyword, currentFilter, ownerPhoneFilter);
        db.close();

        bookings.clear();
        bookings.addAll(loaded);
        adapter.notifyDataSetChanged();

        tvEmptyBookings.setVisibility(bookings.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(bookingUpdateReceiver);
        } catch (Exception ignored) {}
    }
}
