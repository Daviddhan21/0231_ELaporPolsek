package com.umy.elaporprambanan.ui.dashboard

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.preference.PreferenceManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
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
import com.umy.elaporprambanan.data.model.ReportDetailDto
import com.umy.elaporprambanan.data.model.ReportDto
import com.umy.elaporprambanan.ui.components.*
import com.umy.elaporprambanan.ui.report.ReportViewModel
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import kotlin.math.*

private fun calculatePolsekDistanceKm(lat: Double, lng: Double): Double {
    val polsekLat = -7.75419
    val polsekLng = 110.50031
    val r = 6371.0
    val dLat = Math.toRadians(lat - polsekLat)
    val dLon = Math.toRadians(lng - polsekLng)
    val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(polsekLat)) * cos(Math.toRadians(lat)) * sin(dLon / 2).pow(2)
    return 2 * r * asin(sqrt(a))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WargaMainScreen(
    userName: String,
    currentUserId: String,
    reportViewModel: ReportViewModel,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val uiState by reportViewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingReport by remember { mutableStateOf<ReportDetailDto?>(null) }
    var onlyMine by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(uiState.successMessage, uiState.errorMessage) {
        if (uiState.successMessage != null || (!showCreateDialog && uiState.errorMessage != null)) {
            delay(4000)
            reportViewModel.clearFeedback()
        }
    }

    LaunchedEffect(selectedTab, onlyMine) {
        when (selectedTab) {
            0 -> reportViewModel.loadActiveMapReports()
            1 -> reportViewModel.loadReports(search = searchQuery, mine = onlyMine)
        }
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
                                text = "E-Lapor Polsek Prambanan",
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Pelapor: $userName",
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
                    IconButton(onClick = {
                        if (selectedTab == 0) reportViewModel.loadActiveMapReports()
                        else reportViewModel.loadReports(search = searchQuery, mine = onlyMine)
                    }) {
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
        },
        floatingActionButton = {
            if (selectedTab != 2) {
                ExtendedFloatingActionButton(
                    onClick = {
                        reportViewModel.clearFeedback()
                        showCreateDialog = true
                    },
                    containerColor = NavyPolsek,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Default.AddAlert, contentDescription = null) },
                    text = { Text("Buat Laporan") }
                )
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Map, contentDescription = "Peta") },
                    label = { Text("Peta Aktif") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.History, contentDescription = "Riwayat") },
                    label = { Text("Riwayat") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Warning, contentDescription = "SOS 110") },
                    label = { Text("SOS 110") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF1F5F9))
                .padding(padding)
        ) {
            uiState.successMessage?.let { msg ->
                Surface(color = Color(0xFFD1FAE5), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = msg,
                        color = Color(0xFF065F46),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            if (!showCreateDialog) {
                uiState.errorMessage?.let { err ->
                    Surface(color = Color(0xFFFEE2E2), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = err,
                            color = Color(0xFF991B1B),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> ActiveMapTab(
                    reports = uiState.activeMapReports,
                    isLoading = uiState.isLoading,
                    onSelectReport = { reportViewModel.loadReportDetail(it.reportId) }
                )
                1 -> HistoryTab(
                    reports = uiState.reports,
                    isLoading = uiState.isLoading,
                    onlyMine = onlyMine,
                    searchQuery = searchQuery,
                    onToggleMine = { onlyMine = it },
                    onSearchChange = {
                        searchQuery = it
                        reportViewModel.loadReports(search = it, mine = onlyMine)
                    },
                    onSelectReport = { reportViewModel.loadReportDetail(it.reportId) }
                )
                2 -> EmergencySosTab()
            }
        }
    }

    // Dialog Detail Laporan + Timeline + Aksi Edit/Hapus (khusus milik sendiri & PENDING)
    uiState.selectedDetail?.let { detail ->
        val isOwnerPending = detail.userId == currentUserId && detail.status == "PENDING"
        ReportDetailDialog(
            detail = detail,
            onDismiss = { reportViewModel.clearSelectedDetail() },
            extraActions = {
                if (isOwnerPending) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { editingReport = detail },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit")
                        }
                        Button(
                            onClick = {
                                reportViewModel.deleteReport(detail.reportId) {
                                    reportViewModel.clearSelectedDetail()
                                    reportViewModel.loadReports(search = searchQuery, mine = onlyMine)
                                    reportViewModel.loadActiveMapReports()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Batalkan")
                        }
                    }
                }
            }
        )
    }

    // Dialog Form Buat Laporan Baru
    if (showCreateDialog) {
        CreateReportDialog(
            isSubmitting = uiState.isSubmitting,
            errorMessage = uiState.errorMessage,
            duplicateMessage = uiState.duplicateMessage,
            duplicateTitle = uiState.duplicateAlert?.title,
            onDismiss = {
                reportViewModel.dismissDuplicateDialog()
                reportViewModel.clearFeedback()
                showCreateDialog = false
            },
            onSubmit = { catId, title, desc, priority, loc, lat, lng, isAnon, force, uri ->
                reportViewModel.submitReport(
                    context = context,
                    categoryId = catId,
                    title = title,
                    description = desc,
                    priorityLevel = priority,
                    incidentLocation = loc,
                    latitude = lat,
                    longitude = lng,
                    isAnonymous = isAnon,
                    forceSubmit = force,
                    imageUri = uri
                ) {
                    showCreateDialog = false
                    reportViewModel.loadActiveMapReports()
                    reportViewModel.loadReports(search = searchQuery, mine = onlyMine)
                }
            }
        )
    }

    // Dialog Edit Laporan (PENDING)
    editingReport?.let { target ->
        EditReportDialog(
            report = target,
            isSubmitting = uiState.isSubmitting,
            onDismiss = { editingReport = null },
            onSave = { catId, title, desc, priority, loc, uri ->
                reportViewModel.updateReport(
                    context = context,
                    reportId = target.reportId,
                    categoryId = catId,
                    title = title,
                    description = desc,
                    priorityLevel = priority,
                    incidentLocation = loc,
                    imageUri = uri
                ) {
                    editingReport = null
                    reportViewModel.loadReportDetail(target.reportId)
                    reportViewModel.loadReports(search = searchQuery, mine = onlyMine)
                }
            }
        )
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun ActiveMapTab(
    reports: List<ReportDto>,
    isLoading: Boolean,
    onSelectReport: (ReportDto) -> Unit
) {
    val context = LocalContext.current
    val polsekPoint = remember { GeoPoint(-7.75419, 110.50031) }
    DisposableEffect(Unit) {
        Configuration.getInstance().load(
            context.applicationContext,
            PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        )
        Configuration.getInstance().userAgentValue = context.packageName
        onDispose { }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = NavyPolsek),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Peta Yurisdiksi Polsek Prambanan", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Pusat: -7.75419, 110.50031 • Radius 7.0 km", color = Color(0xFFCBD5E1), style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = {
                            val gmmUri = Uri.parse("geo:-7.75419,110.50031?q=-7.75419,110.50031(Polsek+Prambanan)")
                            context.startActivity(Intent(Intent.ACTION_VIEW, gmmUri))
                        }) {
                            Text("Buka Maps", color = Color(0xFF93C5FD))
                        }
                    }
                    Spacer(Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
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

                                reports.forEach { report ->
                                    val incidentMarker = Marker(mapView).apply {
                                        position = GeoPoint(report.latitude, report.longitude)
                                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                        title = "[${report.priorityLevel}] ${report.title}"
                                        snippet = report.incidentLocation
                                        setOnMarkerClickListener { marker, _ ->
                                            marker.showInfoWindow()
                                            onSelectReport(report)
                                            true
                                        }
                                    }
                                    mapView.overlays.add(incidentMarker)
                                }

                                mapView.invalidate()
                            }
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Menampilkan ${reports.size} titik insiden aktif • Ketuk pin pada peta untuk detail",
                        color = Color(0xFFE2E8F0),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        if (isLoading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        } else if (reports.isEmpty()) {
            item {
                Text(
                    "Tidak ada insiden aktif (PENDING / IN_PROGRESS) saat ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF64748B)
                )
            }
        } else {
            items(reports, key = { it.reportId }) { report ->
                ReportCard(report = report, onClick = { onSelectReport(report) })
            }
        }
    }
}

