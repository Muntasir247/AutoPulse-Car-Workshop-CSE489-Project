package edu.ewubd.autopulse;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class SignUpActivity extends AppCompatActivity {

    private RadioButton rbRoleCustomer, rbRoleOwner;
    private EditText etFullName, etPhone, etPassword, etRePassword;
    private CheckBox cbRememberPhone, cbRememberPass;
    private TextView tvError;
    private Button btnGo;
    private PrefsManager prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new PrefsManager(this);

        boolean forceSignup = getIntent().getBooleanExtra("forceSignup", false);
        if (prefs.hasAnyAccount() && !forceSignup) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_signup);
        EdgeToEdgeHelper.applyInsets(this);

        rbRoleCustomer = findViewById(R.id.rbRoleCustomer);
        rbRoleOwner = findViewById(R.id.rbRoleOwner);
        etFullName = findViewById(R.id.etFullName);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        etRePassword = findViewById(R.id.etRePassword);
        cbRememberPhone = findViewById(R.id.cbRememberPhone);
        cbRememberPass = findViewById(R.id.cbRememberPass);
        tvError = findViewById(R.id.tvError);

        String presetRole = getIntent().getStringExtra("PRESET_ROLE");
        if (PrefsManager.ROLE_OWNER.equals(presetRole)) {
            rbRoleOwner.setChecked(true);
        }

        Button btnAlreadyAccount = findViewById(R.id.btnAlreadyAccount);
        Button btnExit = findViewById(R.id.btnExit);
        btnGo = findViewById(R.id.btnGo);

        btnExit.setOnClickListener(v -> finish());
        btnAlreadyAccount.setOnClickListener(v -> {
            startActivity(new Intent(SignUpActivity.this, LoginActivity.class));
            finish();
        });
        btnGo.setOnClickListener(v -> processSignup());
    }

    private void processSignup() {
        String role = rbRoleOwner.isChecked() ? PrefsManager.ROLE_OWNER : PrefsManager.ROLE_CUSTOMER;
        String fullName = etFullName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String pass = etPassword.getText().toString().trim();
        String rePass = etRePassword.getText().toString().trim();

        if (fullName.isEmpty()) {
            tvError.setText("Please enter your full name");
            etFullName.requestFocus();
            return;
        }
        if (phone.length() < 11) {
            tvError.setText("Phone number must be at least 11 digits");
            etPhone.requestFocus();
            return;
        }
        if (pass.length() != 4) {
            tvError.setText("PIN must be exactly 4 digits");
            etPassword.requestFocus();
            return;
        }
        if (!pass.equals(rePass)) {
            tvError.setText("Confirm PIN did not match");
            etRePassword.requestFocus();
            return;
        }

        if (PrefsManager.ROLE_OWNER.equals(role)) {
            if (prefs.hasLocalOwner()) {
                tvError.setText("Only 1 Workshop Owner account is allowed. Please login as Owner.");
                return;
            }
            tvError.setText("Checking workshop owner registration...");
            btnGo.setEnabled(false);
            SupabaseSyncManager.checkRemoteOwnerExists(this, ownerExists -> {
                btnGo.setEnabled(true);
                if (ownerExists) {
                    tvError.setText("A Workshop Owner account already exists. Only 1 owner is allowed.");
                } else {
                    completeSignup(role, fullName, phone, pass);
                }
            });
            return;
        }

        completeSignup(role, fullName, phone, pass);
    }

    private void completeSignup(String role, String fullName, String phone, String pass) {
        tvError.setText("");
        prefs.saveAccount(role, fullName, phone, pass, cbRememberPhone.isChecked(), cbRememberPass.isChecked());
        SupabaseSyncManager.syncUser(role, fullName, phone, pass, prefs.getMembershipTier(), null);

        if (PrefsManager.ROLE_CUSTOMER.equals(role) && !prefs.hasDemoSeeded()) {
            WorkshopDB db = new WorkshopDB(this);
            db.seedDemoDataIfEmpty(phone, fullName);
            db.close();
            prefs.setDemoSeeded(true);
        }

        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
