package com.example.utmsurvey

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.app.ActivityCompat
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.io.FileWriter
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.*

class MainActivity : Activity(), LocationListener {
    private lateinit var map: MapView
    private lateinit var status: TextView
    private lateinit var pointsText: TextView
    private lateinit var locationManager: LocationManager
    private var last: Location? = null
    private val points = mutableListOf<SurveyPoint>()
    private val prefs by lazy { getSharedPreferences("survey", Context.MODE_PRIVATE) }
    private val archiveRequest = 22
    private var language: String
        get() = prefs.getString("language", "my") ?: "my"
        set(value) { prefs.edit().putString("language", value).apply() }

    private fun tr(key: String): String {
        val my = mapOf(
            "gps_wait" to "GPS ကို စောင့်ဆိုင်းနေသည်…",
            "settings" to "ဆက်တင်",
            "layers_road" to "လမ်းမြေပုံ (Online/Cache)",
            "layers_topo" to "မြေမျက်နှာသွင်ပြင် (Online/Cache)",
            "layers_sat" to "ဂြိုဟ်တုပုံ (Online/Cache)",
            "layers_off_topo" to "Offline မြေမျက်နှာသွင်ပြင် ZIP",
            "layers_off_sat" to "Offline ဂြိုဟ်တုပုံ ZIP",
            "import_zip" to "Map ZIP ထည့်",
            "gps_refresh" to "GPS ပြန်ဖတ်",
            "save_point" to "Point သိမ်း",
            "export_csv" to "CSV ထုတ်",
            "help" to "အင်တာနက်မရှိဘဲ အသုံးပြုရန် စစ်ကိုင်းတိုင်းအတွက် မြေမျက်နှာသွင်ပြင် (.png) နှင့် ဂြိုဟ်တုပုံ (.jpg) XYZ tile ZIP များကို သီးခြားရယူပြီး ‘Map ZIP ထည့်’ ဖြင့် ထည့်သွင်းပါ။ ထို့နောက် သက်ဆိုင်ရာ Offline layer ကို ရွေးပါ။ ZIP ထဲတွင် {z}/{x}/{y}.png သို့မဟုတ် .jpg ဖိုင်များ ပါရပါမည်။",
            "points" to "သိမ်းထားသော Point: %d ခု",
            "gps_on" to "လက်ရှိ GPS",
            "gps_off" to "GPS ပိတ်ထားသည်။ ဖွင့်ပေးပါ။",
            "gps_permission" to "GPS ဖွင့်ပြီး တည်နေရာခွင့်ပြုချက် ပေးပါ။",
            "no_gps" to "GPS တည်နေရာ မရသေးပါ",
            "saved" to "%s သိမ်းပြီးပါပြီ",
            "no_points" to "သိမ်းထားသော Point မရှိသေးပါ",
            "csv_saved" to "CSV သိမ်းပြီး: %s",
            "csv_error" to "CSV ထုတ်မရပါ: %s",
            "imported" to "မြေပုံ ZIP ထည့်ပြီးပါပြီ။ သက်ဆိုင်ရာ Offline layer ကို ရွေးပါ။",
            "import_error" to "Import မအောင်မြင်ပါ: %s",
            "read_error" to "ဖိုင်ဖတ်မရပါ",
            "language_title" to "ဘာသာစကား ရွေးချယ်ရန်",
            "language_my" to "မြန်မာစာ",
            "language_en" to "English",
            "language_changed" to "ဘာသာစကား ပြောင်းလဲပြီးပါပြီ",
            "altitude" to "အမြင့်",
            "accuracy" to "တိကျမှု"
        )
        val en = mapOf(
            "gps_wait" to "Waiting for GPS…", "settings" to "Settings",
            "layers_road" to "Road map (Online/Cache)", "layers_topo" to "Topographic (Online/Cache)",
            "layers_sat" to "Satellite (Online/Cache)", "layers_off_topo" to "Offline Topographic ZIP",
            "layers_off_sat" to "Offline Satellite ZIP", "import_zip" to "Import Map ZIP",
            "gps_refresh" to "Refresh GPS", "save_point" to "Save Point", "export_csv" to "Export CSV",
            "help" to "For offline use, import separate Sagaing Region Topographic (.png) and Satellite (.jpg) XYZ tile ZIP archives, then select the matching Offline layer. ZIP entries must use {z}/{x}/{y}.png or .jpg.",
            "points" to "Saved points: %d", "gps_on" to "Current GPS", "gps_off" to "GPS is disabled. Please enable it.",
            "gps_permission" to "Enable GPS and grant location permission.", "no_gps" to "GPS location is not available yet",
            "saved" to "%s saved", "no_points" to "No saved points yet", "csv_saved" to "CSV saved: %s",
            "csv_error" to "Could not export CSV: %s", "imported" to "Map ZIP imported. Select the matching Offline layer.",
            "import_error" to "Import failed: %s", "read_error" to "Cannot read file", "language_title" to "Choose language",
            "language_my" to "Myanmar", "language_en" to "English", "language_changed" to "Language changed",
            "altitude" to "Altitude", "accuracy" to "Accuracy"
        )
        return (if (language == "my") my else en)[key] ?: key
    }

