package com.leborss.app;

import android.app.*;
import android.content.*;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.*;

/**
 * WorkManager Worker qui envoie une notification de rappel d'émission.
 *
 * Données d'entrée (InputData) :
 *   reminder_id  — ID unique du rappel (String)
 *   channel_name — nom de la chaîne (String)
 *   title        — titre du programme (String)
 */
public class ReminderWorker extends Worker {

    static final String CHANNEL_ID = "leborss_reminders";
    private static int notifCounter = 1000;

    public ReminderWorker(@NonNull Context ctx, @NonNull WorkerParameters params) {
        super(ctx, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        String reminderId   = getInputData().getString("reminder_id");
        String channelName  = getInputData().getString("channel_name");
        String programTitle = getInputData().getString("title");

        if (channelName  == null) channelName  = "LeBorss";
        if (programTitle == null) programTitle = "Programme";

        createNotificationChannel();

        // Intent pour ouvrir l'app au tap
        Intent launchIntent = getApplicationContext()
            .getPackageManager()
            .getLaunchIntentForPackage(getApplicationContext().getPackageName());
        PendingIntent pi = PendingIntent.getActivity(
            getApplicationContext(), 0, launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notif = new NotificationCompat.Builder(getApplicationContext(), CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("📺 " + channelName + " — maintenant")
            .setContentText(programTitle + " commence !")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build();

        NotificationManager nm = (NotificationManager)
            getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(notifCounter++, notif);

        return Result.success();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "Rappels LeBorss",
                NotificationManager.IMPORTANCE_HIGH);
            ch.enableVibration(true);
            NotificationManager nm = (NotificationManager)
                getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }
}
