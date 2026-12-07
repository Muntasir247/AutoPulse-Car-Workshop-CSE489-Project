package edu.ewubd.app084;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class SignUpActivity extends AppCompatActivity {

    private EditText etUserId, etPassword, etPhone, etRePassword;
    private CheckBox cbRememberUser, cbRememberPass;
    private Button btnAlreadyAccount, btnExit, btnGo;
    private TextView tvError;

    private SharedPreferences sp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sp = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String userId = sp.getString("USER-ID", null);

        boolean forceSignup = getIntent().getBooleanExtra("forceSignup", false);
        if (userId != null && !forceSignup) {
            moveToLogin();
            return;
        }

        setContentView(R.layout.activity_signup);

        etUserId = findViewById(R.id.etUserId);
        etPassword = findViewById(R.id.etPassword);
        etPhone = findViewById(R.id.etPhone);
        etRePassword = findViewById(R.id.etRePassword);

        cbRememberUser = findViewById(R.id.cbRememberUser);
        cbRememberPass = findViewById(R.id.cbRememberPass);

        btnAlreadyAccount = findViewById(R.id.btnAlreadyAccount);
        btnExit = findViewById(R.id.btnExit);
        btnGo = findViewById(R.id.btnGo);

        tvError = findViewById(R.id.tvError);
        tvError.setText("");

        btnExit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                finish();
            }
        });

        btnAlreadyAccount.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                moveToLogin();
            }
        });

        btnGo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                processSignup();
            }
        });
    }

    private void processSignup() {
        String userId = etUserId.getText().toString().trim();
        if (userId.length() < 4 || userId.length() > 12) {
            tvError.setText("User id must have 4-12 characters");
            etUserId.requestFocus();
            return;
        }

        String phone = etPhone.getText().toString().trim();
        if (phone.length() < 11) {
            tvError.setText("Phone number must have 11 digits");
            etPhone.requestFocus();
            return;
        }

        String pass = etPassword.getText().toString().trim();
        if (pass.length() != 4) {
            tvError.setText("Password must have 4 digits");
            etPassword.requestFocus();
            return;
        }

        String confirmPass = etRePassword.getText().toString().trim();
        if (!pass.equals(confirmPass)) {
            tvError.setText("Confirm Password didn't match");
            etRePassword.requestFocus();
            return;
        }

        boolean isRemUser = cbRememberUser.isChecked();
        boolean isRemPass = cbRememberPass.isChecked();

        SharedPreferences.Editor e = sp.edit();
        e.putString("USER-ID", userId);
        e.putString("PASS", pass);
        e.putString("PHONE", phone);
        e.putString("RE-PASS", confirmPass);
        e.putBoolean("REM-USER", isRemUser);
        e.putBoolean("REM-PASS", isRemPass);
        e.apply();

        tvError.setText("");

        moveToHome(userId, phone);
    }

    private void moveToHome(String userId, String phone) {
        Intent i = new Intent(this, HomeActivity.class);
        i.putExtra("User Id", userId);
        i.putExtra("Phone", phone);
        startActivity(i);
        finish();
    }

    private void moveToLogin() {
        String userId = sp.getString("USER-ID", null);
        String pass = sp.getString("PASS", null);
        String phone = sp.getString("PHONE", null);
        Boolean remUser = sp.getBoolean("REM-USER", false);
        Boolean remPass = sp.getBoolean("REM-PASS", false);

        Intent i = new Intent(this, LoginActivity.class);
        i.putExtra("User-Id", userId);
        i.putExtra("Pass", pass);
        i.putExtra("Phone", phone);
        i.putExtra("RemUser", remUser);
        i.putExtra("RemPass", remPass);
        startActivity(i);
        finish();
    }
}