@Composable
private fun HistoryTab(
    reports: List<ReportDto>,
    isLoading: Boolean,
    onlyMine: Boolean,
    searchQuery: String,
    onToggleMine: (Boolean) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectReport: (ReportDto) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            label = { Text("Cari judul atau lokasi kejadian...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = onlyMine,
                onClick = { onToggleMine(true) },
                label = { Text("Laporan Saya") }
            )
            FilterChip(
                selected = !onlyMine,
                onClick = { onToggleMine(false) },
                label = { Text("Semua Laporan Publik") }
            )
        }
        Spacer(Modifier.height(10.dp))
        if (isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(reports, key = { it.reportId }) { report ->
                ReportCard(report = report, onClick = { onSelectReport(report) })
            }
        }
    }
}

@Composable
private fun EmergencySosTab() {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Warning,
            contentDescription = null,
            tint = Color(0xFFDC2626),
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Panggilan Darurat Cepat (SOS)",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = NavyPolsek
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Gunakan layanan ini untuk kondisi darurat yang membutuhkan kehadiran cepat personel SPKT Polsek Prambanan.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF475569)
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:110"))
                context.startActivity(intent)
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Icon(Icons.Default.Call, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("HUBUNGI CALL CENTER POLRI 110", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:0274496110"))
                context.startActivity(intent)
            },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Default.LocalPolice, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("SPKT Polsek Prambanan (0274) 496110")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateReportDialog(
    isSubmitting: Boolean,
    errorMessage: String?,
    duplicateMessage: String?,
    duplicateTitle: String?,
    onDismiss: () -> Unit,
    onSubmit: (Int, String, String, String, String, Double, Double, Boolean, Boolean, Uri?) -> Unit
) {
    val categoryOptions = remember {
        if (DefaultCategories.any { it.id == 6 || it.name.equals("Lainnya", ignoreCase = true) }) {
            DefaultCategories
        } else {
            DefaultCategories + CategoryOption(id = 6, name = "Lainnya")
        }
    }

    var selectedCat by remember { mutableStateOf(categoryOptions.first()) }
    var catExpanded by remember { mutableStateOf(false) }
    var customCategory by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("HIGH") }

    var currentLat by remember { mutableDoubleStateOf(-7.75419) }
    var currentLng by remember { mutableDoubleStateOf(110.50031) }
    var locationLabel by remember { mutableStateOf("Mapolsek Prambanan (Default)") }
    var locationText by remember { mutableStateOf("Mapolsek Prambanan, Tlogo, Kec. Prambanan, Kabupaten Klaten") }
    var showMapPicker by remember { mutableStateOf(false) }

    var isAnonymous by remember { mutableStateOf(false) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }

    val isOtherCategory = selectedCat.id == 6 || selectedCat.name.equals("Lainnya", ignoreCase = true)
    val distanceFromPolsekKm = remember(currentLat, currentLng) {
        calculatePolsekDistanceKm(currentLat, currentLng)
    }
    val isOutOfJurisdiction = distanceFromPolsekKm > 7.0

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        imageUri = uri
    }

    if (showMapPicker) {
        MapLocationPickerDialog(
            initialLat = currentLat,
            initialLng = currentLng,
            initialAddress = locationText,
            onDismiss = { showMapPicker = false },
            onConfirmLocation = { lat, lng, resolvedAddress ->
                currentLat = lat
                currentLng = lng
                locationLabel = "Pin Peta (${"%.5f".format(lat)}, ${"%.5f".format(lng)})"
                locationText = resolvedAddress
                showMapPicker = false
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Laporan Kejadian", fontWeight = FontWeight.Bold, color = NavyPolsek) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val activeError = localError ?: errorMessage
                if (!activeError.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeError,
                            color = Color(0xFF991B1B),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (duplicateMessage != null) {
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7))) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Peringatan Duplikat Spasial (< 150m)", fontWeight = FontWeight.Bold, color = Color(0xFF92400E))
                            Text(duplicateMessage, style = MaterialTheme.typography.bodySmall)
                            duplicateTitle?.let {
                                Text("Laporan eksisting: \"$it\"", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    val formattedTitle = if (isOtherCategory && customCategory.isNotBlank()) {
                                        "[${customCategory.trim()}] ${title.trim()}"
                                    } else {
                                        title.trim()
                                    }
                                    onSubmit(
                                        selectedCat.id, formattedTitle, description, priority, locationText,
                                        currentLat, currentLng, isAnonymous, true, imageUri
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706))
                            ) {
                                Text("Tetap Kirim Laporan (Force Submit)")
                            }
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                    OutlinedTextField(
                        value = selectedCat.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori Insiden") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categoryOptions.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCat = cat
                                    catExpanded = false
                                    localError = null
                                }
                            )
                        }
                    }
                }

                if (isOtherCategory) {
                    OutlinedTextField(
                        value = customCategory,
                        onValueChange = {
                            customCategory = it
                            if (localError != null) localError = null
                        },
                        label = { Text("Sebutkan Kategori Kejadian") },
                        placeholder = { Text("Contoh: Penipuan Online / Kebakaran Lahan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (localError != null) localError = null
                    },
                    label = { Text("Judul Laporan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it
                        if (localError != null) localError = null
                    },
                    label = { Text("Kronologi Lengkap") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Tingkat Prioritas:", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LOW", "MEDIUM", "HIGH", "CRITICAL").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showMapPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NavyPolsek)
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFFDC2626))
                    Spacer(Modifier.width(6.dp))
                    Text("Pilih Titik Lokasi di Peta")
                }
                Text(
                    text = "Titik terpilih: $locationLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF475569)
                )
                Surface(
                    color = if (isOutOfJurisdiction) Color(0xFFFEF3C7) else Color(0xFFECFDF5),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isOutOfJurisdiction) {
                            "Jarak: ${"%.2f".format(distanceFromPolsekKm)} km • Luar Yurisdiksi (> 7 km)"
                        } else {
                            "Jarak: ${"%.2f".format(distanceFromPolsekKm)} km • Dalam Yurisdiksi Polsek Prambanan"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isOutOfJurisdiction) Color(0xFFB45309) else Color(0xFF065F46),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }

                OutlinedTextField(
                    value = locationText,
                    onValueChange = { locationText = it },
                    label = { Text("Detail Alamat / Patokan TKP") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { imagePicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Image, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (imageUri != null) "Foto Bukti Terpilih ✓" else "Lampirkan Foto Bukti (Opsional)")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Samarkan Identitas (Anonim)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isAnonymous, onCheckedChange = { isAnonymous = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (isOtherCategory && customCategory.isBlank()) {
                        localError = "Silakan isi kategori kejadian secara manual."
                        return@Button
                    }
                    if (title.isBlank() || description.isBlank()) {
                        localError = "Judul laporan dan kronologi wajib diisi."
                        return@Button
                    }
                    localError = null
                    val formattedTitle = if (isOtherCategory) {
                        "[${customCategory.trim()}] ${title.trim()}"
                    } else {
                        title.trim()
                    }
                    onSubmit(
                        selectedCat.id, formattedTitle, description, priority, locationText,
                        currentLat, currentLng, isAnonymous, false, imageUri
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPolsek)
            ) {
                Text(if (isSubmitting) "Mengirim..." else "Kirim Laporan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditReportDialog(
    report: ReportDetailDto,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int, String, String, String, String, Uri?) -> Unit
) {
    val categoryOptions = remember {
        if (DefaultCategories.any { it.id == 6 || it.name.equals("Lainnya", ignoreCase = true) }) {
            DefaultCategories
        } else {
            DefaultCategories + CategoryOption(id = 6, name = "Lainnya")
        }
    }

    var selectedCat by remember(report.reportId) {
        mutableStateOf(categoryOptions.find { it.id == report.categoryId } ?: categoryOptions.first())
    }
    var catExpanded by remember { mutableStateOf(false) }
    var customCategory by remember(report.reportId) { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    var title by remember(report.reportId) { mutableStateOf(report.title) }
    var description by remember(report.reportId) { mutableStateOf(report.description) }
    var priority by remember(report.reportId) { mutableStateOf(report.priorityLevel) }
    var locationText by remember(report.reportId) { mutableStateOf(report.incidentLocation) }
    var imageUri by remember(report.reportId) { mutableStateOf<Uri?>(null) }

    val isOtherCategory = selectedCat.id == 6 || selectedCat.name.equals("Lainnya", ignoreCase = true)

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        imageUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Laporan (Status PENDING)", fontWeight = FontWeight.Bold, color = NavyPolsek) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!localError.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = localError!!,
                            color = Color(0xFF991B1B),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                    OutlinedTextField(
                        value = selectedCat.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kategori Insiden") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categoryOptions.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCat = cat
                                    catExpanded = false
                                    localError = null
                                }
                            )
                        }
                    }
                }

                if (isOtherCategory) {
                    OutlinedTextField(
                        value = customCategory,
                        onValueChange = {
                            customCategory = it
                            if (localError != null) localError = null
                        },
                        label = { Text("Kategori Manual (Opsional jika sudah di judul)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (localError != null) localError = null
                    },
                    label = { Text("Judul") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it
                        if (localError != null) localError = null
                    },
                    label = { Text("Kronologi") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = locationText,
                    onValueChange = { locationText = it },
                    label = { Text("Lokasi") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LOW", "MEDIUM", "HIGH", "CRITICAL").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p, style = MaterialTheme.typography.labelSmall) })
                    }
                }
                OutlinedButton(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (imageUri != null) "Foto Baru Terpilih ✓" else "Ganti Foto Bukti (Opsional)")
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                onClick = {
                    if (title.isBlank() || description.isBlank()) {
                        localError = "Judul laporan dan kronologi wajib diisi."
                        return@Button
                    }
                    localError = null
                    val finalTitle = if (isOtherCategory && customCategory.isNotBlank() && !title.trim().startsWith("[")) {
                        "[${customCategory.trim()}] ${title.trim()}"
                    } else {
                        title.trim()
                    }
                    onSave(selectedCat.id, finalTitle, description.trim(), priority, locationText.trim(), imageUri)
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyPolsek)
            ) {
                Text(if (isSubmitting) "Menyimpan..." else "Simpan Perubahan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}