    private fun showSettings() {
        val options = arrayOf(tr("language_my"), tr("language_en"))
        val selected = if (language == "my") 0 else 1
        AlertDialog.Builder(this)
            .setTitle(tr("language_title"))
            .setSingleChoiceItems(options, selected) { dialog, which ->
                language = if (which == 0) "my" else "en"
                dialog.dismiss()
                Toast.makeText(this, tr("language_changed"), Toast.LENGTH_SHORT).show()
                buildUi()
            }
            .setNegativeButton(if (language == "my") "ပိတ်" else "Cancel", null)
            .show()
    }
    private val topoSource by lazy { XYTileSource("OpenTopoMap", 3, 17, 256, ".png", arrayOf("https://a.tile.opentopomap.org/", "https://b.tile.opentopomap.org/", "https://c.tile.opentopomap.org/")) }
    private val satelliteSource by lazy { XYTileSource("EsriWorldImagery", 3, 18, 256, ".jpg", arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/")) }
    private val offlineTopoSource by lazy { XYTileSource("OfflineTopoArchive", 0, 19, 256, ".png", arrayOf("https://offline.invalid/")) }
    private val offlineSatelliteSource by lazy { XYTileSource("OfflineSatelliteArchive", 0, 19, 256, ".jpg", arrayOf("https://offline.invalid/")) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = packageName
        Configuration.getInstance().osmdroidBasePath = getExternalFilesDir(null)
        Configuration.getInstance().osmdroidTileCache = File(getExternalFilesDir(null), "tiles")
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        loadPoints()
        buildUi()
        requestGps()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(12, 10, 12, 8) }
        val heading = TextView(this).apply { text = "UTM SURVEY & MINING"; textSize = 20f; gravity = Gravity.CENTER; setTextColor(0xff145744.toInt()); setPadding(4, 4, 4, 10) }
        root.addView(heading)
        val settingsRow = LinearLayout(this).apply { gravity = Gravity.END }
        settingsRow.addView(makeButton("⚙ ${tr("settings")}", ::showSettings))
        root.addView(settingsRow)
        status = TextView(this).apply { text = tr("gps_wait"); textSize = 14f; setPadding(8, 8, 8, 8) }
        root.addView(status)
        map = MapView(this).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(7.0)
            controller.setCenter(GeoPoint(21.0, 96.0))
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        root.addView(map)
        val layerRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val layer = Spinner(this)
        val layerNames = arrayOf(tr("layers_road"), tr("layers_topo"), tr("layers_sat"), tr("layers_off_topo"), tr("layers_off_sat"))
        layer.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, layerNames)
        layer.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                when (position) {
                    0 -> map.setTileSource(TileSourceFactory.MAPNIK)
                    1 -> map.setTileSource(topoSource)
                    2 -> map.setTileSource(satelliteSource)
                    3 -> map.setTileSource(offlineTopoSource)
                    4 -> map.setTileSource(offlineSatelliteSource)
                }
                map.invalidate()
            }
        }
        layerRow.addView(layer, LinearLayout.LayoutParams(0, -2, 1f))
        layerRow.addView(makeButton(tr("import_zip"), ::chooseArchive))
        root.addView(layerRow)
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        actions.addView(makeButton(tr("gps_refresh"), ::requestGps))
        actions.addView(makeButton(tr("save_point"), ::savePoint))
        actions.addView(makeButton(tr("export_csv"), ::exportCsv))
        root.addView(actions)
        val mapHelp = TextView(this).apply { text = tr("help"); textSize = 11f; setPadding(5, 6, 5, 2) }
        root.addView(mapHelp)
        pointsText = TextView(this).apply { textSize = 12f; setPadding(5, 4, 5, 2) }
        root.addView(pointsText)
        setContentView(root)
        refreshPoints()
    }

    private fun makeButton(label: String, action: () -> Unit): Button = Button(this).apply { text = label; textSize = 11f; setOnClickListener { action() } }

    private fun chooseArchive() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/zip"
        }
        startActivityForResult(intent, archiveRequest)
    }

    @Deprecated("Legacy activity result API retained for minSdk compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != archiveRequest || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            val dir = File(getExternalFilesDir(null), "tiles").apply { mkdirs() }
            val name = "offline_map_${System.currentTimeMillis()}.zip"
            val target = File(dir, name)
            contentResolver.openInputStream(uri)?.use { input -> FileOutputStream(target).use { output -> input.copyTo(output) } }
                ?: throw IllegalStateException(tr("read_error"))
            Toast.makeText(this, tr("imported"), Toast.LENGTH_LONG).show()
            map.invalidate()
        } catch (e: Exception) {
            Toast.makeText(this, String.format(tr("import_error"), e.message), Toast.LENGTH_LONG).show()
        }
    }

    private fun requestGps() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 11)
            return
        }
        try {
            val providers = locationManager.getProviders(true)
            providers.forEach { p -> locationManager.requestLocationUpdates(p, 1500L, 1f, this) }
            val best = providers.mapNotNull { locationManager.getLastKnownLocation(it) }.maxByOrNull { it.time }
            if (best != null) onLocationChanged(best)
        } catch (_: Exception) { status.text = tr("gps_permission") }
    }

    override fun onLocationChanged(location: Location) {
        last = location
        val utm = UTM.fromLatLon(location.latitude, location.longitude)
        status.text = String.format(Locale.US,
            if (language == "my") "လတ္တီတွဒ် %.6f   လောင်ဂျီတွဒ် %.6f\nUTM Zone %d%s | အရှေ့ E %.1f m | မြောက် N %.1f m\nအမြင့် %.1f m | တိကျမှု %.1f m" else "Lat %.6f   Lon %.6f\nUTM Zone %d%s | Easting %.1f m | Northing %.1f m\nAltitude %.1f m | Accuracy %.1f m",
            location.latitude, location.longitude, utm.zone, if (location.latitude >= 0) "N" else "S", utm.easting, utm.northing,
            location.altitude, location.accuracy)
        map.controller.setCenter(GeoPoint(location.latitude, location.longitude))
        map.overlays.removeAll { it is Marker && it.title == tr("gps_on") }
        Marker(map).also { it.position = GeoPoint(location.latitude, location.longitude); it.title = tr("gps_on"); map.overlays.add(it) }
        map.invalidate()
    }

    private fun savePoint() {
        val l = last ?: run { Toast.makeText(this, tr("no_gps"), Toast.LENGTH_SHORT).show(); return }
        val name = "Sample-${points.size + 1}"
        val u = UTM.fromLatLon(l.latitude, l.longitude)
        points.add(SurveyPoint(name, l.latitude, l.longitude, u.zone, u.easting, u.northing, l.altitude, l.accuracy))
        prefs.edit().putString("points", points.joinToString("\n") { it.toLine() }).apply()
        Marker(map).also { it.position = GeoPoint(l.latitude, l.longitude); it.title = name; map.overlays.add(it) }
        map.invalidate(); refreshPoints()
        Toast.makeText(this, String.format(tr("saved"), name), Toast.LENGTH_SHORT).show()
    }

    private fun refreshPoints() { pointsText.text = String.format(tr("points"), points.size) }
    private fun loadPoints() {
        prefs.getString("points", "")?.lines()?.filter { it.isNotBlank() }?.forEach { line ->
            val a = line.split(","); if (a.size == 8) try { points.add(SurveyPoint(a[0], a[1].toDouble(), a[2].toDouble(), a[3].toInt(), a[4].toDouble(), a[5].toDouble(), a[6].toDouble(), a[7].toFloat())) } catch (_: Exception) { }
        }
    }
    private fun exportCsv() {
        if (points.isEmpty()) { Toast.makeText(this, tr("no_points"), Toast.LENGTH_SHORT).show(); return }
        try {
            val f = File(getExternalFilesDir(null), "survey_points.csv")
            FileWriter(f).use { w -> w.append("name,latitude,longitude,utm_zone,easting_m,northing_m,altitude_m,accuracy_m\n"); points.forEach { w.append(it.toLine()).append("\n") } }
            Toast.makeText(this, String.format(tr("csv_saved"), f.absolutePath), Toast.LENGTH_LONG).show()
        } catch (e: Exception) { Toast.makeText(this, String.format(tr("csv_error"), e.message), Toast.LENGTH_LONG).show() }
    }
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) { status.text = tr("gps_off") }
    override fun onStatusChanged(provider: String?, s: Int, extras: Bundle?) {}
    override fun onPause() { super.onPause(); map.onPause(); if (::locationManager.isInitialized) locationManager.removeUpdates(this) }
    override fun onResume() { super.onResume(); map.onResume(); requestGps() }

    data class SurveyPoint(val name: String, val lat: Double, val lon: Double, val zone: Int, val e: Double, val n: Double, val alt: Double, val acc: Float) {
        fun toLine() = "$name,$lat,$lon,$zone,$e,$n,$alt,$acc"
    }
}

