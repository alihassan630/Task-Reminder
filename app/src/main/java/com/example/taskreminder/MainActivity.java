package com.example.taskreminder;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.media.RingtoneManager;
import androidx.core.splashscreen.SplashScreen;
import android.net.Uri;
import android.os.Build;
import java.util.Date;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.content.SharedPreferences;
import android.widget.Button;
import androidx.appcompat.app.AppCompatDelegate;
import android.widget.EditText;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Locale;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.Calendar;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TaskAdapter adapter;
    private Calendar calendar = Calendar.getInstance();
    private Uri selectedRingtoneUri = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SharedPreferences prefs = getSharedPreferences("TaskPrefs", MODE_PRIVATE);
        if (prefs.getBoolean("dark_mode", false)) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(new String[]{
                    android.Manifest.permission.POST_NOTIFICATIONS,
                    android.Manifest.permission.READ_MEDIA_AUDIO,
                    android.Manifest.permission.USE_EXACT_ALARM
            }, 101);
        }
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        recyclerView = findViewById(R.id.recyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TaskAdapter();
        recyclerView.setAdapter(adapter);

        ItemTouchHelper helper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView r, @NonNull RecyclerView.ViewHolder v, @NonNull RecyclerView.ViewHolder t) { return false; }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                deleteTask(adapter.getTaskAt(viewHolder.getAdapterPosition()));
            }

            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, float dX, float dY, int actionState, boolean isCurrentlyActive) {
                View itemView = viewHolder.itemView;
                Paint p = new Paint();
                p.setColor(Color.parseColor("#E53935"));
                if (dX > 0) c.drawRect((float) itemView.getLeft(), (float) itemView.getTop(), dX, (float) itemView.getBottom(), p);
                else if (dX < 0) c.drawRect((float) itemView.getRight() + dX, (float) itemView.getTop(), (float) itemView.getRight(), (float) itemView.getBottom(), p);
                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
            }
        });
        helper.attachToRecyclerView(recyclerView);

        findViewById(R.id.fab_add).setOnClickListener(v -> showDialog());
        loadTasks();
    }

    public void showEditDialog(Task task) {
        View view = getLayoutInflater().inflate(R.layout.dialog_add_task, null);
        EditText titleIn = view.findViewById(R.id.edit_task_title);
        EditText descIn = view.findViewById(R.id.edit_task_description);
        Button btnTime = view.findViewById(R.id.btn_set_time);
        Button btnTone = view.findViewById(R.id.btn_select_tone);

        titleIn.setText(task.getTitle());
        descIn.setText(task.getDescription());

        // Display currently saved tone
        if (task.getRingtoneUri() != null && !task.getRingtoneUri().isEmpty()) {
            String name = RingtoneManager.getRingtone(this, Uri.parse(task.getRingtoneUri())).getTitle(this);
            btnTone.setText("🎵 " + name);
        }

        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        btnTime.setText("Time: " + sdf.format(new Date(task.getTimeInMillis())));

        btnTime.setOnClickListener(v -> {
            new TimePickerDialog(MainActivity.this, (tp, h, m) -> {
                calendar.set(Calendar.HOUR_OF_DAY, h);
                calendar.set(Calendar.MINUTE, m);
                calendar.set(Calendar.SECOND, 0);
                btnTime.setText("New Time: " + h + ":" + String.format("%02d", m));
            }, 12, 0, false).show();
        });

        btnTone.setOnClickListener(v -> {
            Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM);
            startActivityForResult(intent, 999);
        });

        new AlertDialog.Builder(MainActivity.this)
                .setTitle("Edit Reminder")
                .setView(view)
                .setPositiveButton("Update", (d, w) -> {
                    task.setTitle(titleIn.getText().toString());
                    task.setDescription(descIn.getText().toString());
                    task.setTimeInMillis(calendar.getTimeInMillis());

                    // Update tone only if a new one was picked
                    if (selectedRingtoneUri != null) {
                        task.setRingtoneUri(selectedRingtoneUri.toString());
                        selectedRingtoneUri = null; // Important: Clear for next use
                    }
                    updateTaskInDatabase(task);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateTaskInDatabase(Task task) {
        new Thread(() -> {
            TaskDatabase.getInstance(MainActivity.this).taskDao().update(task);
            setAlarm(task); // Re-schedule with unique ID
            runOnUiThread(() -> {
                loadTasks();
                Toast.makeText(MainActivity.this, "Task Updated!", Toast.LENGTH_SHORT).show();
            });
        }).start();
    }

    private void showDialog() {
        selectedRingtoneUri = null; // Ensure fresh start
        View view = getLayoutInflater().inflate(R.layout.dialog_add_task, null);
        EditText titleIn = view.findViewById(R.id.edit_task_title);
        Button btnTime = view.findViewById(R.id.btn_set_time);
        Button btnTone = view.findViewById(R.id.btn_select_tone);

        btnTone.setOnClickListener(v -> {
            Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM);
            startActivityForResult(intent, 999);
        });

        btnTime.setOnClickListener(v -> {
            new TimePickerDialog(MainActivity.this, (tp, h, m) -> {
                calendar.set(Calendar.HOUR_OF_DAY, h);
                calendar.set(Calendar.MINUTE, m);
                calendar.set(Calendar.SECOND, 0);
                btnTime.setText("Time: " + h + ":" + String.format("%02d", m));
            }, 12, 0, false).show();
        });

        new AlertDialog.Builder(MainActivity.this).setTitle("Add Reminder").setView(view)
                .setPositiveButton("Save", (d, w) -> {
                    String uriStr = (selectedRingtoneUri != null) ? selectedRingtoneUri.toString() : "";
                    saveTask(titleIn.getText().toString(), uriStr);
                    selectedRingtoneUri = null; // Clear after saving
                }).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && requestCode == 999 && data != null) {
            selectedRingtoneUri = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            if (selectedRingtoneUri != null) {
                try {
                    int takeFlags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
                    getContentResolver().takePersistableUriPermission(selectedRingtoneUri, takeFlags);
                } catch (SecurityException e) { e.printStackTrace(); }
                Toast.makeText(this, "Audio Selected", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void saveTask(String t, String tone) {
        new Thread(() -> {
            Task task = new Task(t, "Alarm Set", calendar.getTimeInMillis(), tone);
            // Get the ID of the newly inserted task to use for the alarm
            TaskDatabase.getInstance(this).taskDao().insert(task);
            // Reload tasks to get the generated ID from DB
            runOnUiThread(() -> {
                loadTasks();
                setAlarm(task);
            });
        }).start();
    }

    private void setAlarm(Task task) {
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        // --- 1. HANDLE ANDROID 12+ PERMISSIONS ---
        // Modern Android requires explicit permission for exact alarms
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am != null && !am.canScheduleExactAlarms()) {
                // This opens the system settings for your specific app
                Intent intent = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(intent);
                return; // Stop here; the user needs to grant permission first
            }
        }

        // --- 2. PREPARE THE INTENT ---
        Intent i = new Intent(this, ReminderBroadcast.class);
        i.putExtra("title", task.getTitle());
        i.putExtra("tone_uri", task.getRingtoneUri());
        i.putExtra("notification_id", task.getId());

        // --- 3. CREATE PENDING INTENT ---
        // Using task.getId() as RequestCode prevents multiple alarms from overwriting each other
        PendingIntent pi = PendingIntent.getBroadcast(
                this,
                task.getId(),
                i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        // --- 4. SCHEDULE THE ALARM ---
        if (am != null && task.getTimeInMillis() > System.currentTimeMillis()) {
            // setExactAndAllowWhileIdle is essential for ringing when the app is closed/sleeping
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, task.getTimeInMillis(), pi);
        }
    }

    private void cancelAlarm(Task task) {
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(this, ReminderBroadcast.class);

        // The RequestCode (task.getId()) must match the one used in setAlarm to find the right alarm
        PendingIntent pi = PendingIntent.getBroadcast(
                this,
                task.getId(),
                i,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );

        if (am != null && pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    private void loadTasks() {
        new Thread(() -> {
            List<Task> list = TaskDatabase.getInstance(this).taskDao().getAllTasks();
            runOnUiThread(() -> adapter.setTasks(list));
        }).start();
    }

    private void deleteTask(Task task) {
        new Thread(() -> {
            cancelAlarm(task); // STOP THE ALARM TIMER FIRST
            TaskDatabase.getInstance(this).taskDao().delete(task);
            runOnUiThread(this::loadTasks);
        }).start();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}