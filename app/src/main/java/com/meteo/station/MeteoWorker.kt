package com.meteo.station

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters

object Notif {
    fun show(ctx: Context, titre: String, corps: String) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel("meteo", "Météo horaire", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val n = NotificationCompat.Builder(ctx, "meteo")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(titre)
            .setContentText(corps.lineSequence().first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(corps))
            .setAutoCancel(true)
            .build()
        nm.notify((System.currentTimeMillis() / 1000).toInt(), n)
    }
}

class MeteoWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val pos = Loc.get(applicationContext)
        if (pos == null) {
            Notif.show(
                applicationContext,
                "📍 Position introuvable",
                "Ouvre l'appli Station Météo et autorise la localisation."
            )
            return Result.success()
        }
        return try {
            val ville = Loc.name(applicationContext, pos.first, pos.second)
            val (titre, corps) = Weather.buildMessage(ville, pos.first, pos.second)
            Notif.show(applicationContext, titre, corps)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
