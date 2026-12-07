package edu.ewubd.app084;

import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.crashlytics.buildtools.reloc.org.apache.http.NameValuePair;
import com.google.firebase.crashlytics.buildtools.reloc.org.apache.http.message.BasicNameValuePair;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private ListView lvBG;
    private CusotmListAdapter cla;
    private ArrayList<Donor> donors;
    private EditText etSearch;
    private Button btnSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        lvBG = findViewById(R.id.lvBG);
        etSearch = findViewById(R.id.etSearch);
        btnSearch = findViewById(R.id.btnSearch);

        donors = new ArrayList<>();
        cla = new CusotmListAdapter(this, donors);
        lvBG.setAdapter(cla);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });

        findViewById(R.id.btnAddNew).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startActivity(new Intent(HomeActivity.this, ProfileActivity.class));
            }
        });

        lvBG.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, View view, int i, long l) {
                Donor d = donors.get(i);
                Intent intent = new Intent(HomeActivity.this, ProfileActivity.class);
                intent.putExtra("ID", d.ID);
                intent.putExtra("name", d.name);
                intent.putExtra("phone", d.phone);
                intent.putExtra("email", d.email);
                intent.putExtra("location", d.location);
                intent.putExtra("grp", d.grp);
                intent.putExtra("type", d.type);
                startActivity(intent);
            }
        });

        lvBG.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> adapterView, View view, int i, long l) {
                Donor d = donors.get(i);
                new AlertDialog.Builder(HomeActivity.this)
                        .setTitle("Delete Confirmation")
                        .setMessage("Are you sure you want to delete this donor?")
                        .setPositiveButton("Yes", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialogInterface, int which) {
                                BloodGroupsDB db = new BloodGroupsDB(HomeActivity.this);
                                db.deleteBloodGroup(d.ID);
                                db.close();

                                deleteDataFromRemoteServer(d.ID);

                                donors.remove(i);
                                cla.notifyDataSetChanged();

                                Toast.makeText(HomeActivity.this, "Donor has been removed", Toast.LENGTH_LONG).show();
                            }
                        })
                        .setNegativeButton("No", null)
                        .show();
                return true;
            }
        });

        btnSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                String key = etSearch.getText().toString().trim();
                if (key.isEmpty()) {
                    loadDataFromSQLite("SELECT * FROM blood_group");
                } else {
                    String query = "SELECT * FROM blood_group WHERE name LIKE '%" + key + "%' OR location LIKE '%" + key + "%' OR grp LIKE '%" + key + "%'";
                    loadDataFromSQLite(query);
                }
            }
        });

        setupFilterButtons();
    }

    private void setupFilterButtons() {
        LinearLayout llFilter = findViewById(R.id.llFilterButtons);
        if (llFilter != null) {
            for (int i = 0; i < llFilter.getChildCount(); i++) {
                View child = llFilter.getChildAt(i);
                if (child instanceof Button) {
                    Button btn = (Button) child;
                    btn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View view) {
                            String text = btn.getText().toString().trim();
                            if ("All".equalsIgnoreCase(text)) {
                                loadDataFromSQLite("SELECT * FROM blood_group");
                            } else {
                                loadDataFromSQLite("SELECT * FROM blood_group WHERE grp = '" + text + "'");
                            }
                        }
                    });
                }
            }
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        loadDataFromSQLite("SELECT * FROM blood_group");
        loadDataFromRemoteServer();
    }

    private void loadDataFromSQLite(String query) {
        BloodGroupsDB db = new BloodGroupsDB(this);
        Cursor c = db.selectBloodGroup(query);
        donors.clear();
        if (c != null) {
            while (c.moveToNext()) {
                String ID = c.getString(0);
                String name = c.getString(1);
                String phone = c.getString(2);
                String email = c.getString(3);
                String location = c.getString(4);
                String grp = c.getString(5);
                int type = c.getInt(6);
                Donor d = new Donor(ID, name, phone, email, location, grp, type);
                donors.add(d);
            }
            c.close();
        }
        db.close();
        cla.notifyDataSetChanged();
    }

    private void loadDataFromRemoteServer() {
        String names[] = {"action", "sid", "semester"};
        String values[] = {"restore", "2023-1-60-084", "2026-3"};
        new AsyncTask<Void, Void, String>() {
            @Override
            protected String doInBackground(Void... voids) {
                List<NameValuePair> params = new ArrayList<NameValuePair>();
                for (int i = 0; i < names.length; i++) {
                    params.add(new BasicNameValuePair(names[i], values[i]));
                }
                String url = "https://www.muthosoft.com/univ/cse489/key_value.php";
                try {
                    String jsonStr = RemoteAccess.getInstance().makeHttpRequest(url, params);
                    return jsonStr;
                } catch (Exception e) {
                    e.printStackTrace();
                }
                return null;
            }

            @Override
            protected void onPostExecute(String jsonStr) {
                if (jsonStr != null) {
                    updateLocalDBByServerData(jsonStr);
                }
            }
        }.execute();
    }

    private void updateLocalDBByServerData(String data) {
        try {
            JSONObject jo = new JSONObject(data);
            if (jo.has("key-value")) {
                JSONArray ja = jo.getJSONArray("key-value");
                BloodGroupsDB db = new BloodGroupsDB(this);
                boolean hasUpdated = false;

                for (int i = 0; i < ja.length(); i++) {
                    JSONObject profile = ja.getJSONObject(i);
                    String ID = profile.getString("key");
                    String rowValue = profile.getString("value");
                    String[] profileInfo = rowValue.split(";");

                    if (profileInfo.length >= 6) {
                        String name = profileInfo[0];
                        String phone = profileInfo[1];
                        String email = profileInfo[2];
                        String location = profileInfo[3];
                        String grp = profileInfo[4];
                        int type = Integer.parseInt(profileInfo[5]);

                        try {
                            Cursor cursor = db.selectBloodGroup("SELECT ID FROM blood_group WHERE ID = '" + ID + "'");
                            if (cursor != null && cursor.getCount() > 0) {
                                db.updateBloodGroup(ID, name, phone, email, location, grp, type);
                            } else {
                                db.insertBloodGroup(ID, name, phone, email, location, grp, type);
                            }
                            if (cursor != null) {
                                cursor.close();
                            }
                            hasUpdated = true;
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }
                db.close();

                if (hasUpdated) {
                    loadDataFromSQLite("SELECT * FROM blood_group");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void deleteDataFromRemoteServer(String id) {
        String names[] = {"action", "sid", "semester", "key"};
        String values[] = {"remove", "2023-1-60-084", "2026-3", id};

        new AsyncTask<Void, Void, String>() {
            @Override
            protected String doInBackground(Void... voids) {
                List<NameValuePair> params = new ArrayList<NameValuePair>();
                for (int i = 0; i < names.length; i++) {
                    params.add(new BasicNameValuePair(names[i], values[i]));
                }
                String url = "https://www.muthosoft.com/univ/cse489/key_value.php";
                try {
                    String data = RemoteAccess.getInstance().makeHttpRequest(url, params);
                    return data;
                } catch (Exception e) {
                    e.printStackTrace();
                }
                return null;
            }

            @Override
            protected void onPostExecute(String data) {
                if (data != null) {
                    Toast.makeText(getApplicationContext(), data, Toast.LENGTH_SHORT).show();
                }
            }
        }.execute();
    }
}
