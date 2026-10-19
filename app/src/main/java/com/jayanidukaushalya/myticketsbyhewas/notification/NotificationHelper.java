package com.jayanidukaushalya.myticketsbyhewas.notification;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.jayanidukaushalya.myticketsbyhewas.MainActivity;
import com.jayanidukaushalya.myticketsbyhewas.R;

public final class NotificationHelper {

    public static final String CHANNEL_PURCHASES = "purchases";
    public static final String CHANNEL_REMINDERS = "event_reminders";
    public static final String EXTRA_TICKET_ID = "notification_ticket_id";

    private NotificationHelper() {
    }

    public static void createChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) return;

        NotificationChannel purchases = new NotificationChannel(
                CHANNEL_PURCHASES,
                context.getString(R.string.notification_channel_purchases),
                NotificationManager.IMPORTANCE_DEFAULT);
        purchases.setDescription(context.getString(R.string.notification_channel_purchases_desc));

        NotificationChannel reminders = new NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.notification_channel_reminders),
                NotificationManager.IMPORTANCE_HIGH);
        reminders.setDescription(context.getString(R.string.notification_channel_reminders_desc));

        manager.createNotificationChannel(purchases);
        manager.createNotificationChannel(reminders);
    }

    public static boolean canPostNotifications(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    public static void showPurchaseConfirmed(Context context, String eventName, int ticketCount,
                                             @Nullable String purchaseId) {
        String text = context.getResources().getQuantityString(
                R.plurals.notification_purchase_text, ticketCount, ticketCount, eventName);
        show(context, CHANNEL_PURCHASES, purchaseId != null ? purchaseId.hashCode() : 1,
                context.getString(R.string.notification_purchase_title), text, purchaseId);
    }

    public static void showEventReminder(Context context, int notificationId, String title,
                                         String text, @Nullable String purchaseId) {
        show(context, CHANNEL_REMINDERS, notificationId, title, text, purchaseId);
    }

    private static void show(Context context, String channelId, int notificationId, String title,
                             String text, @Nullable String purchaseId) {
        createChannels(context);
        if (!canPostNotifications(context)) return;

        Intent intent = new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (purchaseId != null) intent.putExtra(EXTRA_TICKET_ID, purchaseId);

        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                notificationId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.primary))
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setPriority(CHANNEL_REMINDERS.equals(channelId)
                        ? NotificationCompat.PRIORITY_HIGH
                        : NotificationCompat.PRIORITY_DEFAULT);

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build());
        } catch (SecurityException ignored) {
        }
    }
}
