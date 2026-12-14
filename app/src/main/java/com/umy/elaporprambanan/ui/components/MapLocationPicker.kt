package com.umy.elaporprambanan.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.preference.PreferenceManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.*

private fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return 2 * r * asin(sqrt(a))
}

@SuppressLint("MissingPermission")
private fun fetchDeviceLocation(context: Context, onResult: (GeoPoint?) -> Unit) {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (lm == null) {
        onResult(null)
        return
    }

    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    for (provider in providers) {
        val loc = try { lm.getLastKnownLocation(provider) } catch (_: Exception) { null }
        if (loc != null) {
            onResult(GeoPoint(loc.latitude, loc.longitude))
            return
        }
    }

    val activeProvider = when {
        lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
        lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
        else -> null
    }

    if (activeProvider == null) {
        onResult(null)
        return
    }

    try {
        lm.requestSingleUpdate(activeProvider, object : LocationListener {
            override fun onLocationChanged(location: Location) {
                onResult(GeoPoint(location.latitude, location.longitude))
            }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }, Looper.getMainLooper())
    } catch (_: Exception) {
        onResult(null)
    }
}

private suspend fun reverseGeocodeNominatim(lat: Double, lng: Double): String {
    return withContext(Dispatchers.IO) {
        try {
            val url = URL("https://nominatim.openstreetmap.org/reverse?format=json&lat=$lat&lon=$lng")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "ELaporPolsekPrambanan/1.0 (UMY)")
                connectTimeout = 5000
                readTimeout = 5000
            }
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(text).optString("display_name")
                .takeIf { it.isNotBlank() }
                ?: "Koordinat (${"%.5f".format(lat)}, ${"%.5f".format(lng)})"
        } catch (_: Exception) {
            "Koordinat (${"%.5f".format(lat)}, ${"%.5f".format(lng)})"
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
fun MapLocationPickerDialog(
    initialLat: Double = -7.75419,
    initialLng: Double = 110.50031,
    initialAddress: String = "Mapolsek Prambanan, Tlogo, Kec. Prambanan, Kabupaten Klaten",
    onDismiss: () -> Unit,
    onConfirmLocation: (lat: Double, lng: Double, resolvedAddress: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val safeDefaultAddress = remember(initialAddress) {
        if (initialAddress.contains("Kapuas", ignoreCase = true) || initialAddress.isBlank()) {
            "Mapolsek Prambanan, Tlogo, Kec. Prambanan, Kabupaten Klaten"
        } else {
            initialAddress
        }
    }

    var pickedLat by remember { mutableDoubleStateOf(initialLat) }
    var pickedLng by remember { mutableDoubleStateOf(initialLng) }
    var pickedAddress by remember { mutableStateOf(safeDefaultAddress) }
    var gpsStatusNote by remember { mutableStateOf<String?>(null) }
    var isLocatingGps by remember { mutableStateOf(false) }

    val mapHolder = remember { arrayOfNulls<MapView>(1) }
    val markerHolder = remember { arrayOfNulls<Marker>(1) }

    val polsekPoint = remember { GeoPoint(-7.75419, 110.50031) }

    val distanceFromPolsek = remember(pickedLat, pickedLng) {
        calculateDistanceKm(-7.75419, 110.50031, pickedLat, pickedLng)
    }
    val isOutOfJurisdiction = distanceFromPolsek > 7.0

    fun updatePickedPoint(point: GeoPoint, moveCamera: Boolean = false) {
        pickedLat = point.latitude
        pickedLng = point.longitude
        markerHolder[0]?.position = point
        if (moveCamera) {
            mapHolder[0]?.controller?.animateTo(point)
        }
        mapHolder[0]?.invalidate()
        scope.launch {
            pickedAddress = reverseGeocodeNominatim(point.latitude, point.longitude)
        }
    }

    fun moveToDeviceGps() {
        isLocatingGps = true
        gpsStatusNote = null
        fetchDeviceLocation(context) { deviceGeo ->
            isLocatingGps = false
            if (deviceGeo != null) {
                gpsStatusNote = null
                updatePickedPoint(deviceGeo, moveCamera = true)
            } else {
                gpsStatusNote = "GPS emulator belum aktif. Atur lokasi di Extended Controls (...) emulator atau ketuk peta."
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            moveToDeviceGps()
        } else {
            gpsStatusNote = "Izin lokasi ditolak. Pilih titik secara manual pada peta."
        }
    }

    DisposableEffect(Unit) {
        Configuration.getInstance().load(
            context.applicationContext,
            PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        )
        Configuration.getInstance().userAgentValue = context.packageName
        onDispose {
            mapHolder[0]?.onPause()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.84f)
                .clip(RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            color = Color.White
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = NavyPolsek,
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pilih Titik Lokasi TKP", color = Color.White, fontWeight = FontWeight.Bold)
                            Text(
                                "Ketuk peta 1x / tahan & geser pin • Lingkaran = 7 km",
                                color = Color(0xFFCBD5E1),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        IconButton(
                            enabled = !isLocatingGps,
                            onClick = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.ACCESS_FINE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    moveToDeviceGps()
                                } else {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Default.GpsFixed, contentDescription = "GPS Lokasi Saya", tint = Color(0xFF93C5FD))
                        }
                        IconButton(onClick = {
                            gpsStatusNote = null
                            updatePickedPoint(polsekPoint, moveCamera = true)
                        }) {
                            Icon(Icons.Default.LocalPolice, contentDescription = "Pusat Polsek", tint = Color.White)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds()
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            MapView(ctx).apply {
                                setTileSource(TileSourceFactory.MAPNIK)
                                setMultiTouchControls(true)
                                controller.setZoom(15.5)
                                val startPoint = GeoPoint(initialLat, initialLng)
                                controller.setCenter(startPoint)

                                setOnTouchListener { v, _ ->
                                    v.parent?.requestDisallowInterceptTouchEvent(true)
                                    false
                                }

                                // 1. Lingkaran radius 7 km (paling bawah, tidak menangkap klik)
                                val circlePoints = Polygon.pointsAsCircle(polsekPoint, 7000.0)
                                val radiusCircle = Polygon().apply {
                                    points = circlePoints
                                    fillPaint.color = android.graphics.Color.argb(25, 59, 130, 246)
                                    outlinePaint.color = android.graphics.Color.rgb(27, 54, 93)
                                    outlinePaint.strokeWidth = 3f
                                    setOnClickListener { _, _, _ -> false }
                                }
                                overlays.add(radiusCircle)

                                // 2. Overlay penangkap klik peta (1x tap & long press)
                                val tapOverlay = MapEventsOverlay(object : MapEventsReceiver {
                                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                        gpsStatusNote = null
                                        p?.let { updatePickedPoint(it) }
                                        return true
                                    }

                                    override fun longPressHelper(p: GeoPoint?): Boolean {
                                        gpsStatusNote = null
                                        p?.let { updatePickedPoint(it) }
                                        return true
                                    }
                                })
                                overlays.add(tapOverlay)

                                // 3. Marker pin hijau paling atas (bisa ditahan & geser)
                                val marker = Marker(this).apply {
                                    position = startPoint
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    isDraggable = true
                                    title = "Titik Kejadian"
                                    setOnMarkerDragListener(object : Marker.OnMarkerDragListener {
                                        override fun onMarkerDrag(marker: Marker?) {}
                                        override fun onMarkerDragStart(marker: Marker?) {}
                                        override fun onMarkerDragEnd(marker: Marker?) {
                                            marker?.position?.let { updatePickedPoint(it) }
                                        }
                                    })
                                }
                                overlays.add(marker)

                                markerHolder[0] = marker
                                mapHolder[0] = this
                                onResume()
                            }
                        }
                    )
                }

                Surface(
                    color = Color.White,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isLocatingGps) {
                            Text("Mencari sinyal GPS perangkat...", style = MaterialTheme.typography.labelSmall, color = NavyPolsek)
                        }
                        gpsStatusNote?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = Color(0xFFDC2626))
                        }
                        Text(
                            text = "Koordinat: ${"%.5f".format(pickedLat)}, ${"%.5f".format(pickedLng)} (${"%.2f".format(distanceFromPolsek)} km dari Polsek)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isOutOfJurisdiction) Color(0xFFB45309) else NavyPolsek
                        )
                        if (isOutOfJurisdiction) {
                            Text(
                                text = "Perhatian: Titik di luar radius 7 km (akan ditandai OUT_OF_JURISDICTION).",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB45309)
                            )
                        }
                        Text(
                            text = pickedAddress,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            color = Color(0xFF334155)
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                                Text("Batal")
                            }
                            Button(
                                onClick = { onConfirmLocation(pickedLat, pickedLng, pickedAddress) },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyPolsek),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Gunakan Titik Ini")
                            }
                        }
                    }
                }
            }
        }
    }
}