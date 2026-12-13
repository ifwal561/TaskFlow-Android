package id.ifwal.taskflow;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.Manifest;
import android.content.pm.PackageManager;

import androidx.core.app.NotificationCompat;

public class ReminderReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID =
            "taskflow_reminder";

    @Override
    public void onReceive(Context context, Intent intent) {

        String namaTugas =
                intent.getStringExtra("namaTugas");

        int notificationId =
                intent.getIntExtra("notificationId", 1001);

        if (namaTugas == null) {
            namaTugas = "Aktivitas TaskFlow";
        }

        NotificationManager manager =
                (NotificationManager) context.getSystemService(
                        Context.NOTIFICATION_SERVICE);

        // Membuat channel notifikasi
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Pengingat TaskFlow",
                            NotificationManager.IMPORTANCE_HIGH
                    );

            channel.setDescription(
                    "Pengingat aktivitas harian TaskFlow");

            channel.enableVibration(true);

            manager.createNotificationChannel(channel);
        }

        // Memeriksa izin notifikasi
        if (Build.VERSION.SDK_INT >= 33) {

            if (context.checkSelfPermission(
                    Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {

                return;
            }
        }

        // Membuat notifikasi
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(
                        context, CHANNEL_ID)

                        .setSmallIcon(
                                R.drawable.ic_launcher_foreground)

                        .setContentTitle(
                                "⏰ Waktunya Beraktivitas!")

                        .setContentText(
                                "Jangan lupa: " + namaTugas)

                        .setPriority(
                                NotificationCompat.PRIORITY_HIGH)

                        .setAutoCancel(true);

        manager.notify(notificationId, builder.build());
    }
}
