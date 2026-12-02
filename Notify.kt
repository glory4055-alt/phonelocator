package ir.phonelocator.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.Manifest
import androidx.core.app.NotificationCompat

object Notify {
    private const val CH_NORMAL = "ploc_normal"
    private const val CH_SOS = "ploc_sos"

    private fun nm(c: Context) = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun ensure(c: Context) {
        nm(c).createNotificationChannel(NotificationChannel(CH_NORMAL, "پیام‌های ردیاب", NotificationManager.IMPORTANCE_DEFAULT))
        nm(c).createNotificationChannel(NotificationChannel(CH_SOS, "هشدار SOS", NotificationManager.IMPORTANCE_HIGH))
    }

    private fun canPost(c: Context) =
        c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun mapIntent(c: Context, from: String, loc: String, sos: Boolean): PendingIntent {
        val i = Intent(c, MapActivity::class.java)
            .putExtra("loc", loc).putExtra("from", from).putExtra("sos", sos)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(c, Prefs.norm(from).hashCode() + if (sos) 1 else 0, i,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun location(c: Context, from: String, loc: String) {
        if (!canPost(c)) return
        ensure(c)
        val n = NotificationCompat.Builder(c, CH_NORMAL)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle("مکان دریافت شد")
            .setContentText("از شماره $from؛ برای دیدن روی نقشه لمس کنید")
            .setContentIntent(mapIntent(c, from, loc, false))
            .setAutoCancel(true).build()
        nm(c).notify(Prefs.norm(from).hashCode(), n)
    }

    fun sos(c: Context, from: String, loc: String?) {
        if (!canPost(c)) return
        ensure(c)
        val b = NotificationCompat.Builder(c, CH_SOS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("⚠ هشدار SOS")
            .setContentText("از شماره $from" + if (loc == null) " (مکان نامشخص)" else "؛ لمس کنید تا مکان را ببینید")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
        if (loc != null) b.setContentIntent(mapIntent(c, from, loc, true))
        nm(c).notify(Prefs.norm(from).hashCode() + 7, b.build())
    }

    fun askShare(c: Context, from: String) {
        if (!canPost(c)) return
        ensure(c)
        val i = Intent(c, ShareReceiver::class.java).putExtra("to", from)
        val pi = PendingIntent.getBroadcast(c, Prefs.norm(from).hashCode(), i,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(c, CH_SOS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("درخواست مکان")
            .setContentText("شماره $from مکان شما را خواسته است. ارسال شود؟")
            .addAction(0, "بله، بفرست", pi)
            .setAutoCancel(true).build()
        nm(c).notify(Prefs.norm(from).hashCode() + 3, n)
    }
}
