package com.example.ilactakip

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object Bildirim {
    private const val KANAL = "skt_uyari"

    fun kanalOlustur(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val kanal = NotificationChannel(
                KANAL, "SKT uyarıları", NotificationManager.IMPORTANCE_DEFAULT
            )
            kanal.description = "SKT'si yaklaşan ilaçlar için uyarılar"
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(kanal)
        }
    }

    fun izinVar(context: Context): Boolean {
        return Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun goster(context: Context, id: Int, baslik: String, metin: String) {
        if (!izinVar(context)) return
        kanalOlustur(context)
        val ac = PendingIntent.getActivity(
            context, 0, Intent(context, OzetActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val bildirim = NotificationCompat.Builder(context, KANAL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(baslik)
            .setContentText(metin)
            .setStyle(NotificationCompat.BigTextStyle().bigText(metin))
            .setContentIntent(ac)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, bildirim)
    }
}