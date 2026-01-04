package com.example.taskreminder;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.PowerManager;
import android.os.Build; // If you added the Build.VERSION checks
import android.os.Build;
import androidx.core.app.NotificationCompat;

public class ReminderBroadcast extends BroadcastReceiver {

    // We use a static MediaPlayer so we can stop it from the "STOP_ACTION"
    private static MediaPlayer mediaPlayer;

    @Override
    public void onReceive(Context context, Intent intent) {
        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyApp:AlarmWakeLock");

        // Acquire the lock for 10 seconds to ensure the music starts
        wakeLock.acquire(10 * 1000L);
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        SharedPreferences prefs = context.getSharedPreferences("TaskPrefs", Context.MODE_PRIVATE);

        boolean canVibrate = prefs.getBoolean("vibrate", true);
        int snoozeMinutes = prefs.getInt("snooze_val", 5);

        String action = intent.getAction();
        String title = intent.getStringExtra("title");
        String toneString = intent.getStringExtra("tone_uri");

        // --- 1. HANDLE STOP ACTION ---
        if ("STOP_ACTION".equals(action)) {
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.release();
                mediaPlayer = null;
            }
            int notificationId = intent.getIntExtra("notification_id", 0);
            if (manager != null) manager.cancel(notificationId);
            return;
        }

        // --- 2. HANDLE SNOOZE ACTION ---
        if ("SNOOZE_ACTION".equals(action)) {
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                mediaPlayer.release();
                mediaPlayer = null;
            }
            int notificationId = intent.getIntExtra("notification_id", 0);
            if (manager != null) manager.cancel(notificationId);

            long snoozeTime = System.currentTimeMillis() + (snoozeMinutes * 60 * 1000);
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            Intent snoozeIntent = new Intent(context, ReminderBroadcast.class);
            snoozeIntent.putExtra("title", title);
            snoozeIntent.putExtra("tone_uri", toneString);

            PendingIntent pi = PendingIntent.getBroadcast(context, (int)snoozeTime, snoozeIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            if (am != null) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, snoozeTime, pi);
            return;
        }

        // --- 3. PLAY MUSIC (FORCE RINGING) ---
        Uri alarmSound = (toneString != null && !toneString.isEmpty())
                ? Uri.parse(toneString)
                : RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);

        try {
            if (mediaPlayer != null) {
                mediaPlayer.release();
            }
            mediaPlayer = MediaPlayer.create(context, alarmSound);
            mediaPlayer.setLooping(true); // Keep ringing until stopped
            mediaPlayer.start();
        } catch (Exception e) {
            e.printStackTrace();
        }

        // --- 4. SETUP NOTIFICATION CHANNEL ---
        String channelId = "ALARM_CHANNEL_NEW"; // Use a fresh ID to reset importance
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "Task Alarms", NotificationManager.IMPORTANCE_HIGH);
            channel.enableVibration(canVibrate);

            AudioAttributes aa = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            channel.setSound(alarmSound, aa);
            if (manager != null) manager.createNotificationChannel(channel);
        }

        // --- 5. BUILD NOTIFICATION ---
        int notificationId = (int) System.currentTimeMillis();

        // Stop Intent
        Intent stopIn = new Intent(context, ReminderBroadcast.class);
        stopIn.setAction("STOP_ACTION");
        stopIn.putExtra("notification_id", notificationId);
        PendingIntent stopPI = PendingIntent.getBroadcast(context, notificationId + 1, stopIn, PendingIntent.FLAG_IMMUTABLE);

        // Snooze Intent
        Intent snoozeIn = new Intent(context, ReminderBroadcast.class);
        snoozeIn.setAction("SNOOZE_ACTION");
        snoozeIn.putExtra("notification_id", notificationId);
        snoozeIn.putExtra("title", title);
        snoozeIn.putExtra("tone_uri", toneString);
        PendingIntent snoozePI = PendingIntent.getBroadcast(context, notificationId + 2, snoozeIn, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.college_logo) // Using your college logo
                .setContentTitle(title != null ? title : "Task Reminder")
                .setContentText("Your alarm is ringing!")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setOngoing(true) // User can't swipe it away without stopping
                .setAutoCancel(true)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPI)
                .addAction(android.R.drawable.ic_menu_recent_history, "Snooze", snoozePI);

        if (manager != null) manager.notify(notificationId, builder.build());
    }
}