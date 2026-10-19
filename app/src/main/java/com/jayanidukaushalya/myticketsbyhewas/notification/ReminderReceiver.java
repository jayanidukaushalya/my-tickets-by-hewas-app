package com.jayanidukaushalya.myticketsbyhewas.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!ReminderScheduler.ACTION_SHOW_REMINDER.equals(intent.getAction())) return;

        String reminderId = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID);
        if (reminderId == null) return;

        ReminderScheduler.Reminder reminder = ReminderScheduler.take(context, reminderId);
        if (reminder == null) return;

        NotificationHelper.showEventReminder(
                context, reminderId.hashCode(), reminder.title, reminder.text, reminder.purchaseId);
    }
}
