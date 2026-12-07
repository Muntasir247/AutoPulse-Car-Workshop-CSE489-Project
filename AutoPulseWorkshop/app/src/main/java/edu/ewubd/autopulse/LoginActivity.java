package edu.ewubd.autopulse;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private RadioGroup rgLoginRole;
    private RadioButton rbLoginCustomer, rbLoginOwner;
    private EditText etPhone, etPass;
    private CheckBox cbRememberPhone, cbRememberPass;
    private PrefsManager prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        EdgeToEdgeHelper.applyInsets(this);

        prefs = new PrefsManager(this);

        rgLoginRole = findViewById(R.id.rgLoginRole);
        rbLoginCustomer = findViewById(R.id.rbLoginCustomer);
        rbLoginOwner = findViewById(R.id.rbLoginOwner);
        etPhone = findViewById(R.id.etPhone);
        etPass = findViewById(R.id.etPass);
        cbRememberPhone = findViewById(R.id.cbRememberPhone);
        cbRememberPass = findViewById(R.id.cbRememberPass);

        Button btnNoAccount = findViewById(R.id.btnNoAccount);
        Button btnCancel = findViewById(R.id.btnCancel);
        Button btnLogin = findViewById(R.id.btnLogin);

        if (prefs.isOwner() && prefs.getPhone(PrefsManager.ROLE_OWNER) != null) {
            rbLoginOwner.setChecked(true);
        } else if (prefs.getPhone(PrefsManager.ROLE_CUSTOMER) == null && prefs.getPhone(PrefsManager.ROLE_OWNER) != null) {
            rbLoginOwner.setChecked(true);
        } else {
            rbLoginCustomer.setChecked(true);
        }

        populateRememberedForRole(getSelectedRole());

        rgLoginRole.setOnCheckedChangeListener((group, checkedId) -> populateRememberedForRole(getSelectedRole()));

        btnNoAccount.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, SignUpActivity.class);
            intent.putExtra("forceSignup", true);
            intent.putExtra("PRESET_ROLE", getSelectedRole());
            startActivity(intent);
            finish();
        });

        btnCancel.setOnClickListener(v -> finish());
        btnLogin.setOnClickListener(v -> processLogin());
    }

    private String getSelectedRole() {
        return rbLoginOwner.isChecked() ? PrefsManager.ROLE_OWNER : PrefsManager.ROLE_CUSTOMER;
    }

    private void populateRememberedForRole(String role) {
        if (prefs.isRememberPhone(role) && prefs.getPhone(role) != null) {
            etPhone.setText(prefs.getPhone(role));
            cbRememberPhone.setChecked(true);
        } else {
            etPhone.setText("");
            cbRememberPhone.setChecked(false);
        }
        if (prefs.isRememberPass(role) && prefs.getPassword(role) != null) {
            etPass.setText(prefs.getPassword(role));
            cbRememberPass.setChecked(true);
        } else {
            etPass.setText("");
            cbRememberPass.setChecked(false);
        }
    }

    private void processLogin() {
        String role = getSelectedRole();
        String inputPhone = etPhone.getText().toString().trim();
        String inputPass = etPass.getText().toString().trim();

        if (inputPhone.isEmpty()) {
            etPhone.setError("Phone number is required");
            etPhone.requestFocus();
            return;
        }
        if (inputPass.isEmpty()) {
            etPass.setError("PIN is required");
            etPass.requestFocus();
            return;
        }

        String savedPhone = prefs.getPhone(role);
        String savedPass = prefs.getPassword(role);

        if (savedPhone != null && savedPass != null && inputPhone.equals(savedPhone) && inputPass.equals(savedPass)) {
            completeLogin(role, savedPhone);
            return;
        }

        // Fall back to Supabase remote user verification (supports logging in across devices)
        SupabaseSyncManager.verifyRemoteLogin(this, role, inputPhone, inputPass, (matched, msg) -> {
            if (matched) {
                completeLogin(role, inputPhone);
            } else if (savedPhone == null) {
                String label = PrefsManager.ROLE_OWNER.equals(role) ? "Workshop Owner" : "Customer";
                Toast.makeText(this, "No " + label + " account found. Please Sign Up first.", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Invalid Phone Number or PIN", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void completeLogin(String role, String phone) {
        prefs.setActiveRole(role);
        prefs.setRememberFlags(role, cbRememberPhone.isChecked(), cbRememberPass.isChecked());
        prefs.setLoggedIn(true);

        if (!prefs.hasDemoSeeded()) {
            WorkshopDB db = new WorkshopDB(this);
            db.seedDemoDataIfEmpty(phone);
            db.close();
            prefs.setDemoSeeded(true);
        }

        startActivity(new Intent(LoginActivity.this, HomeActivity.class));
        finish();
    }
}
