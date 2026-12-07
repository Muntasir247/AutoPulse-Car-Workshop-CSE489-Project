package edu.ewubd.app084;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText etUserId, etpass;
    private CheckBox cbRememberUser, cbRememberPass;
    private Button btnNoAccount, btnCancel, btnSave;

    private String userId, pass, phone;
    private boolean isRemUser, isRemPass;
    private SharedPreferences sp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        sp = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        userId = sp.getString("USER-ID", null);
        pass = sp.getString("PASS", null);
        phone = sp.getString("PHONE", null);
        isRemUser = sp.getBoolean("REM-USER", false);
        isRemPass = sp.getBoolean("REM-PASS", false);

        etUserId = findViewById(R.id.etUserId);
        etpass = findViewById(R.id.etpass);

        cbRememberUser = findViewById(R.id.cbRememberUser);
        cbRememberPass = findViewById(R.id.cbRememberPass);

        btnNoAccount = findViewById(R.id.btnNoAccount);
        btnCancel = findViewById(R.id.btnCancel);
        btnSave = findViewById(R.id.btnSave);

        Intent i = this.getIntent();
        if (i != null && i.hasExtra("User-Id")) {
            userId = i.getStringExtra("User-Id");
            pass = i.getStringExtra("Pass");
            phone = i.getStringExtra("Phone");
            isRemUser = i.getBooleanExtra("RemUser", isRemUser);
            isRemPass = i.getBooleanExtra("RemPass", isRemPass);
        }

        if (isRemUser && userId != null) {
            etUserId.setText(userId);
            cbRememberUser.setChecked(true);
        }
        if (isRemPass && pass != null) {
            etpass.setText(pass);
            cbRememberPass.setChecked(true);
        }

        btnNoAccount.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(LoginActivity.this, SignUpActivity.class);
                intent.putExtra("forceSignup", true);
                startActivity(intent);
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
                processLogin();
            }
        });
    }

    private void processLogin() {
        String inputUserId = etUserId.getText().toString().trim();
        String inputPass = etpass.getText().toString().trim();
        if (inputUserId.isEmpty()) {
            etUserId.setError("User ID is required");
            etUserId.requestFocus();
            return;
        }
        if (inputPass.isEmpty()) {
            etpass.setError("Password is required");
            etpass.requestFocus();
            return;
        }

        if (userId == null || !inputUserId.equals(userId) || pass == null || !inputPass.equals(pass)) {
            Toast.makeText(this, "Invalid User ID or Password", Toast.LENGTH_SHORT).show();
            return;
        }

        SharedPreferences.Editor editor = sp.edit();
        editor.putBoolean("REM-USER", cbRememberUser.isChecked());
        editor.putBoolean("REM-PASS", cbRememberPass.isChecked());
        editor.apply();

        Intent intent = new Intent(LoginActivity.this, HomeActivity.class);
        intent.putExtra("User Id", inputUserId);
        intent.putExtra("Phone", phone);
        startActivity(intent);
        finish();
    }
}
