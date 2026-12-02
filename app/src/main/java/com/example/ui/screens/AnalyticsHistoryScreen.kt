package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EmployeeLog
import com.example.data.model.GuestLog
import com.example.data.model.GuestPurposeCategory
import com.example.data.model.PackageRecord
import com.example.data.model.PackageStatus
import com.example.data.model.PatrolLog
import com.example.data.model.PatrolStatus
import com.example.data.model.StaffRole
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusAlertRed
import com.example.ui.theme.StatusInfoBlue
import com.example.ui.theme.StatusPendingAmber
import com.example.ui.theme.StatusSafeGreen
import com.example.ui.theme.TealSecondary
import com.example.viewmodel.UiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class AnalyticsSection(val label: String) {
    DASHBOARD("Dashboard Analitik"),
    HISTORY("Riwayat Laporan")
}

private enum class ReportPeriod(val label: String, val days: Int) {
    WEEKLY("Mingguan (7 Hari)", 7),
    MONTHLY("Bulanan (30 Hari)", 30)
}

private enum class HistoryCategory(val label: String) {
    ALL("Semua"),
    PATROL("Patroli QR"),
    GUEST("Tamu"),
    PACKAGE("Paket"),
    EMPLOYEE("Karyawan")
}

private data class UnifiedHistoryItem(
    val id: String,
    val category: HistoryCategory,
    val title: String,
    val subtitle: String,
    val badge: String,
    val badgeColor: Color,
    val timestampMillis: Long
)

private data class ChartBucket(
    val label: String,
    val patrolCount: Int,
    val gatehouseCount: Int
)

