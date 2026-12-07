package edu.ewubd.autopulse;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class OwnerAnalyticsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        PrefsManager prefs = new PrefsManager(this);
        if (!prefs.isOwner() || !prefs.isPremium()) {
            Toast.makeText(this, "Revenue Analytics requires a PREMIUM Owner plan.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_owner_analytics);
        EdgeToEdgeHelper.applyInsets(this);

        findViewById(R.id.ivBack).setOnClickListener(v -> finish());
        loadStats();
        SupabaseSyncManager.pullAllFromRemote(this, (ok, msg) -> {
            if (ok) loadStats();
        });
    }

    private void loadStats() {
        WorkshopDB db = new WorkshopDB(this);
        WorkshopDB.RevenueStats s = db.getRevenueStats();
        int vehicles = db.getAllVehicles().size();
        db.close();

        ((TextView) findViewById(R.id.tvAnalyticsHeadline)).setText("Total Gross Revenue: " + s.totalGmv + " BDT");
        ((TextView) findViewById(R.id.tvAnTotalOrders)).setText(String.valueOf(s.totalBookings));
        ((TextView) findViewById(R.id.tvAnActive)).setText(String.valueOf(s.activeBookings));
        ((TextView) findViewById(R.id.tvAnCompleted)).setText(String.valueOf(s.completedBookings));
        ((TextView) findViewById(R.id.tvAnCancelled)).setText(String.valueOf(s.cancelledBookings));
        ((TextView) findViewById(R.id.tvAnExpress)).setText(String.valueOf(s.expressBookings));
        ((TextView) findViewById(R.id.tvAnCommission)).setText(s.totalPlatformFees + " BDT");
        ((TextView) findViewById(R.id.tvAnDiscounts)).setText(s.totalDiscounts + " BDT");
        ((TextView) findViewById(R.id.tvAnVehicles)).setText(String.valueOf(vehicles));
    }
}
