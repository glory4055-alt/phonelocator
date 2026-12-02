package ir.phonelocator.app

import android.content.Context
import android.location.Location
import android.os.Build
import android.telephony.SmsManager
import java.util.Locale

object Sms {
    const val REQ = "PLOC1 REQ"
    const val LOC = "PLOC1 LOC"
    const val SOS = "PLOC1 SOS"

    fun send(ctx: Context, to: String, text: String): Boolean {
        return try {
            val sm = smsManager(ctx)
            val parts = sm.divideMessage(text)
            sm.sendMultipartTextMessage(to, null, parts, null, null)
            true
        } catch (e: Exception) { false }
    }

    @Suppress("DEPRECATION")
    private fun smsManager(ctx: Context): SmsManager =
        if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(SmsManager::class.java) else SmsManager.getDefault()

    fun locBody(tag: String, l: Location?): String {
        if (l == null) return "$tag NOLOC"
        val lat = String.format(Locale.US, "%.6f", l.latitude)
        val lon = String.format(Locale.US, "%.6f", l.longitude)
        val acc = l.accuracy.toInt()
        val ts = System.currentTimeMillis() / 1000
        return "$tag $lat $lon $acc $ts\nhttps://maps.google.com/?q=$lat,$lon"
    }

    /** Returns "lat,lon,acc,ts" or null (also null for NOLOC). */
    fun parse(body: String, tag: String): String? {
        val first = body.trim().lineSequence().firstOrNull() ?: return null
        if (!first.startsWith(tag)) return null
        val t = first.removePrefix(tag).trim().split(" ").filter { it.isNotEmpty() }
        if (t.size < 4) return null
        val lat = t[0].toDoubleOrNull() ?: return null
        val lon = t[1].toDoubleOrNull() ?: return null
        return "$lat,$lon,${t[2]},${t[3]}"
    }
}
