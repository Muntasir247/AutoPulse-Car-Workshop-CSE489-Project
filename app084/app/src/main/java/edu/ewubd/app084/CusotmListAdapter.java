package edu.ewubd.app084;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.ArrayList;

public class CusotmListAdapter extends ArrayAdapter<Donor> {

    private final Context context;
    private final ArrayList<Donor> values;

    public CusotmListAdapter(@NonNull Context context, @NonNull ArrayList<Donor> items) {
        super(context, -1, items);
        this.context = context;
        this.values = items;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);

        View rowView = inflater.inflate(R.layout.row_bg, parent, false);

        ImageView ivProfile = rowView.findViewById(R.id.ivProfile);
        TextView tvName = rowView.findViewById(R.id.tvName);
        TextView tvBG= rowView.findViewById(R.id.tvBloodgroup);
        TextView tvLocation = rowView.findViewById(R.id.tvLocation);

        //TextView eventType = rowView.findViewById(R.id.tvEventType);

        Donor e = values.get(position);
        tvName.setText(e.name);
        tvBG.setText(e.grp);
        tvLocation.setText(e.location);
        //eventType.setText(e.eventType);
        return rowView;
    }
}
