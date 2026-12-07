package edu.ewubd.app084;

import static android.app.ProgressDialog.show;
import static android.widget.Toast.LENGTH_LONG;

import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;

import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.crashlytics.buildtools.reloc.org.apache.http.NameValuePair;
import com.google.firebase.crashlytics.buildtools.reloc.org.apache.http.message.BasicNameValuePair;

import androidx.appcompat.app.AppCompatActivity;

import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import androidx.navigation.fragment.NavHostFragment;

import java.util.ArrayList;
import java.util.List;

//import edu.ewubd.app084.databinding.ActivityProfileBinding;

public class ProfileActivity extends AppCompatActivity {

    private EditText etName, etPhone, etEmail, etLocation;
    private Spinner spSpinner;
    private RadioButton rbEmergency,rbRegular;
    private Button btnCancel, btnSave;
    private ImageView ivBack;

    private String ID = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        ivBack = findViewById(R.id.ivBack);
        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etLocation = findViewById(R.id.etLocation);
        spSpinner = findViewById(R.id.spSpinner);
        rbEmergency = findViewById(R.id.rbEmergency);
        rbRegular = findViewById(R.id.rbRegular);
        btnCancel = findViewById(R.id.btnCancel);
        btnSave = findViewById(R.id.btnSave);

        Intent i = this.getIntent();
        if(i != null && i.hasExtra("ID")){
            ID = i.getStringExtra("ID");
            etName.setText(i.getStringExtra("name"));
            etPhone.setText(i.getStringExtra("phone"));
            etEmail.setText(i.getStringExtra("email"));
            etLocation.setText(i.getStringExtra("location"));
            String bg = i.getStringExtra("grp");
            int type = i.getIntExtra("type", 0);
            if (bg != null) {
                String[] bgArray = getResources().getStringArray(R.array.blood_groups);
                for (int idx = 0; idx < bgArray.length; idx++) {
                    if (bgArray[idx].equalsIgnoreCase(bg)) {
                        spSpinner.setSelection(idx);
                        break;
                    }
                }
            }
            if(type == 1){
                rbEmergency.setChecked(true);
            } else {
                rbRegular.setChecked(true);
            }

        }

        ivBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });

        btnCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                save();
            }
        });

    }
    private void save(){
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String location = etLocation.getText().toString().trim();
        String grp = spSpinner.getSelectedItem().toString();


        //TO-DO Check ALL VALIDATION
        if (name.isEmpty()) {
            etName.setError("Name is required");
            etName.requestFocus();
            return;
        }
        if (phone.isEmpty()) {
            etPhone.setError("Phone number is required");
            etPhone.requestFocus();
            return;
        }
        if (email.isEmpty()) {
            etEmail.setError("Email is required");
            etEmail.requestFocus();
            return;
        }
        if (location.isEmpty()) {
            etLocation.setError("Location is required");
            etLocation.requestFocus();
            return;
        }
        if (!rbEmergency.isChecked() && !rbRegular.isChecked()) {
            Toast.makeText(this, "Select availability type", Toast.LENGTH_SHORT).show();
            return;
        }


        int type = rbEmergency.isChecked() ? 1 : 0;

        System.out.println("Name: "+ name);
        System.out.println("phone: "+ phone);
        System.out.println("email: "+ email);
        System.out.println("location: "+ location);
        System.out.println("type: "+ (type == 1 ? "Emergency" : "Regular"));


        System.out.println("Storing data in local DB");
        BloodGroupsDB db = new BloodGroupsDB(this);

        if(ID == null){
            String id = phone+System.currentTimeMillis();
            db.insertBloodGroup(id,name,phone,email,location,grp,type);
            ID = id;

        } else {
            db.updateBloodGroup(ID ,name,phone,email,location,grp,type);
        }
        db.close();
        //System.out.println("Storing data in local DB (not done yet)");

        storeDataInRemoteDB(ID ,name,phone,email,location,grp,type);

        Toast.makeText(this,"Donor information saved locally",LENGTH_LONG).show();

        finish();
    }

    private void storeDataInRemoteDB(String ID, String name, String phone, String email, String location, String grp, int type ) {
        String rowValue = name+";"+phone+";"+email+";"+location+";"+grp+";"+type;

        String names[] = {"action", "sid", "semester", "key", "value"};
        String values[] = {"backup", "2023-1-60-084", "2026-3", ID, rowValue};

        new AsyncTask<Void,Void,String>(){
            @Override
            protected String doInBackground(Void... voids) {
                List<NameValuePair> params=new ArrayList<NameValuePair>();
                for (int i=0; i<names.length; i++){
                    params.add(new BasicNameValuePair(names[i],values[i]));
                }
                String url= "https://www.muthosoft.com/univ/cse489/key_value.php";
                try {
                    String data= RemoteAccess.getInstance().makeHttpRequest(url,params);
                    return data;
                } catch (Exception e) {
                    e.printStackTrace();
                }
                return null;
            }
            protected void onPostExecute(String data){
                if(data!=null){
                    Toast.makeText(getApplicationContext(),data,Toast.LENGTH_SHORT).show();
                }
            }
        }.execute();


    }
}