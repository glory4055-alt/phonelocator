package ir.phonelocator.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat

object LocationHelper {
    /** Calls cb once (on the main thread) with a fresh fix, or the last known one, or null. */
    @SuppressLint("MissingPermission")
    fun get(ctx: Context, cb: (Location?) -> Unit) {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            cb(null); return
        }
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).filter {
            try { lm.isProviderEnabled(it) } catch (e: Exception) { false }
        }
        val last = providers.mapNotNull {
            try { lm.getLastKnownLocation(it) } catch (e: Exception) { null }
        }.maxByOrNull { it.time }
        if (providers.isEmpty()) { cb(last); return }

        var done = false
        var pending = providers.size
        val cancel = CancellationSignal()
        val handler = Handler(Looper.getMainLooper())
        fun finish(l: Location?) {
            if (done) return
            done = true
            handler.removeCallbacksAndMessages(null)
            try { cancel.cancel() } catch (e: Exception) {}
            cb(l ?: last)
        }
        handler.postDelayed({ finish(null) }, 9000)
        val exec = ContextCompat.getMainExecutor(ctx)
        for (p in providers) {
            lm.getCurrentLocation(p, cancel, exec) { loc ->
                if (loc != null) finish(loc)
                else { pending--; if (pending <= 0) finish(null) }
            }
        }
    }
}
