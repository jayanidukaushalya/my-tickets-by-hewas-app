package com.jayanidukaushalya.myticketsbyhewas.ui.demo;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.snackbar.Snackbar;
import com.jayanidukaushalya.myticketsbyhewas.BuildConfig;
import com.jayanidukaushalya.myticketsbyhewas.R;
import com.jayanidukaushalya.myticketsbyhewas.data.local.AppDatabase;
import com.jayanidukaushalya.myticketsbyhewas.data.local.QrImageStore;
import com.jayanidukaushalya.myticketsbyhewas.databinding.FragmentDemoBinding;
import com.jayanidukaushalya.myticketsbyhewas.notification.NotificationHelper;
import com.jayanidukaushalya.myticketsbyhewas.notification.ReminderScheduler;
import com.jayanidukaushalya.myticketsbyhewas.sensor.ShakeDetector;
import com.jayanidukaushalya.myticketsbyhewas.util.TelephonyUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DemoFragment extends Fragment implements SensorEventListener {

    private static final long DEMO_REMINDER_DELAY_MS = 10_000;

    private FragmentDemoBinding binding;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private SensorManager sensorManager;
    private ShakeDetector shakeDetector;
    private int shakeCount;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDemoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.toolbar.setNavigationOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());

        sensorManager = requireContext().getSystemService(SensorManager.class);
        shakeDetector = new ShakeDetector(requireContext(), this::onShake);

        binding.buttonTestApi.setOnClickListener(v -> testApi());
        binding.buttonSendNotification.setOnClickListener(v -> sendTestNotification());
        binding.buttonRemindSoon.setOnClickListener(v -> scheduleDemoReminder());
        binding.buttonAllowExactAlarms.setOnClickListener(v -> openExactAlarmSettings());
        binding.buttonCallSupport.setOnClickListener(v ->
                TelephonyUtils.dial(requireContext(), getString(R.string.support_phone_number)));
        binding.buttonRefreshStorage.setOnClickListener(v -> loadStorageInfo());

        showTelephonyInfo();
    }

    @Override
    public void onResume() {
        super.onResume();
        showConnectionStatus();
        showNotificationStatus();
        loadStorageInfo();
        startSensors();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (sensorManager != null) sensorManager.unregisterListener(this);
        shakeDetector.stop();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        mainHandler.removeCallbacksAndMessages(null);
        binding = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    // Network

    private void showConnectionStatus() {
        ConnectivityManager cm = requireContext().getSystemService(ConnectivityManager.class);
        NetworkCapabilities caps = cm != null ? cm.getNetworkCapabilities(cm.getActiveNetwork()) : null;

        String status;
        if (caps == null) {
            status = "Connection: Offline";
        } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            status = "Connection: Online via Wi-Fi";
        } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            status = "Connection: Online via mobile data";
        } else {
            status = "Connection: Online";
        }
        binding.textConnectionStatus.setText(status + "\nServer: " + BuildConfig.API_BASE_URL);
    }

    private void testApi() {
        String url = BuildConfig.API_BASE_URL + "events?limit=1";
        binding.buttonTestApi.setEnabled(false);
        binding.textApiResult.setText("Requesting " + url + "\nUI thread: " + Thread.currentThread().getName());

        executor.execute(() -> {
            String thread = Thread.currentThread().getName();
            long startedAt = SystemClock.elapsedRealtime();
            String result;
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setRequestMethod("GET");
                connection.setConnectTimeout(10_000);
                connection.setReadTimeout(10_000);
                connection.setRequestProperty("Accept", "application/json");

                int code = connection.getResponseCode();
                InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
                String body = stream != null ? readFully(stream) : "";
                long elapsed = SystemClock.elapsedRealtime() - startedAt;

                String message = connection.getResponseMessage();
                String status = message != null && !message.isEmpty() ? code + " " + message : String.valueOf(code);
                result = String.format(Locale.US,
                        "GET %s\nResponse: HTTP %s in %d ms\nEvents on server: %s\nRan on thread: %s",
                        url, status, elapsed, eventTotal(body), thread);
            } catch (IOException e) {
                result = "Request failed: " + e.getMessage() + "\nRan on thread: " + thread;
            } finally {
                if (connection != null) connection.disconnect();
            }

            String finalResult = result;
            mainHandler.post(() -> {
                if (binding == null) return;
                binding.textApiResult.setText(finalResult);
                binding.buttonTestApi.setEnabled(true);
            });
        });
    }

    private static String readFully(InputStream stream) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) builder.append(line);
        }
        return builder.toString();
    }

    private static String eventTotal(String body) {
        try {
            return String.valueOf(new JSONObject(body).getJSONObject("data").getInt("total"));
        } catch (JSONException e) {
            return "-";
        }
    }

    // Notifications

    private void showNotificationStatus() {
        Context context = requireContext();
        boolean exactAllowed = ReminderScheduler.canScheduleExactAlarms(context);
        binding.textNotificationStatus.setText(String.format(Locale.US,
                "Notifications: %s\nExact alarms: %s\nPending reminders: %d",
                NotificationHelper.canPostNotifications(context) ? "Allowed" : "Blocked",
                exactAllowed ? "Allowed" : "Not allowed (reminders may arrive late)",
                ReminderScheduler.pendingCount(context)));
        binding.buttonAllowExactAlarms.setVisibility(exactAllowed ? View.GONE : View.VISIBLE);
    }

    private void sendTestNotification() {
        Context context = requireContext();
        if (!NotificationHelper.canPostNotifications(context)) {
            Snackbar.make(binding.getRoot(), "Notifications are blocked. Allow them in Settings.",
                    Snackbar.LENGTH_LONG).show();
            return;
        }
        NotificationHelper.showEventReminder(context, 1001,
                getString(R.string.demo_test_notification_title),
                getString(R.string.demo_test_notification_text), null);
    }

    private void scheduleDemoReminder() {
        Context context = requireContext();
        long triggerAt = System.currentTimeMillis() + DEMO_REMINDER_DELAY_MS;
        ReminderScheduler.schedule(context, "demo_" + triggerAt,
                getString(R.string.demo_reminder_title),
                getString(R.string.demo_reminder_text),
                null, triggerAt, triggerAt + ReminderScheduler.EVENT_LEAD_TIME_MS);

        String time = new SimpleDateFormat("h:mm:ss a", Locale.US).format(new Date(triggerAt));
        Snackbar.make(binding.getRoot(), "Reminder scheduled for " + time + ". You can close the app.",
                Snackbar.LENGTH_LONG).show();
        showNotificationStatus();
    }

    private void openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
        Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:" + requireContext().getPackageName()));
        startActivity(intent);
    }

    // Sensors

    private void startSensors() {
        Sensor accelerometer = sensorManager != null
                ? sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) : null;
        Sensor light = sensorManager != null
                ? sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT) : null;

        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        } else {
            binding.textAccelerometer.setText("Accelerometer: not available");
        }
        if (light != null) {
            sensorManager.registerListener(this, light, SensorManager.SENSOR_DELAY_UI);
        } else {
            binding.textLight.setText("Light sensor: not available");
        }
        shakeDetector.start();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (binding == null) return;
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            float x = event.values[0];
            float y = event.values[1];
            float z = event.values[2];
            double g = Math.sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH;
            binding.textAccelerometer.setText(String.format(Locale.US,
                    "Accelerometer: x %.1f  y %.1f  z %.1f m/s² (%.2f g)", x, y, z, g));
        } else if (event.sensor.getType() == Sensor.TYPE_LIGHT) {
            binding.textLight.setText(String.format(Locale.US,
                    "Light sensor: %.0f lux", event.values[0]));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void onShake() {
        if (binding == null) return;
        shakeCount++;
        binding.textShake.setText(String.format(Locale.US, "Shake detected (%d)", shakeCount));
    }

    // Telephony

    private void showTelephonyInfo() {
        Context context = requireContext();
        boolean canCall = TelephonyUtils.canUseTelephony(context);
        String operator = TelephonyUtils.networkOperatorName(context);
        binding.textTelephony.setText(String.format(Locale.US,
                "Calls and SMS: %s\nSIM: %s\nNetwork operator: %s",
                canCall ? "Supported" : "Not supported on this device",
                TelephonyUtils.simStateLabel(context),
                operator.isEmpty() ? "Unknown" : operator));
        binding.buttonCallSupport.setEnabled(canCall);
    }

    // Storage

    private void loadStorageInfo() {
        Context context = requireContext().getApplicationContext();
        executor.execute(() -> {
            int reminders = ReminderScheduler.pendingCount(context);
            int tickets = AppDatabase.getInstance(context).ticketDao().countTickets();

            File[] qrFiles = QrImageStore.directory(context).listFiles();
            int qrCount = qrFiles != null ? qrFiles.length : 0;
            long qrBytes = 0;
            if (qrFiles != null) {
                for (File file : qrFiles) qrBytes += file.length();
            }

            String text = String.format(Locale.US,
                    "SharedPreferences: %d scheduled reminder(s)\n"
                            + "SQLite (Room, mytickets.db): %d cached ticket(s)\n"
                            + "Internal storage (files/ticket_qr): %d QR image(s), %.1f KB",
                    reminders, tickets, qrCount, qrBytes / 1024f);

            mainHandler.post(() -> {
                if (binding != null) binding.textStorage.setText(text);
            });
        });
    }
}
