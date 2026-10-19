package com.jayanidukaushalya.myticketsbyhewas.notification;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.annotation.Nullable;

import com.jayanidukaushalya.myticketsbyhewas.R;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public final class ReminderScheduler {

    static final String ACTION_SHOW_REMINDER = "com.jayanidukaushalya.myticketsbyhewas.SHOW_REMINDER";
    static final String EXTRA_REMINDER_ID = "reminder_id";

    public static final long EVENT_LEAD_TIME_MS = 60 * 60 * 1000L;

    private static final String PREFS = "event_reminders";

    private ReminderScheduler() {
    }

    static final class Reminder {
        final String title;
        final String text;
        @Nullable final String purchaseId;
        final long triggerAt;
        final long expiresAt;

        Reminder(String title, String text, @Nullable String purchaseId, long triggerAt, long expiresAt) {
            this.title = title;
            this.text = text;
            this.purchaseId = purchaseId;
            this.triggerAt = triggerAt;
            this.expiresAt = expiresAt;
        }
    }

    /**
     * Schedules a reminder one hour before the event starts. Returns false when that
     * time has already passed.
     */
    public static boolean scheduleEventReminder(Context context, String reminderId, String eventName,
                                                long eventStartMs, @Nullable String purchaseId) {
        long triggerAt = eventStartMs - EVENT_LEAD_TIME_MS;
        if (triggerAt <= System.currentTimeMillis()) return false;

        SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.US);
        timeFormat.setTimeZone(TimeZone.getTimeZone("Asia/Colombo"));

        schedule(context, reminderId,
                context.getString(R.string.notification_reminder_title),
                context.getString(R.string.notification_reminder_text, eventName,
                        timeFormat.format(new Date(eventStartMs))),
                purchaseId, triggerAt, eventStartMs);
        return true;
    }

    public static void schedule(Context context, String reminderId, String title, String text,
                                @Nullable String purchaseId, long triggerAt, long expiresAt) {
        JSONObject json = new JSONObject();
        try {
            json.put("title", title);
            json.put("text", text);
            json.put("purchaseId", purchaseId);
            json.put("triggerAt", triggerAt);
            json.put("expiresAt", expiresAt);
        } catch (JSONException e) {
            return;
        }
        prefs(context).edit().putString(reminderId, json.toString()).apply();
        setAlarm(context, reminderId, triggerAt);
    }

    public static boolean canScheduleExactAlarms(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true;
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        return alarmManager != null && alarmManager.canScheduleExactAlarms();
    }

    public static int pendingCount(Context context) {
        return prefs(context).getAll().size();
    }

    /** Called after a reboot, when Android has cleared all alarms. */
    static void rescheduleAll(Context context) {
        long now = System.currentTimeMillis();
        SharedPreferences prefs = prefs(context);
        for (Map.Entry<String, ?> entry : prefs.getAll().entrySet()) {
            Reminder reminder = parse(String.valueOf(entry.getValue()));
            if (reminder == null || reminder.expiresAt <= now) {
                prefs.edit().remove(entry.getKey()).apply();
            } else {
                setAlarm(context, entry.getKey(), Math.max(reminder.triggerAt, now + 1000));
            }
        }
    }

    @Nullable
    static Reminder take(Context context, String reminderId) {
        SharedPreferences prefs = prefs(context);
        Reminder reminder = parse(prefs.getString(reminderId, null));
        prefs.edit().remove(reminderId).apply();
        return reminder;
    }

    private static void setAlarm(Context context, String reminderId, long triggerAt) {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        if (alarmManager == null) return;

        Intent intent = new Intent(context, ReminderReceiver.class)
                .setAction(ACTION_SHOW_REMINDER)
                .putExtra(EXTRA_REMINDER_ID, reminderId);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                reminderId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (canScheduleExactAlarms(context)) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent);
        }
    }

    @Nullable
    private static Reminder parse(@Nullable String value) {
        if (value == null) return null;
        try {
            JSONObject json = new JSONObject(value);
            return new Reminder(
                    json.getString("title"),
                    json.getString("text"),
                    json.isNull("purchaseId") ? null : json.getString("purchaseId"),
                    json.getLong("triggerAt"),
                    json.getLong("expiresAt"));
        } catch (JSONException e) {
            return null;
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
