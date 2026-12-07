package edu.ewubd.autopulse;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        NotificationHelper.ensureChannel(this);

        PrefsManager prefs = new PrefsManager(this);

        Intent next;
        if (!prefs.hasAnyAccount()) {
            next = new Intent(this, SignUpActivity.class);
        } else if (prefs.isLoggedIn() && prefs.getPhone(prefs.getActiveRole()) != null) {
            next = new Intent(this, HomeActivity.class);
        } else {
            next = new Intent(this, LoginActivity.class);
        }
        startActivity(next);
        finish();
    }
}
