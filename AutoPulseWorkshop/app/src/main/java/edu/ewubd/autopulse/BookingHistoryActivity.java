package edu.ewubd.autopulse;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class BookingHistoryActivity extends AppCompatActivity {

    private ListView lvHistory;
    private TextView tvEmptyHistory;
    private Button btnHistAll, btnHistCompleted, btnHistCancelled;
    private BookingAdapter adapter;
    private final ArrayList<ServiceBooking> historyList = new ArrayList<>();
    private String currentFilter = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_history);
        EdgeToEdgeHelper.applyInsets(this);

        lvHistory = findViewById(R.id.lvHistory);
        tvEmptyHistory = findViewById(R.id.tvEmptyHistory);
        btnHistAll = findViewById(R.id.btnHistAll);
        btnHistCompleted = findViewById(R.id.btnHistCompleted);
        btnHistCancelled = findViewById(R.id.btnHistCancelled);

        adapter = new BookingAdapter(this, historyList);
        lvHistory.setAdapter(adapter);

        findViewById(R.id.ivBack).setOnClickListener(v -> finish());
        btnHistAll.setOnClickListener(v -> { currentFilter = "All"; updateFilterStyles(); loadHistory(); });
        btnHistCompleted.setOnClickListener(v -> { currentFilter = "Completed"; updateFilterStyles(); loadHistory(); });
        btnHistCancelled.setOnClickListener(v -> { currentFilter = "Cancelled"; updateFilterStyles(); loadHistory(); });

        updateFilterStyles();

        lvHistory.setOnItemClickListener((parent, view, position, id) -> {
            ServiceBooking b = historyList.get(position);
            Intent i = new Intent(BookingHistoryActivity.this, BookingDetailActivity.class);
            i.putExtra("BOOKING_ID", b.id);
            startActivity(i);
        });
    }

    private void updateFilterStyles() {
        styleTab(btnHistAll, "All".equalsIgnoreCase(currentFilter), R.color.navy_primary);
        styleTab(btnHistCompleted, "Completed".equalsIgnoreCase(currentFilter), R.color.emerald_ok);
        styleTab(btnHistCancelled, "Cancelled".equalsIgnoreCase(currentFilter), R.color.red_urgent);
    }

    private void styleTab(Button btn, boolean selected, int inactiveColorRes) {
        if (selected) {
            btn.setBackgroundResource(R.drawable.bg_btn_primary);
            btn.setTextColor(ContextCompat.getColor(this, R.color.white));
        } else {
            btn.setBackgroundResource(R.drawable.bg_btn_outline);
            btn.setTextColor(ContextCompat.getColor(this, inactiveColorRes));
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        loadHistory();
        SupabaseSyncManager.pullAllFromRemote(this, (ok, msg) -> {
            if (ok) loadHistory();
        });
    }

    private void loadHistory() {
        PrefsManager prefs = new PrefsManager(this);
        String ownerPhoneFilter = prefs.isOwner() ? null : prefs.getPhone();
        WorkshopDB db = new WorkshopDB(this);
        ArrayList<ServiceBooking> items = db.getHistoryBookings(currentFilter, ownerPhoneFilter);
        db.close();

        historyList.clear();
        historyList.addAll(items);
        adapter.notifyDataSetChanged();
        tvEmptyHistory.setVisibility(historyList.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
