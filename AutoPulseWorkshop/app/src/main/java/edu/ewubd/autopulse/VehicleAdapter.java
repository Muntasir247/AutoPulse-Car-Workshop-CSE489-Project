package edu.ewubd.autopulse;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class VehicleAdapter extends ArrayAdapter<Vehicle> {

    private final Context context;
    private final ArrayList<Vehicle> items;

    public VehicleAdapter(@NonNull Context context, @NonNull ArrayList<Vehicle> items) {
        super(context, -1, items);
        this.context = context;
        this.items = items;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        View rowView = convertView;
        if (rowView == null) {
            rowView = LayoutInflater.from(context).inflate(R.layout.row_vehicle, parent, false);
        }

        TextView tvTitle = rowView.findViewById(R.id.tvVehicleTitle);
        TextView tvPlate = rowView.findViewById(R.id.tvVehiclePlate);
        TextView tvSpecs = rowView.findViewById(R.id.tvVehicleSpecs);
        TextView tvHealth = rowView.findViewById(R.id.tvHealthBadge);

        Vehicle v = items.get(position);
        tvTitle.setText(v.year + " " + v.make + " " + v.model);
        tvPlate.setText(v.plateNumber);
        tvSpecs.setText(v.fuelType + " • " + v.mileage + " km • Last: " + v.lastServiceDate);

        if (v.mileage > 80000) {
            tvHealth.setText("Check Due");
            tvHealth.setTextColor(ContextCompat.getColor(context, R.color.amber_accent));
        } else {
            tvHealth.setText("Healthy");
            tvHealth.setTextColor(ContextCompat.getColor(context, R.color.emerald_ok));
        }

        return rowView;
    }
}
