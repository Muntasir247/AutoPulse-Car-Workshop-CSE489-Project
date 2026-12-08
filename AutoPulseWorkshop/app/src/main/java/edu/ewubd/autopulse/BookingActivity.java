package edu.ewubd.autopulse;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class BookingActivity extends AppCompatActivity {

    public static final String WORKSHOP_PHONE = "01878927350";

    /** Opens the system dialer via implicit ACTION_DIAL intent for the workshop hotline. */
    public static void dialWorkshop(Context context) {
        Intent dialIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + WORKSHOP_PHONE));
        try {
            context.startActivity(dialIntent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, "No dialer app available. Call " + WORKSHOP_PHONE, Toast.LENGTH_LONG).show();
        }
    }

    private Spinner spVehicle, spServiceCategory, spBranch, spTimeSlot;
    private LinearLayout llBookingCustomerCard, llManualVehicle, llAiBanner;
    private EditText etBookingCustomerName, etBookingCustomerPhone,
            etManualModel, etManualPlate, etDate, etNotes, etPromoCode;
    private RadioGroup rgPriority;
    private RadioButton rbStandard, rbExpress, rbSos;
    private TextView tvHeaderTitle, tvVehicleSectionLabel, tvAiBannerText, tvQuoteBase, tvQuoteExpress,
            tvQuotePlatform, tvQuoteDiscount, tvQuoteTotal, tvPromoFeedback;

    private PrefsManager prefs;
    private final ArrayList<Vehicle> garageVehicles = new ArrayList<>();
    private String editingBookingId = null;
    private ServiceBooking existingBooking = null;
    private String attachedAiDiagnosis = "";
    private boolean isWalkIn = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking);
        EdgeToEdgeHelper.applyInsets(this);

        prefs = new PrefsManager(this);
        isWalkIn = prefs.isOwner() || getIntent().getBooleanExtra("IS_WALKIN", false);

        bindViews();
        loadVehiclesIntoSpinner();
        applyIncomingIntentPresets();
        setupQuoteListeners();
        recalculateQuote();
    }

    private void bindViews() {
        llBookingCustomerCard = findViewById(R.id.llBookingCustomerCard);
        etBookingCustomerName = findViewById(R.id.etBookingCustomerName);
        etBookingCustomerPhone = findViewById(R.id.etBookingCustomerPhone);
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle);
        tvVehicleSectionLabel = findViewById(R.id.tvVehicleSectionLabel);
        llAiBanner = findViewById(R.id.llAiBanner);
        tvAiBannerText = findViewById(R.id.tvAiBannerText);
        spVehicle = findViewById(R.id.spVehicle);
        llManualVehicle = findViewById(R.id.llManualVehicle);
        etManualModel = findViewById(R.id.etManualModel);
        etManualPlate = findViewById(R.id.etManualPlate);
        spServiceCategory = findViewById(R.id.spServiceCategory);
        spBranch = findViewById(R.id.spBranch);
        etDate = findViewById(R.id.etDate);
        spTimeSlot = findViewById(R.id.spTimeSlot);
        rgPriority = findViewById(R.id.rgPriority);
        rbStandard = findViewById(R.id.rbStandard);
        rbExpress = findViewById(R.id.rbExpress);
        rbSos = findViewById(R.id.rbSos);
        etNotes = findViewById(R.id.etNotes);
        etPromoCode = findViewById(R.id.etPromoCode);
        tvQuoteBase = findViewById(R.id.tvQuoteBase);
        tvQuoteExpress = findViewById(R.id.tvQuoteExpress);
        tvQuotePlatform = findViewById(R.id.tvQuotePlatform);
        tvQuoteDiscount = findViewById(R.id.tvQuoteDiscount);
        tvQuoteTotal = findViewById(R.id.tvQuoteTotal);
        tvPromoFeedback = findViewById(R.id.tvPromoFeedback);

        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        etDate.setText(today);

        if (isWalkIn) {
            tvHeaderTitle.setText("Walk-In Customer Booking");
            tvVehicleSectionLabel.setText("Select Customer Vehicle (My Garage)");
            rbSos.setVisibility(View.GONE);
            llBookingCustomerCard.setVisibility(View.VISIBLE);
        } else {
            tvVehicleSectionLabel.setText("Car Model & Plate Number");
            llBookingCustomerCard.setVisibility(View.GONE);
        }

        findViewById(R.id.ivBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        findViewById(R.id.btnApplyPromo).setOnClickListener(v -> recalculateQuote());
        findViewById(R.id.btnCallWorkshop).setOnClickListener(v -> dialWorkshop(this));
        findViewById(R.id.btnConfirmBooking).setOnClickListener(v -> saveBooking());
    }

    private void loadVehiclesIntoSpinner() {
        WorkshopDB db = new WorkshopDB(this);
        garageVehicles.clear();
        if (isWalkIn) {
            garageVehicles.addAll(db.getAllVehicles());
        } else {
            garageVehicles.addAll(db.getVehiclesByOwner(prefs.getPhone()));
        }
        db.close();

        ArrayList<String> labels = new ArrayList<>();
        if (isWalkIn) {
            for (Vehicle v : garageVehicles) {
                labels.add(v.getDisplayTitle());
            }
            labels.add("+ Enter Walk-In Vehicle Manually");
        } else {
            labels.add("Enter Car Details Manually");
            for (Vehicle v : garageVehicles) {
                labels.add("Previous: " + v.getDisplayTitle());
            }
        }

        ArrayAdapter<String> spAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
        spAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spVehicle.setAdapter(spAdapter);

        spVehicle.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (isWalkIn) {
                    boolean isManual = position >= garageVehicles.size();
                    llManualVehicle.setVisibility(isManual ? View.VISIBLE : View.GONE);
                    if (!isManual && editingBookingId == null && position < garageVehicles.size()) {
                        Vehicle v = garageVehicles.get(position);
                        if (etBookingCustomerPhone.getText().toString().trim().isEmpty() && v.ownerPhone != null) {
                            etBookingCustomerPhone.setText(v.ownerPhone);
                        }
                    }
                } else {
                    llManualVehicle.setVisibility(View.VISIBLE);
                    if (position > 0 && (position - 1) < garageVehicles.size()) {
                        Vehicle v = garageVehicles.get(position - 1);
                        etManualModel.setText(v.year + " " + v.make + " " + v.model);
                        etManualPlate.setText(v.plateNumber);
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        if (!isWalkIn) {
            llManualVehicle.setVisibility(View.VISIBLE);
        }
    }

    private void applyIncomingIntentPresets() {
        Intent i = getIntent();
        if (i == null) return;

        if (i.hasExtra("EDIT_BOOKING_ID")) {
            editingBookingId = i.getStringExtra("EDIT_BOOKING_ID");
            WorkshopDB db = new WorkshopDB(this);
            existingBooking = db.getBookingById(editingBookingId);
            db.close();

            if (existingBooking != null) {
                tvHeaderTitle.setText("Edit Service Booking");
                if (isWalkIn) {
                    etBookingCustomerName.setText(existingBooking.customerName == null ? "" : existingBooking.customerName);
                    etBookingCustomerPhone.setText(existingBooking.ownerPhone == null ? "" : existingBooking.ownerPhone);
                    etBookingCustomerName.setEnabled(false);
                    etBookingCustomerPhone.setEnabled(false);
                }

                selectSpinnerByValue(spServiceCategory, R.array.service_categories, existingBooking.serviceType);
                selectSpinnerByValue(spBranch, R.array.workshop_branches, existingBooking.workshopBranch);
                selectSpinnerByValue(spTimeSlot, R.array.time_slots, existingBooking.timeSlot);
                etDate.setText(existingBooking.bookingDate);
                etNotes.setText(existingBooking.notes);
                etPromoCode.setText(existingBooking.promoCode);
                attachedAiDiagnosis = existingBooking.aiDiagnosis == null ? "" : existingBooking.aiDiagnosis;

                if (existingBooking.priority == ServiceBooking.PRIORITY_EMERGENCY_SOS) {
                    rbSos.setChecked(true);
                } else if (existingBooking.priority == ServiceBooking.PRIORITY_EXPRESS) {
                    rbExpress.setChecked(true);
                } else {
                    rbStandard.setChecked(true);
                }

                if (isWalkIn) {
                    boolean matched = false;
                    for (int idx = 0; idx < garageVehicles.size(); idx++) {
                        if (garageVehicles.get(idx).plateNumber.equalsIgnoreCase(existingBooking.vehiclePlate)) {
                            spVehicle.setSelection(idx);
                            matched = true;
                            break;
                        }
                    }
                    if (!matched) {
                        spVehicle.setSelection(garageVehicles.size());
                        etManualModel.setText(existingBooking.vehicleModel);
                        etManualPlate.setText(existingBooking.vehiclePlate);
                    }
                } else {
                    spVehicle.setSelection(0);
                    etManualModel.setText(existingBooking.vehicleModel);
                    etManualPlate.setText(existingBooking.vehiclePlate);
                }
            }
        }

        if (i.getBooleanExtra("PRESET_SOS", false)) {
            selectSpinnerByValue(spServiceCategory, R.array.service_categories, "Emergency Roadside SOS");
            rbSos.setChecked(true);
            etNotes.setText("Urgent roadside breakdown assistance requested.");
        }

        if (i.hasExtra("AI_RECOMMENDED_SERVICE")) {
            String recService = i.getStringExtra("AI_RECOMMENDED_SERVICE");
            int recPriority = i.getIntExtra("AI_PRIORITY", ServiceBooking.PRIORITY_STANDARD);
            String aiSummary = i.getStringExtra("AI_DIAGNOSIS_SUMMARY");
            String plateHint = i.getStringExtra("AI_VEHICLE_PLATE");

            selectSpinnerByValue(spServiceCategory, R.array.service_categories, recService);
            if (recPriority == ServiceBooking.PRIORITY_EMERGENCY_SOS) {
                rbSos.setChecked(true);
            } else if (recPriority == ServiceBooking.PRIORITY_EXPRESS) {
                rbExpress.setChecked(true);
            } else {
                rbStandard.setChecked(true);
            }

            if (aiSummary != null && !aiSummary.isEmpty()) {
                attachedAiDiagnosis = aiSummary;
                llAiBanner.setVisibility(View.VISIBLE);
                tvAiBannerText.setText(aiSummary);
            }

            if (plateHint != null) {
                for (int idx = 0; idx < garageVehicles.size(); idx++) {
                    if (garageVehicles.get(idx).plateNumber.equalsIgnoreCase(plateHint)) {
                        Vehicle v = garageVehicles.get(idx);
                        if (isWalkIn) {
                            spVehicle.setSelection(idx);
                        } else {
                            spVehicle.setSelection(idx + 1);
                            etManualModel.setText(v.year + " " + v.make + " " + v.model);
                            etManualPlate.setText(v.plateNumber);
                        }
                        break;
                    }
                }
            }
        }
    }

    private void selectSpinnerByValue(Spinner spinner, int arrayResId, String target) {
        if (target == null) return;
        String[] items = getResources().getStringArray(arrayResId);
        for (int idx = 0; idx < items.length; idx++) {
            if (items[idx].equalsIgnoreCase(target)) {
                spinner.setSelection(idx);
                return;
            }
        }
    }

    private void setupQuoteListeners() {
        spServiceCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                recalculateQuote();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        rgPriority.setOnCheckedChangeListener((group, checkedId) -> recalculateQuote());
    }

    private int getSelectedPriority() {
        if (rbSos.isChecked()) return ServiceBooking.PRIORITY_EMERGENCY_SOS;
        if (rbExpress.isChecked()) return ServiceBooking.PRIORITY_EXPRESS;
        return ServiceBooking.PRIORITY_STANDARD;
    }

    private PricingEngine.QuoteBreakdown recalculateQuote() {
        String serviceType = spServiceCategory.getSelectedItem().toString();
        int priority = getSelectedPriority();
        String promo = etPromoCode.getText().toString().trim();

        String effectiveTier = isWalkIn ? PrefsManager.TIER_FREE : prefs.getMembershipTier();

        PricingEngine.QuoteBreakdown q = PricingEngine.calculateQuote(
                serviceType,
                priority,
                effectiveTier,
                promo
        );

        tvQuoteBase.setText(q.baseCost + " BDT");
        tvQuoteExpress.setText(q.expressFee + " BDT");
        tvQuotePlatform.setText(q.platformFee + " BDT");
        int totalSavings = q.memberDiscount + q.promoDiscount;
        tvQuoteDiscount.setText("-" + totalSavings + " BDT");
        tvQuoteTotal.setText(q.totalCost + " BDT");
        tvPromoFeedback.setText(q.promoMessage);
        return q;
    }

    private void saveBooking() {
        String customerName;
        String ownerPhone;
        if (isWalkIn) {
            customerName = etBookingCustomerName.getText().toString().trim();
            ownerPhone = etBookingCustomerPhone.getText().toString().trim();
            if (customerName.isEmpty()) {
                etBookingCustomerName.setError("Customer name required");
                etBookingCustomerName.requestFocus();
                return;
            }
            if (ownerPhone.isEmpty()) {
                etBookingCustomerPhone.setError("Customer phone required");
                etBookingCustomerPhone.requestFocus();
                return;
            }
        } else {
            customerName = prefs.getFullName();
            ownerPhone = prefs.getPhone();
        }

        String vehicleModel;
        String vehiclePlate;
        int selectedIdx = spVehicle.getSelectedItemPosition();

        if (isWalkIn && selectedIdx < garageVehicles.size()) {
            Vehicle v = garageVehicles.get(selectedIdx);
            vehicleModel = v.year + " " + v.make + " " + v.model;
            vehiclePlate = v.plateNumber;
        } else {
            vehicleModel = etManualModel.getText().toString().trim();
            vehiclePlate = etManualPlate.getText().toString().trim();
            if (vehicleModel.isEmpty()) {
                etManualModel.setError("Car model required");
                etManualModel.requestFocus();
                return;
            }
            if (vehiclePlate.isEmpty()) {
                etManualPlate.setError("Plate number required");
                etManualPlate.requestFocus();
                return;
            }
        }

        String date = etDate.getText().toString().trim();
        if (date.isEmpty()) {
            etDate.setError("Date is required");
            etDate.requestFocus();
            return;
        }

        String serviceType = spServiceCategory.getSelectedItem().toString();
        String branch = spBranch.getSelectedItem().toString();
        String slot = spTimeSlot.getSelectedItem().toString();
        int priority = getSelectedPriority();
        String notes = etNotes.getText().toString().trim();
        String promo = etPromoCode.getText().toString().trim().toUpperCase();

        PricingEngine.QuoteBreakdown q = recalculateQuote();
        int totalSavings = q.memberDiscount + q.promoDiscount;

        boolean isNew = (editingBookingId == null || existingBooking == null);
        String bookingId = isNew ? ("BK" + System.currentTimeMillis()) : existingBooking.id;
        String status = isNew ? ServiceBooking.STATUS_PENDING : existingBooking.status;
        int rating = isNew ? 0 : existingBooking.rating;
        long createdAt = isNew ? System.currentTimeMillis() : existingBooking.createdAt;
        if (!isNew && !isWalkIn) {
            ownerPhone = existingBooking.ownerPhone;
            customerName = existingBooking.customerName;
        }

        ServiceBooking booking = new ServiceBooking(
                bookingId,
                ownerPhone,
                customerName,
                vehiclePlate,
                vehicleModel,
                serviceType,
                branch,
                date,
                slot,
                priority,
                status,
                promo,
                q.baseCost + q.expressFee,
                totalSavings,
                q.platformFee,
                q.totalCost,
                notes,
                attachedAiDiagnosis,
                rating,
                createdAt
        );

        WorkshopDB db = new WorkshopDB(this);
        db.upsertBooking(booking);
        Vehicle maybeNewVehicle = db.upsertVehicleIfMissingByPlate(ownerPhone, vehicleModel, vehiclePlate);
        db.close();

        SupabaseSyncManager.upsertBooking(booking, null);
        if (maybeNewVehicle != null) {
            SupabaseSyncManager.upsertVehicle(maybeNewVehicle, null);
        }

        Toast.makeText(getApplicationContext(),
                isNew ? "Booking submitted (Pending Owner confirmation)" : "Booking updated",
                Toast.LENGTH_SHORT).show();

        String notifTitle = priority == ServiceBooking.PRIORITY_EMERGENCY_SOS
                ? "Emergency SOS Dispatched!"
                : (isNew ? "Workshop Booking Submitted" : "Booking Updated");
        String notifBody = vehicleModel + " (" + serviceType + ") at " + branch + " • Status: " + status;
        NotificationHelper.showBookingNotification(this, bookingId, notifTitle, notifBody);

        finish();
    }
}
