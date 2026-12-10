package com.bonzibuddy.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Lembretes em notificação. O Android pode atrasar alguns minutos para poupar bateria. */
public final class Reminders extends BroadcastReceiver {
    private static final String CHANNEL = "lembretes", ID = "id";
    private static final int DAILY = 0; // os da tabela começam em 1

    @Override
    public void onReceive(Context c, Intent i) {
        if (!i.hasExtra(ID)) { // ligou o aparelho ou atualizou o app: os alarmes se perderam
            restore(c);
            return;
        }
        int id = i.getIntExtra(ID, -1);
        Memory m = Memory.of(c);
        if (id == DAILY) {
            if (m.get("diario").isEmpty()) return;
            notify(c, DAILY, "Oi" + (m.name().isEmpty() ? "" : ", " + m.name()) + "! Vem conversar comigo, tenho piada nova!");
            daily(c);
            return;
        }
        for (Memory.Reminder r : m.reminders()) {
            if (r.id != id) continue;
            notify(c, id, r.text);
            m.done(id);
        }
    }

    static void restore(Context c) {
        for (Memory.Reminder r : Memory.of(c).reminders()) schedule(c, r.id, r.at);
        daily(c);
    }

    static void add(Context c, long at, String text) { schedule(c, Memory.of(c).remind(at, text), at); }

    /** Marca o próximo lembrete diário, se estiver ligado. */
    static void daily(Context c) {
        String at = Memory.of(c).get("diario");
        if (!at.isEmpty()) schedule(c, DAILY, Brain.next(System.currentTimeMillis(), Integer.parseInt(at), false));
    }

    static void dailyOff(Context c) {
        Memory.of(c).set("diario", "");
        alarms(c).cancel(pending(c, DAILY));
    }

    static void clear(Context c) {
        for (Memory.Reminder r : Memory.of(c).reminders()) {
            alarms(c).cancel(pending(c, r.id));
            Memory.of(c).done(r.id);
        }
    }

    private static AlarmManager alarms(Context c) { return (AlarmManager) c.getSystemService(Context.ALARM_SERVICE); }

    private static PendingIntent pending(Context c, int id) {
        return PendingIntent.getBroadcast(c, id, new Intent(c, Reminders.class).putExtra(ID, id),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private static void schedule(Context c, int id, long at) {
        alarms(c).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(c, id));
    }

    private static void notify(Context c, int id, String text) {
        NotificationManager n = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            n.createNotificationChannel(new NotificationChannel(CHANNEL, "Lembretes", NotificationManager.IMPORTANCE_HIGH));
            b = new Notification.Builder(c, CHANNEL);
        } else {
            b = new Notification.Builder(c).setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
        }
        n.notify(id, b.setSmallIcon(R.drawable.ic_lembrete).setContentTitle("BonziBuddy").setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text)).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)).build());
    }
}
