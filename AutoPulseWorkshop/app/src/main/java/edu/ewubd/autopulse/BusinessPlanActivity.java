package edu.ewubd.autopulse;

import android.os.Bundle;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class BusinessPlanActivity extends AppCompatActivity {

    private TextView tvCurrentPlan, tvAccountSummary, tvPlanPerks, tvPromoHint;
    private Switch swNotifications;
    private PrefsManager prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_business_plan);
        EdgeToEdgeHelper.applyInsets(this);

        prefs = new PrefsManager(this);

        tvCurrentPlan = findViewById(R.id.tvCurrentPlan);
        tvAccountSummary = findViewById(R.id.tvAccountSummary);
        tvPlanPerks = findViewById(R.id.tvPlanPerks);
        tvPromoHint = findViewById(R.id.tvPromoHint);
        swNotifications = findViewById(R.id.swNotifications);

        findViewById(R.id.ivBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnPlanFree).setOnClickListener(v -> switchPlan(PrefsManager.TIER_FREE));
        findViewById(R.id.btnPlanPremium).setOnClickListener(v -> switchPlan(PrefsManager.TIER_PREMIUM));

        swNotifications.setChecked(prefs.isNotificationsEnabled());

        findViewById(R.id.btnSaveSettings).setOnClickListener(v -> {
            prefs.setNotificationsEnabled(swNotifications.isChecked());
            Toast.makeText(this, "Settings saved", Toast.LENGTH_SHORT).show();
        });

        refreshPlanView();
    }

    private void switchPlan(String newTier) {
        prefs.setMembershipTier(newTier);
        SupabaseSyncManager.syncUser(
                prefs.getActiveRole(),
                prefs.getFullName(),
                prefs.getPhone(),
                prefs.getPassword(prefs.getActiveRole()),
                prefs.getMembershipTier(),
                null
        );

        NotificationHelper.showBookingNotification(
                this,
                null,
                "AutoPulse Plan Updated",
                "You are now on " + (prefs.isPremium() ? "PREMIUM" : "FREE") + " plan."
        );
        refreshPlanView();
        Toast.makeText(this, "Switched to " + (prefs.isPremium() ? "PREMIUM" : "FREE"), Toast.LENGTH_SHORT).show();
    }

    private void refreshPlanView() {
        tvCurrentPlan.setText("Current Plan: " + prefs.getMembershipLabel());

        if (prefs.isOwner()) {
            tvAccountSummary.setText("Workshop Owner Account • " + prefs.getFullName());
            tvPromoHint.setVisibility(View.GONE);
            tvPlanPerks.setText(
                    "FREE Owner (0 BDT/mo):\n"
                            + "• Manage customer bookings & walk-in jobs\n"
                            + "• View all customer vehicles in My Garage\n\n"
                            + "PREMIUM Owner (999 BDT/mo):\n"
                            + "• Unlocks full Revenue & Commission Analytics\n"
                            + "• Featured Workshop Listing & priority placement"
            );
        } else {
            tvAccountSummary.setText("Customer Account • " + prefs.getFullName());
            tvPromoHint.setVisibility(View.VISIBLE);
            tvPlanPerks.setText(
                    "FREE Customer (0 BDT/mo):\n"
                            + "• Book workshop services & track live status\n"
                            + "• Standard pricing + promo codes\n\n"
                            + "PREMIUM Customer (999 BDT/mo):\n"
                            + "• Unlocks AI Mechanic Symptom Diagnostics\n"
                            + "• 20% off every workshop service\n"
                            + "• Free Express Priority Bay & Free Emergency SOS"
            );
        }
    }
}