// WGS84 / UTM conversion (meters). Zone is selected automatically from longitude.
data class UTMCoord(val zone: Int, val easting: Double, val northing: Double)
object UTM {
    fun fromLatLon(lat: Double, lon: Double): UTMCoord {
        val a = 6378137.0; val eccSq = 0.00669437999014; val k0 = 0.9996
        val zone = floor((lon + 180.0) / 6.0).toInt() + 1
        val lonOrigin = (zone - 1) * 6 - 180 + 3
        val latRad = Math.toRadians(lat); val lonRad = Math.toRadians(lon); val originRad = Math.toRadians(lonOrigin.toDouble())
        val eccPrime = eccSq / (1 - eccSq)
        val n = a / sqrt(1 - eccSq * sin(latRad).pow(2)); val t = tan(latRad).pow(2); val c = eccPrime * cos(latRad).pow(2); val aa = cos(latRad) * (lonRad - originRad)
        val m = a * ((1 - eccSq / 4 - 3 * eccSq.pow(2) / 64 - 5 * eccSq.pow(3) / 256) * latRad - (3 * eccSq / 8 + 3 * eccSq.pow(2) / 32 + 45 * eccSq.pow(3) / 1024) * sin(2 * latRad) + (15 * eccSq.pow(2) / 256 + 45 * eccSq.pow(3) / 1024) * sin(4 * latRad) - (35 * eccSq.pow(3) / 3072) * sin(6 * latRad))
        val easting = k0 * n * (aa + (1 - t + c) * aa.pow(3) / 6 + (5 - 18 * t + t.pow(2) + 72 * c - 58 * eccPrime) * aa.pow(5) / 120) + 500000.0
        var northing = k0 * (m + n * tan(latRad) * (aa.pow(2) / 2 + (5 - t + 9 * c + 4 * c.pow(2)) * aa.pow(4) / 24 + (61 - 58 * t + t.pow(2) + 600 * c - 330 * eccPrime) * aa.pow(6) / 720))
        if (lat < 0) northing += 10000000.0
        return UTMCoord(zone, easting, northing)
    }
}
