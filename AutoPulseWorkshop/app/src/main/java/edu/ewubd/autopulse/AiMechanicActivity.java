package edu.ewubd.autopulse;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

public class AiMechanicActivity extends AppCompatActivity {

    private Spinner spAiVehicle;
    private EditText etSymptoms;
    private ProgressBar pbAiLoading;
    private LinearLayout llAiResult;
    private TextView tvAiError, tvAiEngineMode, tvAiIssue, tvAiConfidence, tvAiUrgency, tvAiMeta, tvAiExplanation;

    private final ArrayList<Vehicle> vehicles = new ArrayList<>();
    private AiDiagnosticEngine.DiagnosisResult lastDiagnosis = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        PrefsManager prefs = new PrefsManager(this);
        if (prefs.isOwner() || !prefs.isPremium()) {
            Toast.makeText(this, "AI Mechanic is available for PREMIUM customers only.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_ai_mechanic);
        EdgeToEdgeHelper.applyInsets(this);

        spAiVehicle = findViewById(R.id.spAiVehicle);
        etSymptoms = findViewById(R.id.etSymptoms);
        pbAiLoading = findViewById(R.id.pbAiLoading);
        tvAiError = findViewById(R.id.tvAiError);
        llAiResult = findViewById(R.id.llAiResult);
        tvAiEngineMode = findViewById(R.id.tvAiEngineMode);
        tvAiIssue = findViewById(R.id.tvAiIssue);
        tvAiConfidence = findViewById(R.id.tvAiConfidence);
        tvAiUrgency = findViewById(R.id.tvAiUrgency);
        tvAiMeta = findViewById(R.id.tvAiMeta);
        tvAiExplanation = findViewById(R.id.tvAiExplanation);

        findViewById(R.id.ivBack).setOnClickListener(v -> finish());
        loadVehicles();
        setupSymptomChips();

        findViewById(R.id.btnRunAi).setOnClickListener(v -> runDiagnosis());
        findViewById(R.id.btnBookRecommended).setOnClickListener(v -> bookRecommendedService());
    }

    private void loadVehicles() {
        PrefsManager prefs = new PrefsManager(this);
        WorkshopDB db = new WorkshopDB(this);
        vehicles.clear();
        vehicles.addAll(db.getVehiclesByOwner(prefs.getPhone()));
        db.close();

        ArrayList<String> labels = new ArrayList<>();
        for (Vehicle v : vehicles) {
            labels.add(v.getDisplayTitle() + " • " + v.mileage + " km");
        }
        if (labels.isEmpty()) {
            labels.add("General Sedan (Default Telemetry)");
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spAiVehicle.setAdapter(adapter);
    }

    private void setupSymptomChips() {
        LinearLayout llChips = findViewById(R.id.llSymptomChips);
        for (int i = 0; i < llChips.getChildCount(); i++) {
            View child = llChips.getChildAt(i);
            if (child instanceof Button) {
                Button btn = (Button) child;
                btn.setOnClickListener(v -> etSymptoms.setText(btn.getText().toString()));
            }
        }
    }

    private void runDiagnosis() {
        String symptoms = etSymptoms.getText().toString().trim();
        if (symptoms.isEmpty()) {
            etSymptoms.setError("Please describe a symptom or tap a preset");
            etSymptoms.requestFocus();
            return;
        }

        int mileage = 50000;
        String fuel = "Octane / Petrol";
        int idx = spAiVehicle.getSelectedItemPosition();
        if (idx >= 0 && idx < vehicles.size()) {
            Vehicle selected = vehicles.get(idx);
            mileage = selected.mileage;
            fuel = selected.fuelType;
        }

        pbAiLoading.setVisibility(View.VISIBLE);
        tvAiError.setVisibility(View.GONE);
        llAiResult.setVisibility(View.GONE);

        AiDiagnosticEngine.diagnoseAsync(this, symptoms, mileage, fuel, new AiDiagnosticEngine.DiagnosisCallback() {
            @Override
            public void onResult(AiDiagnosticEngine.DiagnosisResult result) {
                pbAiLoading.setVisibility(View.GONE);
                tvAiError.setVisibility(View.GONE);
                llAiResult.setVisibility(View.VISIBLE);
                lastDiagnosis = result;

                tvAiEngineMode.setText(result.engineMode);
                tvAiIssue.setText(result.primaryIssue);
                tvAiConfidence.setText("Confidence: " + result.confidencePercent + "%");
                tvAiUrgency.setText(result.urgencyLevel);
                tvAiMeta.setText("Recommended: " + result.recommendedService
                        + "\nEst: " + result.estimatedCostRange + " • " + result.estimatedDuration);
                tvAiExplanation.setText(result.explanation);
            }

            @Override
            public void onError(String errorMessage) {
                pbAiLoading.setVisibility(View.GONE);
                llAiResult.setVisibility(View.GONE);
                tvAiError.setVisibility(View.VISIBLE);
                tvAiError.setText(errorMessage);
                Toast.makeText(AiMechanicActivity.this, errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void bookRecommendedService() {
        if (lastDiagnosis == null) {
            Toast.makeText(this, "Run an AI scan first", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent i = new Intent(AiMechanicActivity.this, BookingActivity.class);
        i.putExtra("AI_RECOMMENDED_SERVICE", lastDiagnosis.recommendedService);
        i.putExtra("AI_PRIORITY", lastDiagnosis.recommendedPriority);
        i.putExtra("AI_DIAGNOSIS_SUMMARY",
                lastDiagnosis.primaryIssue + " (" + lastDiagnosis.confidencePercent + "% conf.) - " + lastDiagnosis.urgencyLevel);

        int idx = spAiVehicle.getSelectedItemPosition();
        if (idx >= 0 && idx < vehicles.size()) {
            i.putExtra("AI_VEHICLE_PLATE", vehicles.get(idx).plateNumber);
        }
        startActivity(i);
        finish();
    }
}
