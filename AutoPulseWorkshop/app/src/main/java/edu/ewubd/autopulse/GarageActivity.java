package edu.ewubd.autopulse;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class GarageActivity extends AppCompatActivity {

    private EditText etMake, etModel, etYear, etPlate, etMileage;
    private Spinner spFuelType;
    private ListView lvVehicles;
    private VehicleAdapter adapter;
    private final ArrayList<Vehicle> vehicles = new ArrayList<>();
    private String editingVehicleId = null;
    private PrefsManager prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new PrefsManager(this);
        if (!prefs.isOwner()) {
            Toast.makeText(this, "My Garage is available in the Workshop Owner view.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setContentView(R.layout.activity_garage);
        EdgeToEdgeHelper.applyInsets(this);
        etMake = findViewById(R.id.etMake);
        etModel = findViewById(R.id.etModel);
        etYear = findViewById(R.id.etYear);
        etPlate = findViewById(R.id.etPlate);
        etMileage = findViewById(R.id.etMileage);
        spFuelType = findViewById(R.id.spFuelType);
        lvVehicles = findViewById(R.id.lvVehicles);

        adapter = new VehicleAdapter(this, vehicles);
        lvVehicles.setAdapter(adapter);

        findViewById(R.id.ivBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSaveVehicle).setOnClickListener(v -> saveVehicle());

        lvVehicles.setOnItemClickListener((parent, view, position, id) -> {
            Vehicle v = vehicles.get(position);
            editingVehicleId = v.id;
            etMake.setText(v.make);
            etModel.setText(v.model);
            etYear.setText(v.year);
            etPlate.setText(v.plateNumber);
            etMileage.setText(String.valueOf(v.mileage));
            selectFuelSpinner(v.fuelType);
            Toast.makeText(this, "Editing " + v.plateNumber, Toast.LENGTH_SHORT).show();
        });

        lvVehicles.setOnItemLongClickListener((parent, view, position, id) -> {
            Vehicle v = vehicles.get(position);
            new AlertDialog.Builder(this)
                    .setTitle("Remove Vehicle")
                    .setMessage("Remove " + v.getDisplayTitle() + " from My Garage?")
                    .setPositiveButton("Remove", (d, w) -> {
                        WorkshopDB db = new WorkshopDB(this);
                        db.deleteVehicle(v.id);
                        db.close();
                        SupabaseSyncManager.deleteVehicle(v.id, null);
                        loadVehicles();
                        Toast.makeText(this, "Vehicle removed", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        });

        loadVehicles();
        SupabaseSyncManager.pullAllFromRemote(this, (ok, msg) -> {
            if (ok) loadVehicles();
        });
    }

    private void selectFuelSpinner(String fuel) {
        String[] fuels = getResources().getStringArray(R.array.fuel_types);
        for (int i = 0; i < fuels.length; i++) {
            if (fuels[i].equalsIgnoreCase(fuel)) {
                spFuelType.setSelection(i);
                return;
            }
        }
    }

    private void loadVehicles() {
        WorkshopDB db = new WorkshopDB(this);
        vehicles.clear();
        vehicles.addAll(db.getAllVehicles());
        db.close();
        adapter.notifyDataSetChanged();
    }

    private void saveVehicle() {
        String make = etMake.getText().toString().trim();
        String model = etModel.getText().toString().trim();
        String year = etYear.getText().toString().trim();
        String plate = etPlate.getText().toString().trim();
        String mileageStr = etMileage.getText().toString().trim();

        if (make.isEmpty()) { etMake.setError("Make required"); return; }
        if (model.isEmpty()) { etModel.setError("Model required"); return; }
        if (year.isEmpty()) { etYear.setError("Year required"); return; }
        if (plate.isEmpty()) { etPlate.setError("Plate required"); return; }

        int mileage = 0;
        try {
            mileage = mileageStr.isEmpty() ? 0 : Integer.parseInt(mileageStr);
        } catch (Exception e) {
            etMileage.setError("Invalid number");
            return;
        }

        String id = editingVehicleId != null ? editingVehicleId : ("VH" + System.currentTimeMillis());
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String fuel = spFuelType.getSelectedItem().toString();

        Vehicle v = new Vehicle(id, prefs.getPhone(), make, model, year, plate, fuel, mileage, today);
        WorkshopDB db = new WorkshopDB(this);
        db.upsertVehicle(v);
        db.close();
        SupabaseSyncManager.upsertVehicle(v, null);

        Toast.makeText(getApplicationContext(), "Vehicle saved", Toast.LENGTH_SHORT).show();

        editingVehicleId = null;
        etMake.setText("");
        etModel.setText("");
        etYear.setText("");
        etPlate.setText("");
        etMileage.setText("");
        loadVehicles();
        SupabaseSyncManager.pullAllFromRemote(this, (ok, msg) -> {
            if (ok) loadVehicles();
        });
    }
}
