package ir.phonelocator.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MapActivity : AppCompatActivity() {
    private var map: MapView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val cfg = Configuration.getInstance()
        cfg.userAgentValue = packageName
        cfg.osmdroidBasePath = File(cacheDir, "osm")
        cfg.osmdroidTileCache = File(cacheDir, "osm/tiles")

        val loc = intent.getStringExtra("loc")?.split(",")
        val from = intent.getStringExtra("from") ?: ""
        val sos = intent.getBooleanExtra("sos", false)
        if (loc == null || loc.size < 4) { finish(); return }
        val lat = loc[0].toDouble(); val lon = loc[1].toDouble()
        val acc = loc[2]; val ts = loc[3].toLongOrNull() ?: 0L
        val whenStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(ts * 1000))

        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val info = TextView(this).apply {
            textSize = 16f; setPadding(24, 24, 24, 24)
            text = (if (sos) "⚠ SOS از " else "مکان ") + from + "\nزمان: $whenStr\nدقت تقریبی: $acc متر"
        }
        val mv = MapView(this).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(16.0)
            val p = GeoPoint(lat, lon)
            controller.setCenter(p)
            val m = Marker(this); m.position = p
            m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            overlays.add(m)
        }
        map = mv
        val btn = Button(this).apply {
            text = "باز کردن در برنامه‌ی نقشه گوشی"
            setOnClickListener {
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon")))
                } catch (e: Exception) {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=$lat,$lon")))
                }
            }
        }
        root.addView(info)
        root.addView(mv, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(btn)
        setContentView(root)
    }

    override fun onResume() { super.onResume(); map?.onResume() }
    override fun onPause() { super.onPause(); map?.onPause() }
}
