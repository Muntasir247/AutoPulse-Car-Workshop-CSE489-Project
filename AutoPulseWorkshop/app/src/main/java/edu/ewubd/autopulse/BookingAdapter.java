package edu.ewubd.autopulse;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class BookingAdapter extends ArrayAdapter<ServiceBooking> {

    private final Context context;
    private final ArrayList<ServiceBooking> items;

    public BookingAdapter(@NonNull Context context, @NonNull ArrayList<ServiceBooking> items) {
        super(context, -1, items);
        this.context = context;
        this.items = items;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        View rowView = convertView;
        if (rowView == null) {
            LayoutInflater inflater = LayoutInflater.from(context);
            rowView = inflater.inflate(R.layout.row_booking, parent, false);
        }

        TextView tvVehicle = rowView.findViewById(R.id.tvRowVehicle);
        TextView tvService = rowView.findViewById(R.id.tvRowService);
        TextView tvStatus = rowView.findViewById(R.id.tvRowStatus);
        TextView tvBranchDate = rowView.findViewById(R.id.tvRowBranchDate);
        TextView tvPrice = rowView.findViewById(R.id.tvRowPrice);
        ProgressBar pbProgress = rowView.findViewById(R.id.pbRowProgress);

        ServiceBooking b = items.get(position);
        boolean isOwner = new PrefsManager(context).isOwner();
        String title = b.vehicleModel + " • " + b.vehiclePlate;
        if (isOwner && b.customerName != null && !b.customerName.trim().isEmpty()) {
            title = b.customerName + " • " + b.vehicleModel + " (" + b.vehiclePlate + ")";
        }
        tvVehicle.setText(title);

        String priorityTag = b.priority == ServiceBooking.PRIORITY_EMERGENCY_SOS
                ? " [SOS]"
                : (b.priority == ServiceBooking.PRIORITY_EXPRESS ? " [Express]" : "");
        tvService.setText(b.serviceType + priorityTag);

        tvStatus.setText(b.status);
        if (ServiceBooking.STATUS_COMPLETED.equalsIgnoreCase(b.status)) {
            tvStatus.setTextColor(ContextCompat.getColor(context, R.color.emerald_ok));
        } else if (b.priority == ServiceBooking.PRIORITY_EMERGENCY_SOS
                || ServiceBooking.STATUS_CANCELLED.equalsIgnoreCase(b.status)) {
            tvStatus.setTextColor(ContextCompat.getColor(context, R.color.red_urgent));
        } else {
            tvStatus.setTextColor(ContextCompat.getColor(context, R.color.amber_accent));
        }

        tvBranchDate.setText(b.workshopBranch + " • " + b.bookingDate);
        tvPrice.setText(b.totalCost + " BDT");
        pbProgress.setProgress(b.getProgressPercent());

        return rowView;
    }
}
