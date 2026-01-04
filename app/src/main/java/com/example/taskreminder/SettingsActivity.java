package com.example.taskreminder;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

public class SettingsActivity extends AppCompatActivity {

    private Switch switchVibrate, switchDarkMode;
    private EditText editSnooze;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        switchVibrate = findViewById(R.id.switch_vibrate);
        switchDarkMode = findViewById(R.id.switch_dark_mode);
        editSnooze = findViewById(R.id.edit_snooze_time);
        Button btnSave = findViewById(R.id.btn_save_settings);

        prefs = getSharedPreferences("TaskPrefs", MODE_PRIVATE);

        // Load existing values
        switchVibrate.setChecked(prefs.getBoolean("vibrate", true));
        switchDarkMode.setChecked(prefs.getBoolean("dark_mode", false));
        editSnooze.setText(String.valueOf(prefs.getInt("snooze_val", 5)));

        btnSave.setOnClickListener(v -> {
            String snoozeStr = editSnooze.getText().toString();
            int snoozeVal = snoozeStr.isEmpty() ? 5 : Integer.parseInt(snoozeStr);

            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean("vibrate", switchVibrate.isChecked());
            editor.putBoolean("dark_mode", switchDarkMode.isChecked());
            editor.putInt("snooze_val", snoozeVal);
            editor.apply();

            // Apply Dark Mode instantly
            if (switchDarkMode.isChecked()) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            }

            Toast.makeText(this, "Settings Saved", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}