@Composable
fun AnalyticsHistoryScreen(
    activeRole: StaffRole,
    patrolLogsState: UiState<List<PatrolLog>>,
    packagesState: UiState<List<PackageRecord>>,
    guestLogsState: UiState<List<GuestLog>>,
    employeeLogsState: UiState<List<EmployeeLog>>
) {
    val context = LocalContext.current
    var section by remember { mutableStateOf(AnalyticsSection.DASHBOARD) }
    var period by remember { mutableStateOf(ReportPeriod.WEEKLY) }
    var historyCategory by remember { mutableStateOf(HistoryCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val patrols = (patrolLogsState as? UiState.Success)?.data ?: emptyList()
    val packages = (packagesState as? UiState.Success)?.data ?: emptyList()
    val guests = (guestLogsState as? UiState.Success)?.data ?: emptyList()
    val employees = (employeeLogsState as? UiState.Success)?.data ?: emptyList()

    val cutoffMillis = remember(period) {
        System.currentTimeMillis() - period.days * 86_400_000L
    }

    val periodPatrols = remember(patrols, cutoffMillis) {
        patrols.filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoffMillis }
    }
    val periodPackages = remember(packages, cutoffMillis) {
        packages.filter { (it.createdAt?.toDate()?.time ?: System.currentTimeMillis()) >= cutoffMillis }
    }
    val periodGuests = remember(guests, cutoffMillis) {
        guests.filter { (it.createdAt?.toDate()?.time ?: it.visitDateMillis) >= cutoffMillis }
    }
    val periodEmployees = remember(employees, cutoffMillis) {
        employees.filter { (it.createdAt?.toDate()?.time ?: it.eventTimeMillis) >= cutoffMillis }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header Switcher: Dashboard Analitik vs Riwayat Laporan
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Analitik & Riwayat Laporan",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (activeRole.canAccessFullAnalytics()) {
                                "Akses Penuh: ${activeRole.label}"
                            } else {
                                "Ringkasan Operasional Pos (${activeRole.shortLabel})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val summary = buildString {
                                appendLine("📊 *Rekap Laporan Pos Sekolah (${period.label})*")
                                appendLine("• Patroli QR: ${periodPatrols.size} (Catatan: ${periodPatrols.count { it.statusEnum() == PatrolStatus.ADA_CATATAN }})")
                                appendLine("• Tamu / Visitor: ${periodGuests.size}")
                                appendLine("• Paket: ${periodPackages.size} (Masih di Pos: ${periodPackages.count { it.statusEnum() == PackageStatus.DI_POS_SATPAM }})")
                                appendLine("• Keluar-Masuk Karyawan: ${periodEmployees.size}")
                            }
                            val send = Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, summary)
                                },
                                "Bagikan Rekap Laporan"
                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                            context.startActivity(send)
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.testTag("share_report_summary_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rekap")
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnalyticsSection.entries.forEach { tab ->
                        val active = section == tab
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable { section = tab }
                                .testTag("section_${tab.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = if (tab == AnalyticsSection.DASHBOARD) Icons.Rounded.Analytics else Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        if (section == AnalyticsSection.DASHBOARD) {
            val buckets = remember(period, periodPatrols, periodGuests, periodPackages, periodEmployees) {
                buildChartBuckets(period, periodPatrols, periodGuests, periodPackages, periodEmployees)
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReportPeriod.entries.forEach { p ->
                            FilterChip(
                                selected = period == p,
                                onClick = { period = p },
                                label = { Text(p.label, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.testTag("period_${p.name.lowercase()}")
                            )
                        }
                    }
                }

                // KPI Grid (2x2)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            KpiStatCard(
                                icon = Icons.Rounded.QrCodeScanner,
                                label = "Patroli QR",
                                value = periodPatrols.size,
                                subtext = "${periodPatrols.count { it.statusEnum() == PatrolStatus.ADA_CATATAN }} ada catatan",
                                accent = NavyPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            KpiStatCard(
                                icon = Icons.Rounded.Badge,
                                label = "Tamu",
                                value = periodGuests.size,
                                subtext = "${periodGuests.count { it.importantGuest }} tamu penting",
                                accent = StatusInfoBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            KpiStatCard(
                                icon = Icons.Rounded.Inventory2,
                                label = "Paket",
                                value = periodPackages.size,
                                subtext = "${periodPackages.count { it.statusEnum() == PackageStatus.DI_POS_SATPAM }} di pos satpam",
                                accent = StatusPendingAmber,
                                modifier = Modifier.weight(1f)
                            )
                            KpiStatCard(
                                icon = Icons.Rounded.Person,
                                label = "Karyawan",
                                value = periodEmployees.size,
                                subtext = "Log keluar-masuk",
                                accent = StatusSafeGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Animated Bar Chart
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Grafik Aktivitas ${period.label}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                ChartLegendItem(color = NavyPrimary, label = "Patroli QR")
                                ChartLegendItem(color = TealSecondary, label = "Tamu/Paket/Karyawan")
                            }
                            ActivityBarChart(
                                buckets = buckets,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                            )
                        }
                    }
                }

                // Guest Purpose Breakdown
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Distribusi Tujuan Tamu (${period.label})",
                                style = MaterialTheme.typography.titleMedium
                            )
                            GuestPurposeCategory.entries.forEach { cat ->
                                val count = periodGuests.count { it.categoryEnum() == cat }
                                val ratio = if (periodGuests.isEmpty()) 0f else count.toFloat() / periodGuests.size
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = cat.shortTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.width(120.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(ratio.coerceAtLeast(if (count > 0) 0.08f else 0f))
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(StatusInfoBlue)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val allHistory = remember(patrols, packages, guests, employees) {
                buildList {
                    patrols.forEach { p ->
                        val isSafe = p.statusEnum() == PatrolStatus.AMAN_TERKENDALI
                        add(
                            UnifiedHistoryItem(
                                id = "pat_${p.id}",
                                category = HistoryCategory.PATROL,
                                title = "Patroli: ${p.checkpointName}",
                                subtitle = if (isSafe) "Aman Terkendali oleh ${p.reporterName}" else p.chronology,
                                badge = p.statusEnum().label,
                                badgeColor = if (isSafe) StatusSafeGreen else StatusAlertRed,
                                timestampMillis = p.createdAt?.toDate()?.time ?: 0L
                            )
                        )
                    }
                    guests.forEach { g ->
                        val lvls = if (g.schoolLevels.isNotEmpty()) " (${g.schoolLevels.joinToString(",")})" else ""
                        add(
                            UnifiedHistoryItem(
                                id = "gst_${g.id}",
                                category = HistoryCategory.GUEST,
                                title = "Tamu: ${g.guestName}",
                                subtitle = "${g.originFrom} • ${g.categoryEnum().shortTitle}$lvls — ${g.purposeDetail}",
                                badge = if (g.importantGuest) "Penting" else "Tamu",
                                badgeColor = StatusInfoBlue,
                                timestampMillis = g.createdAt?.toDate()?.time ?: g.visitDateMillis
                            )
                        )
                    }
                    packages.forEach { pkg ->
                        val atPost = pkg.statusEnum() == PackageStatus.DI_POS_SATPAM
                        add(
                            UnifiedHistoryItem(
                                id = "pkg_${pkg.id}",
                                category = HistoryCategory.PACKAGE,
                                title = "Paket: ${pkg.recipientName}",
                                subtitle = "Dari ${pkg.senderFrom}${if (!atPost) " • Diambil ${pkg.pickedUpBy}" else ""}",
                                badge = pkg.statusEnum().label,
                                badgeColor = if (atPost) StatusPendingAmber else StatusSafeGreen,
                                timestampMillis = pkg.createdAt?.toDate()?.time ?: 0L
                            )
                        )
                    }
                    employees.forEach { emp ->
                        add(
                            UnifiedHistoryItem(
                                id = "emp_${emp.id}",
                                category = HistoryCategory.EMPLOYEE,
                                title = "Karyawan: ${emp.employeeName}",
                                subtitle = "${emp.directionEnum().label} pada ${emp.eventTimeText}${if (emp.notes.isNotBlank()) " • ${emp.notes}" else ""}",
                                badge = emp.directionEnum().label,
                                badgeColor = if (emp.directionEnum().name == "MASUK") StatusSafeGreen else StatusPendingAmber,
                                timestampMillis = emp.createdAt?.toDate()?.time ?: emp.eventTimeMillis
                            )
                        )
                    }
                }.sortedByDescending { it.timestampMillis }
            }

            val filteredHistory = remember(allHistory, historyCategory, searchQuery) {
                val q = searchQuery.trim().lowercase()
                allHistory.filter { item ->
                    val catMatch = historyCategory == HistoryCategory.ALL || item.category == historyCategory
                    val qMatch = q.isBlank() ||
                        item.title.lowercase().contains(q) ||
                        item.subtitle.lowercase().contains(q)
                    catMatch && qMatch
                }
            }

            val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")) }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Cari riwayat laporan...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HistoryCategory.entries) { cat ->
                            FilterChip(
                                selected = historyCategory == cat,
                                onClick = { historyCategory = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                }
                if (filteredHistory.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Belum ada riwayat laporan", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Semua aktivitas patroli, tamu, paket & karyawan akan tercatat di sini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredHistory, key = { it.id }) { item ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = item.badgeColor.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = item.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = item.badgeColor,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = dateFmt.format(Date(item.timestampMillis.takeIf { it > 0 } ?: System.currentTimeMillis())),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiStatCard(
    icon: ImageVector,
    label: String,
    value: Int,
    subtext: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.displaySmall,
                color = accent
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ActivityBarChart(
    buckets: List<ChartBucket>,
    modifier: Modifier = Modifier
) {
    val maxVal = remember(buckets) {
        (buckets.maxOfOrNull { maxOf(it.patrolCount, it.gatehouseCount) } ?: 1).coerceAtLeast(1)
    }

    val animatedFractions = buckets.map { bucket ->
        val pFrac by animateFloatAsState(
            targetValue = bucket.patrolCount.toFloat() / maxVal.toFloat(),
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
            label = "pBar"
        )
        val gFrac by animateFloatAsState(
            targetValue = bucket.gatehouseCount.toFloat() / maxVal.toFloat(),
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
            label = "gBar"
        )
        pFrac to gFrac
    }

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val count = buckets.size.coerceAtLeast(1)
            val groupWidth = size.width / count
            val barWidth = (groupWidth * 0.28f).coerceAtMost(28.dp.toPx())
            val gap = 4.dp.toPx()

            // Baseline
            drawLine(
                color = Color.Gray.copy(alpha = 0.25f),
                start = Offset(0f, size.height - 2f),
                end = Offset(size.width, size.height - 2f),
                strokeWidth = 2f
            )

            animatedFractions.forEachIndexed { idx, (pFrac, gFrac) ->
                val centerX = groupWidth * idx + groupWidth / 2f
                val pHeight = (size.height - 8.dp.toPx()) * pFrac
                val gHeight = (size.height - 8.dp.toPx()) * gFrac

                if (pHeight > 0f) {
                    drawRoundRect(
                        color = NavyPrimary,
                        topLeft = Offset(centerX - barWidth - gap / 2f, size.height - pHeight),
                        size = Size(barWidth, pHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
                if (gHeight > 0f) {
                    drawRoundRect(
                        color = TealSecondary,
                        topLeft = Offset(centerX + gap / 2f, size.height - gHeight),
                        size = Size(barWidth, gHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            buckets.forEach { bucket ->
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun buildChartBuckets(
    period: ReportPeriod,
    patrols: List<PatrolLog>,
    guests: List<GuestLog>,
    packages: List<PackageRecord>,
    employees: List<EmployeeLog>
): List<ChartBucket> {
    val now = Calendar.getInstance()
    val dayFmt = SimpleDateFormat("EEE", Locale("id", "ID"))

    return if (period == ReportPeriod.WEEKLY) {
        (6 downTo 0).map { daysAgo ->
            val cal = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            val end = start + 86_400_000L
            val pCount = patrols.count { (it.createdAt?.toDate()?.time ?: 0L) in start until end }
            val gCount = guests.count { (it.createdAt?.toDate()?.time ?: it.visitDateMillis) in start until end } +
                packages.count { (it.createdAt?.toDate()?.time ?: 0L) in start until end } +
                employees.count { (it.createdAt?.toDate()?.time ?: it.eventTimeMillis) in start until end }
            ChartBucket(dayFmt.format(Date(start)), pCount, gCount)
        }
    } else {
        (3 downTo 0).map { weeksAgo ->
            val end = now.timeInMillis - weeksAgo * 7L * 86_400_000L
            val start = end - 7L * 86_400_000L
            val pCount = patrols.count { (it.createdAt?.toDate()?.time ?: 0L) in start until end }
            val gCount = guests.count { (it.createdAt?.toDate()?.time ?: it.visitDateMillis) in start until end } +
                packages.count { (it.createdAt?.toDate()?.time ?: 0L) in start until end } +
                employees.count { (it.createdAt?.toDate()?.time ?: it.eventTimeMillis) in start until end }
            ChartBucket("Mg ${4 - weeksAgo}", pCount, gCount)
        }
    }
}
