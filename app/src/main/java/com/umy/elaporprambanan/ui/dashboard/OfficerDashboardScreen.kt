package com.umy.elaporprambanan.ui.dashboard

import android.annotation.SuppressLint
import android.net.Uri
import android.preference.PreferenceManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.umy.elaporprambanan.R
import com.umy.elaporprambanan.ui.components.NavyPolsek
import com.umy.elaporprambanan.ui.components.ReportCard
import com.umy.elaporprambanan.ui.components.ReportDetailDialog
import com.umy.elaporprambanan.ui.report.ReportViewModel
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon

@SuppressLint("ClickableViewAccessibility")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfficerDashboardScreen(
    officerName: String,
    reportViewModel: ReportViewModel,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val uiState by reportViewModel.uiState.collectAsState()
    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    var activeReportIdForDetail by remember { mutableStateOf<String?>(null) }
    val polsekPoint = remember { GeoPoint(-7.75419, 110.50031) }

    DisposableEffect(Unit) {
        Configuration.getInstance().load(
            context.applicationContext,
            PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        )
        Configuration.getInstance().userAgentValue = context.packageName
        onDispose { }
    }

    LaunchedEffect(uiState.successMessage, uiState.errorMessage) {
        if (uiState.successMessage != null || (activeReportIdForDetail == null && uiState.errorMessage != null)) {
            delay(4000)
            reportViewModel.clearFeedback()
        }
    }

    LaunchedEffect(selectedStatusFilter) {
        reportViewModel.loadReports(status = selectedStatusFilter)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_tribrata),
                            contentDescription = "Logo Tribrata Polri",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(26.dp)
                        )
                        Image(
                            painter = painterResource(id = R.drawable.polda_jawa_tengah),
                            contentDescription = "Logo Polda Jawa Tengah",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "Dashboard SPKT / Officer",
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Personel: $officerName",
                                color = Color(0xFFCBD5E1),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = NavyPolsek),
                actions = {
                    IconButton(onClick = { reportViewModel.loadReports(status = selectedStatusFilter) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                    IconButton(onClick = {
                        reportViewModel.clearFeedback()
                        reportViewModel.clearSelectedDetail()
                        onLogout()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF1F5F9))
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            uiState.successMessage?.let { msg ->
                item {
                    Surface(color = Color(0xFFD1FAE5), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(msg, color = Color(0xFF065F46), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                    }
                }
            }
            if (activeReportIdForDetail == null) {
                uiState.errorMessage?.let { err ->
                    item {
                        Surface(color = Color(0xFFFEE2E2), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(err, color = Color(0xFF991B1B), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                }
            }

            // Peta Monitoring Sebaran TKP Polsek Prambanan
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = NavyPolsek),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Peta Sebaran TKP Wilayah Prambanan", color = Color.White, fontWeight = FontWeight.Bold)
                        Text(
                            "Ketuk pin kejadian pada peta untuk melihat detail & tindak lanjut",
                            color = Color(0xFFCBD5E1),
                            style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    MapView(ctx).apply {
                                        setTileSource(TileSourceFactory.MAPNIK)
                                        setMultiTouchControls(true)
                                        controller.setZoom(13.5)
                                        controller.setCenter(polsekPoint)
                                        setOnTouchListener { v, _ ->
                                            v.parent?.requestDisallowInterceptTouchEvent(true)
                                            false
                                        }
                                        onResume()
                                    }
                                },
                                update = { mapView ->
                                    mapView.overlays.clear()

                                    val circlePoints = Polygon.pointsAsCircle(polsekPoint, 7000.0)
                                    val radiusCircle = Polygon().apply {
                                        points = circlePoints
                                        fillPaint.color = android.graphics.Color.argb(25, 59, 130, 246)
                                        outlinePaint.color = android.graphics.Color.rgb(27, 54, 93)
                                        outlinePaint.strokeWidth = 3f
                                    }
                                    mapView.overlays.add(radiusCircle)

                                    val polsekMarker = Marker(mapView).apply {
                                        position = polsekPoint
                                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                        title = "Mapolsek Prambanan (Pusat SPKT)"
                                    }
                                    mapView.overlays.add(polsekMarker)

                                    uiState.reports.forEach { report ->
                                        val incidentMarker = Marker(mapView).apply {
                                            position = GeoPoint(report.latitude, report.longitude)
                                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                            title = "[${report.status}] ${report.title}"
                                            snippet = "Pelapor: ${report.reporterName ?: "-"}"
                                            setOnMarkerClickListener { marker, _ ->
                                                marker.showInfoWindow()
                                                activeReportIdForDetail = report.reportId
                                                reportViewModel.loadReportDetail(report.reportId)
                                                true
                                            }
                                        }
                                        mapView.overlays.add(incidentMarker)
                                    }

                                    mapView.invalidate()
                                }
                            )
                        }
                    }
                }
            }

            // Header & Filter Antrean Prioritas
            item {
                Column {
                    Text(
                        text = "Antrean Prioritas Aduan (${uiState.reports.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyPolsek
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val filters = listOf("ALL", "PENDING", "IN_PROGRESS", "SOLVED", "TRANSFERRED", "REJECTED")
                        items(filters) { status ->
                            FilterChip(
                                selected = selectedStatusFilter == status,
                                onClick = { selectedStatusFilter = status },
                                label = {
                                    Text(
                                        text = status,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                    }
                    if (uiState.isLoading) {
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Daftar Kartu Laporan
            items(uiState.reports, key = { it.reportId }) { report ->
                ReportCard(
                    report = report,
                    onClick = {
                        activeReportIdForDetail = report.reportId
                        reportViewModel.loadReportDetail(report.reportId)
                    }
                )
            }
        }
    }

    // Dialog Detail Laporan + Form Tindak Lanjut Petugas & Upload Foto TKP
    val detail = uiState.selectedDetail
    if (activeReportIdForDetail != null && detail != null) {
        var nextStatus by remember(detail.reportId) {
            mutableStateOf(if (detail.status == "PENDING") "IN_PROGRESS" else "SOLVED")
        }
        var actionNotes by remember(detail.reportId) { mutableStateOf("") }
        var proofUri by remember(detail.reportId) { mutableStateOf<Uri?>(null) }
        var localValidationError by remember(detail.reportId) { mutableStateOf<String?>(null) }

        val proofPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            proofUri = uri
        }

        ReportDetailDialog(
            detail = detail,
            onDismiss = {
                activeReportIdForDetail = null
                localValidationError = null
                reportViewModel.clearSelectedDetail()
            },
            extraActions = {
                HorizontalDivider()
                Text(
                    "Form Tindak Lanjut & Dokumentasi TKP",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                    color = NavyPolsek
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("IN_PROGRESS", "SOLVED", "TRANSFERRED", "REJECTED")) { st ->
                        FilterChip(
                            selected = nextStatus == st,
                            onClick = { nextStatus = st },
                            label = {
                                Text(
                                    text = st,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = actionNotes,
                    onValueChange = {
                        actionNotes = it
                        if (localValidationError != null) localValidationError = null
                    },
                    label = { Text("Catatan Kronologi Tindakan Petugas") },
                    isError = localValidationError != null,
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                val dialogError = localValidationError ?: uiState.errorMessage
                if (!dialogError.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = dialogError,
                            color = Color(0xFF991B1B),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { proofPicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (proofUri != null) "Foto TKP Terpilih ✓" else "Unggah Foto Bukti TKP")
                }
                Button(
                    enabled = !uiState.isSubmitting,
                    onClick = {
                        if (actionNotes.isBlank()) {
                            localValidationError = "Catatan tindakan petugas wajib diisi."
                            return@Button
                        }
                        localValidationError = null
                        reportViewModel.respondToReport(
                            context = context,
                            reportId = detail.reportId,
                            status = nextStatus,
                            notes = actionNotes,
                            proofImageUri = proofUri
                        ) {
                            actionNotes = ""
                            proofUri = null
                            activeReportIdForDetail = null
                            reportViewModel.clearSelectedDetail()
                            reportViewModel.loadReports(status = selectedStatusFilter)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPolsek),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (uiState.isSubmitting) "Menyimpan..." else "Kirim Tindak Lanjut")
                }
            }
        )
    }
}