package com.umy.elaporprambanan.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.umy.elaporprambanan.data.local.SessionDataStore
import com.umy.elaporprambanan.data.model.ReportDetailDto
import com.umy.elaporprambanan.data.model.ReportDto

val NavyPolsek = Color(0xFF1B365D)

data class CategoryOption(val id: Int, val name: String)

val DefaultCategories = listOf(
    CategoryOption(1, "Kriminalitas & Pencurian"),
    CategoryOption(2, "Kecelakaan Lalu Lintas"),
    CategoryOption(3, "Gangguan Kamtibmas / Tawuran"),
    CategoryOption(4, "Bencana Alam / Pohon Tumbang"),
    CategoryOption(5, "Kehilangan Barang / Orang"),
    CategoryOption(6, "Lainnya")
)

private fun resolveImageUrl(serverHost: String, relativePath: String?): String? {
    if (relativePath.isNullOrBlank()) return null
    if (relativePath.startsWith("http")) return relativePath
    val cleanHost = serverHost.removeSuffix("/api/").removeSuffix("/")
    val cleanPath = if (relativePath.startsWith("/")) relativePath else "/$relativePath"
    return "$cleanHost$cleanPath"
}

@Composable
fun StatusBadge(status: String) {
    val (bg, fg, label) = when (status.uppercase()) {
        "PENDING" -> Triple(Color(0xFFFEF3C7), Color(0xFF92400E), "MENUNGGU")
        "IN_PROGRESS" -> Triple(Color(0xFFDBEAFE), Color(0xFF1E40AF), "DITINDAKLANJUTI")
        "RESOLVED", "SOLVED" -> Triple(Color(0xFFD1FAE5), Color(0xFF065F46), "SELESAI")
        "TRANSFERRED" -> Triple(Color(0xFFF3E8FF), Color(0xFF6B21A8), "DILIMPAHKAN")
        "REJECTED" -> Triple(Color(0xFFFEE2E2), Color(0xFF991B1B), "DITOLAK")
        else -> Triple(Color(0xFFE2E8F0), Color(0xFF334155), status)
    }
    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PriorityBadge(priority: String) {
    val (bg, fg) = when (priority.uppercase()) {
        "CRITICAL" -> Color(0xFFFEE2E2) to Color(0xFF991B1B)
        "HIGH" -> Color(0xFFFFEDD5) to Color(0xFF9A3412)
        "MEDIUM" -> Color(0xFFE0F2FE) to Color(0xFF075985)
        else -> Color(0xFFF1F5F9) to Color(0xFF475569)
    }
    Surface(color = bg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = priority.uppercase(),
            color = fg,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ReportCard(
    report: ReportDto,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(report.status)
                PriorityBadge(report.priorityLevel)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = report.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NavyPolsek
            )
            Text(
                text = report.categoryName,
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF475569)
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = report.incidentLocation,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF334155),
                    maxLines = 1
                )
            }
            if (report.outOfJurisdiction) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "OUT_OF_JURISDICTION (Luar Radius Polsek Prambanan)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB45309),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Pelapor: ${report.reporterName ?: "-"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B)
                )
                Text(
                    text = report.createdAt.take(16).replace("T", " "),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF64748B)
                )
            }
        }
    }
}

@Composable
fun ReportDetailDialog(
    detail: ReportDetailDto,
    onDismiss: () -> Unit,
    extraActions: @Composable ColumnScope.() -> Unit = {}
) {
    val context = LocalContext.current
    var baseUrl by remember { mutableStateOf("http://10.0.2.2:3000/api/") }

    LaunchedEffect(Unit) {
        baseUrl = SessionDataStore(context).getBaseUrl()
    }

    val fullEvidenceUrl = remember(baseUrl, detail.imageUrl) {
        resolveImageUrl(baseUrl, detail.imageUrl)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(detail.title, fontWeight = FontWeight.Bold, color = NavyPolsek)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusBadge(detail.status)
                    PriorityBadge(detail.priorityLevel)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 450.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Kategori: ${detail.categoryName}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Text("Pelapor: ${detail.reporterName ?: "-"}${detail.reporterNik?.let { " (NIK: $it)" } ?: ""}", style = MaterialTheme.typography.bodySmall)
                Text("Lokasi: ${detail.incidentLocation}", style = MaterialTheme.typography.bodySmall)
                Text("Koordinat: ${detail.latitude}, ${detail.longitude}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))

                OutlinedButton(
                    onClick = {
                        val encodedLabel = Uri.encode(detail.title)
                        val mapsUri = Uri.parse("geo:${detail.latitude},${detail.longitude}?q=${detail.latitude},${detail.longitude}($encodedLabel)")
                        context.startActivity(Intent(Intent.ACTION_VIEW, mapsUri))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NavyPolsek)
                ) {
                    Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buka Rute TKP di Google Maps", style = MaterialTheme.typography.labelMedium)
                }

                if (detail.outOfJurisdiction) {
                    Text(
                        "Status Wilayah: OUT_OF_JURISDICTION (Di luar radius 7 km Polsek Prambanan)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB45309),
                        fontWeight = FontWeight.Bold
                    )
                }
                HorizontalDivider()
                Text("Kronologi Kejadian:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                Text(detail.description, style = MaterialTheme.typography.bodyMedium)

                if (fullEvidenceUrl != null) {
                    Text("Foto Bukti Pelapor:", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
                    AsyncImage(
                        model = fullEvidenceUrl,
                        contentDescription = "Foto Bukti Laporan",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFE2E8F0))
                    )
                }

                HorizontalDivider()
                Text("Timeline Audit Trail Petugas (${detail.timeline.size}):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                if (detail.timeline.isEmpty()) {
                    Text("Belum ada tindak lanjut dari personel Polsek Prambanan.", style = MaterialTheme.typography.bodySmall, color = Color(0xFF64748B))
                } else {
                    detail.timeline.forEach { item ->
                        val fullProofUrl = resolveImageUrl(baseUrl, item.proofImageUrl)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${item.officerName ?: "Petugas"} (NRP: ${item.badgeNumber ?: "-"})",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NavyPolsek
                                )
                                item.statusAfter?.let {
                                    Text("Status -> $it", style = MaterialTheme.typography.labelSmall, color = Color(0xFF065F46))
                                }
                                Text(item.notes ?: "-", style = MaterialTheme.typography.bodySmall)
                                if (fullProofUrl != null) {
                                    AsyncImage(
                                        model = fullProofUrl,
                                        contentDescription = "Foto Dokumentasi TKP",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFE2E8F0))
                                    )
                                }
                                Text(item.createdAt.take(16).replace("T", " "), style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
                            }
                        }
                    }
                }
                extraActions()
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tutup")
            }
        }
    )
}