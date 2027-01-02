package com.gacaion.vlauncher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gacaion.vlauncher.CockpitController
import com.gacaion.vlauncher.model.*
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

@Composable
fun CockpitDialogsHost(controller: CockpitController) {
    val activeDialog by controller.activeDialog.collectAsState()
    val appActionTarget by controller.appActionTarget.collectAsState()

    when (activeDialog) {
        ActiveDialog.APP_DRAWER -> AppDrawerDialog(controller)
        ActiveDialog.QUICK_APP_PICKER -> QuickAppPickerDialog(controller)
        ActiveDialog.SPLIT_MANAGER -> SplitPresetManagerDialog(controller)
        ActiveDialog.TRIP_HISTORY -> TripHistoryDialog(controller)
        ActiveDialog.NETWORK_SWITCHER -> NetworkSwitcherDialog(controller)
        ActiveDialog.GAC_LOGIN -> GacSnapCaptchaLoginDialog(controller)
        ActiveDialog.SETUP_WIZARD -> SetupWizardDialog(controller)
        ActiveDialog.GIT_UPDATER -> GitUpdaterDialog(controller)
        ActiveDialog.SYSTEM_TOOLS -> SystemToolsDialog(controller)
        ActiveDialog.SELF_SPLIT_PICKER -> SelfSplitPartnerDialog(controller)
        ActiveDialog.TARIFF_SETTINGS -> TariffSettingsDialog(controller)
        ActiveDialog.VEHICLE_PERSONALIZE -> VehiclePersonalizeDialog(controller)
        ActiveDialog.SETTINGS_HUB -> SettingsHubDialog(controller)
        ActiveDialog.CHARGING_PLANNER -> ChargingPlannerDialog(controller)
        ActiveDialog.FEEDBACK_REPORT -> FeedbackReportDialog(controller)
        ActiveDialog.NONE -> Unit
    }

    if (appActionTarget != null) {
        val target = appActionTarget!!
        AppActionDialog(
            app = target,
            onDismiss = { controller.setAppActionTarget(null) },
            onOpen = {
                controller.launchApp(target.packageName)
                controller.setAppActionTarget(null)
                controller.closeDialogs()
            },
            onAddToQuick = {
                controller.assignQuickAppToSlot(target.packageName)
                controller.setAppActionTarget(null)
            },
            onRestart = {
                controller.restartApp(target.packageName)
                controller.setAppActionTarget(null)
            },
            onForceStop = {
                controller.openForceStopAppInfo(target.packageName)
                controller.setAppActionTarget(null)
            },
            onUninstall = {
                controller.uninstallApp(target.packageName)
                controller.setAppActionTarget(null)
            }
        )
    }
}

@Composable
private fun CockpitDialogShell(
    title: String,
    subtitle: String? = null,
    widthFraction: Float = 0.84f,
    maxHeightDp: Int = 620,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalCockpitPalette.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val effectiveWidthFraction = if (maxWidth < 760.dp) maxOf(widthFraction, 0.95f) else widthFraction
            Surface(
                modifier = Modifier
                    .fillMaxWidth(effectiveWidthFraction)
                    .heightIn(max = maxHeightDp.dp),
                shape = RoundedCornerShape(22.dp),
                color = p.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            if (!subtitle.isNullOrBlank()) {
                                Text(subtitle, fontSize = 11.5.sp, color = p.textSecondary)
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(p.surfaceHigh)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "ปิด", tint = p.textPrimary)
                        }
                    }
                    content()
                }
            }
        }
    }
}

// ==================== 1. APP DRAWER (Long-press -> Add to Quick Apps / Uninstall) ====================
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppDrawerDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val apps by controller.installedApps.collectAsState()
    var search by remember { mutableStateOf("") }
    val filtered = remember(apps, search) {
        if (search.isBlank()) apps
        else apps.filter {
            it.label.contains(search, true) || it.packageName.contains(search, true)
        }
    }

    CockpitDialogShell(
        title = "แอปทั้งหมดบนกล่อง AI Box (${filtered.size})",
        subtitle = "แตะเพื่อเปิดแอป • กดค้างที่ไอคอนเพื่อเพิ่มในแอปด่วนหรือถอนการติดตั้ง",
        widthFraction = 0.86f,
        onDismiss = controller::closeDialogs
    ) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("ค้นหาแอป...") },
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            modifier = Modifier.fillMaxWidth()
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 108.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.surfaceHigh)
                        .combinedClickable(
                            onClick = {
                                controller.launchApp(app.packageName)
                                controller.closeDialogs()
                            },
                            onLongClick = { controller.setAppActionTarget(app) }
                        )
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (app.icon != null) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Icon(Icons.Rounded.Apps, null, tint = p.primary, modifier = Modifier.size(44.dp))
                    }
                    Text(
                        app.label,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = p.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AppActionDialog(
    app: InstalledAppInfo,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onAddToQuick: () -> Unit,
    onRestart: () -> Unit,
    onForceStop: () -> Unit,
    onUninstall: () -> Unit
) {
    val p = LocalCockpitPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = p.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
        ) {
            Column(
                modifier = Modifier.padding(18.dp).widthIn(min = 340.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (app.icon != null) {
                        Image(app.icon, app.label, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
                    }
                    Column {
                        Text(app.label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    }
                }
                Button(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                    Text("▶ เปิดใช้งานแอป")
                }
                FilledTonalButton(onClick = onAddToQuick, modifier = Modifier.fillMaxWidth()) {
                    Text("＋ เพิ่มในแถบแอปด่วน")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRestart, modifier = Modifier.weight(1f)) {
                        Text("🔄 รีสตาร์ท", maxLines = 1, softWrap = false)
                    }
                    OutlinedButton(onClick = onForceStop, modifier = Modifier.weight(1f)) {
                        Text("⛔ บังคับหยุด", maxLines = 1, softWrap = false)
                    }
                }
                OutlinedButton(
                    onClick = onUninstall,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = p.error)
                ) {
                    Text("🗑 ถอนการติดตั้ง")
                }
            }
        }
    }
}

// ==================== 2. QUICK APP PICKER ====================
@Composable
private fun QuickAppPickerDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val apps by controller.installedApps.collectAsState()
    val slotIdx by controller.pickingQuickSlotIndex.collectAsState()
    var search by remember { mutableStateOf("") }
    val filtered = remember(apps, search) {
        if (search.isBlank()) apps
        else apps.filter { it.label.contains(search, true) || it.packageName.contains(search, true) }
    }

    CockpitDialogShell(
        title = "เลือกแอปสำหรับช่องด่วน #${(slotIdx ?: 0) + 1}",
        subtitle = "แตะแอปเพื่อวางลงช่อง + และบันทึกถาวร",
        widthFraction = 0.80f,
        onDismiss = controller::closeDialogs
    ) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("ค้นหาแอป...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 110.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.surfaceHigh)
                        .clickable { controller.assignQuickAppToSlot(app.packageName, slotIdx) }
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (app.icon != null) {
                        Image(app.icon, app.label, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)))
                    }
                    Text(app.label, fontSize = 11.sp, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ==================== 3. SPLIT-SCREEN PRESET MANAGER ====================
@Composable
private fun SplitPresetManagerDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val presets by controller.splitPresets.collectAsState()
    val apps by controller.splitSelectableApps.collectAsState()

    var editingId by remember { mutableStateOf(presets.firstOrNull()?.id ?: "new_${System.currentTimeMillis()}") }
    var label by remember { mutableStateOf(presets.firstOrNull()?.label ?: "") }
    var leftPkg by remember { mutableStateOf(presets.firstOrNull()?.leftPkg ?: "com.google.android.apps.maps") }
    var rightPkg by remember { mutableStateOf(presets.firstOrNull()?.rightPkg ?: "com.spotify.music") }
    var leftPct by remember { mutableStateOf(presets.firstOrNull()?.leftPercent ?: 50) }

    CockpitDialogShell(
        title = "จัดการ Split-Screen Presets",
        subtitle = "เลือกจับคู่ 2 แอป สลับซ้าย-ขวา และกำหนดสัดส่วน 50/50, 60/40 หรือ 40/60",
        widthFraction = 0.86f,
        onDismiss = controller::closeDialogs
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Saved presets list
            Column(
                modifier = Modifier.weight(0.45f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("รายการบันทึก (${presets.size})", fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = {
                            editingId = "preset_${System.currentTimeMillis()}"
                            label = ""
                            leftPct = 50
                        }) { Text("+ ใหม่") }
                        TextButton(onClick = { controller.resetSplitPresets() }) { Text("คืนค่าเริ่มต้น") }
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presets, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (item.id == editingId) p.primaryContainer else p.surfaceHigh)
                                .clickable {
                                    editingId = item.id
                                    label = item.label
                                    leftPkg = item.leftPkg
                                    rightPkg = item.rightPkg
                                    leftPct = item.leftPercent
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                                Text("${item.leftName} + ${item.rightName} • ${item.ratioLabel}", fontSize = 10.sp, color = p.textSecondary)
                            }
                            IconButton(onClick = { controller.deleteSplitPreset(item.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Delete, null, tint = p.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Editor form
            Column(
                modifier = Modifier
                    .weight(0.55f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("ชื่อปุ่ม Preset") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                AppDropdownPicker("แอปฝั่งซ้าย", leftPkg, apps) { leftPkg = it }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    FilledTonalButton(onClick = {
                        val tmp = leftPkg
                        leftPkg = rightPkg
                        rightPkg = tmp
                        leftPct = 100 - leftPct
                    }) {
                        Icon(Icons.Rounded.SwapHoriz, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("สลับซ้าย ↔ ขวา")
                    }
                }
                AppDropdownPicker("แอปฝั่งขวา (ใกล้มือคนขับ RHD)", rightPkg, apps) { rightPkg = it }

                Text("สัดส่วนหน้าจอ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(40, 50, 60).forEach { pct ->
                        FilterChip(
                            selected = leftPct == pct,
                            onClick = { leftPct = pct },
                            label = { Text("$pct/${100 - pct}") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (leftPkg == rightPkg) {
                                controller.showToast("กรุณาเลือกแอปฝั่งซ้ายและขวาให้ต่างกัน")
                                return@Button
                            }
                            val lName = apps.firstOrNull { it.packageName == leftPkg }?.label ?: leftPkg.substringAfterLast('.')
                            val rName = apps.firstOrNull { it.packageName == rightPkg }?.label ?: rightPkg.substringAfterLast('.')
                            val item = SplitPresetItem(
                                id = editingId,
                                label = label.trim().ifEmpty { "$lName + $rName" },
                                leftPkg = leftPkg,
                                rightPkg = rightPkg,
                                leftName = lName,
                                rightName = rName,
                                leftPercent = leftPct
                            )
                            controller.upsertSplitPreset(item)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("💾 บันทึก Preset") }
                }
            }
        }
    }
}

@Composable
private fun AppDropdownPicker(
    label: String,
    selectedPkg: String,
    apps: List<InstalledAppInfo>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = apps.firstOrNull { it.packageName == selectedPkg }?.label ?: selectedPkg
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, null) },
            modifier = Modifier.fillMaxWidth().clickable { expanded = true }
        )
        Box(modifier = Modifier.matchParentSize().clickable { expanded = true })
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            apps.forEach { app ->
                DropdownMenuItem(
                    text = { Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        onSelect(app.packageName)
                        expanded = false
                    }
                )
            }
        }
    }
}

// ==================== 3B. ONE-TAP SELF SPLIT-SCREEN PARTNER PICKER ====================
@Composable
private fun SelfSplitPartnerDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val selfSplit by controller.selfSplit.collectAsState()
    val installedApps by controller.installedApps.collectAsState()
    val quickSlots by controller.quickAppSlots.collectAsState()
    val recentPkgs by controller.recentPackages.collectAsState()
    val wizardSteps by controller.wizardSteps.collectAsState()
    val hostActivity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity

    var showAllApps by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    val appsByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val recommended = remember(installedApps, quickSlots, recentPkgs) {
        val priority = listOf(
            "com.google.android.apps.maps",
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.google.android.youtube"
        )
        val orderedPkgs = (priority + quickSlots.filter { it.isNotBlank() } + recentPkgs)
            .filter { it != SELF_LAUNCHER_PKG }
            .distinct()
        val list = mutableListOf<InstalledAppInfo>()
        for (pkg in orderedPkgs) {
            val found = appsByPkg[pkg]
            if (found != null) {
                list.add(found)
            } else if (pkg in priority) {
                list.add(
                    InstalledAppInfo(
                        packageName = pkg,
                        label = controller.resolveAppLabel(pkg),
                        icon = null,
                        resizable = true,
                        isSystemApp = false
                    )
                )
            }
            if (list.size >= 8) break
        }
        list
    }

    val filteredAll = remember(installedApps, search) {
        if (search.isBlank()) installedApps
        else installedApps.filter { it.label.contains(search, true) || it.packageName.contains(search, true) }
    }

    val a11yGranted = wizardSteps.firstOrNull { it.id == "a11y" }?.granted == true
    val lastPartnerApp = appsByPkg[selfSplit.lastPartnerPkg]

    CockpitDialogShell(
        title = "◫ แบ่งจอข้อมูลรถ (Self Split-Screen)",
        subtitle = "เลือกแอปคู่ในคลิกเดียว • เมื่ออยู่ในโหมด Split จะซ่อน Media และแอปทั้งหมด เหลือเฉพาะข้อมูลรถ GAC",
        widthFraction = 0.84f,
        maxHeightDp = 640,
        onDismiss = controller::closeDialogs
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. One-Tap Last Partner Resume Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = p.primaryContainer.copy(alpha = 0.45f),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, p.primary)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (lastPartnerApp?.icon != null) {
                        Image(
                            bitmap = lastPartnerApp.icon,
                            contentDescription = selfSplit.lastPartnerName,
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(p.surfaceHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ViewColumn, contentDescription = null, tint = p.primary, modifier = Modifier.size(22.dp))
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "⚡ แอปคู่ล่าสุด: ${selfSplit.lastPartnerName}",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = p.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${selfSplit.ratioLabel} • ${if (selfSplit.launcherOnRight) "ข้อมูลรถอยู่ขวา (RHD)" else "ข้อมูลรถอยู่ซ้าย"}",
                            fontSize = 11.5.sp,
                            color = p.textSecondary
                        )
                    }

                    OutlinedButton(
                        onClick = { controller.saveCurrentSelfSplitAsPreset(selfSplit.lastPartnerPkg) }
                    ) {
                        Text("⭐ บันทึก Preset", maxLines = 1, softWrap = false, fontSize = 12.sp)
                    }

                    Button(
                        onClick = {
                            if (hostActivity != null) {
                                controller.launchSelfSplitWithPartner(selfSplit.lastPartnerPkg, hostActivity = hostActivity)
                            } else {
                                controller.launchSelfSplitWithPartner(selfSplit.lastPartnerPkg)
                            }
                        }
                    ) {
                        Text("เปิดทันที", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 2. Side & Ratio Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selfSplit.launcherOnRight,
                    onClick = { controller.updateSelfSplitConfig(launcherOnRight = true) },
                    label = { Text("ข้อมูลรถอยู่ขวา • RHD", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = !selfSplit.launcherOnRight,
                    onClick = { controller.updateSelfSplitConfig(launcherOnRight = false) },
                    label = { Text("ข้อมูลรถอยู่ซ้าย", maxLines = 1, softWrap = false) }
                )
                Spacer(Modifier.weight(1f))
                listOf(60, 50, 40).forEach { pct ->
                    FilterChip(
                        selected = selfSplit.leftPercent == pct,
                        onClick = { controller.updateSelfSplitConfig(leftPercent = pct) },
                        label = { Text("$pct/${100 - pct}", maxLines = 1, softWrap = false) }
                    )
                }
            }

            if (!a11yGranted) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.warningContainer.copy(alpha = 0.6f))
                        .clickable { controller.triggerWizardStep("a11y") }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "แนะนำเปิดสิทธิ์ปุ่มทางลัดระบบ (ขั้นที่ 3) เพื่อให้แบ่ง 2 หน้าจออัตโนมัติได้เสถียรขึ้น",
                        fontSize = 11.5.sp,
                        color = p.warning,
                        modifier = Modifier.weight(1f)
                    )
                    Text("ตั้งค่า →", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = p.warning)
                }
            }

            // 3. One-Tap Recommended Partner Apps
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "แอปแนะนำคลิกเดียว (แตะเพื่อแบ่งจอทันที)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.textPrimary
                )
                TextButton(onClick = { showAllApps = !showAllApps }) {
                    Text(
                        if (showAllApps) "ซ่อนรายการทั้งหมด" else "ดูแอปทั้งหมดบนกล่อง (${installedApps.size})"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                recommended.take(4).forEach { app ->
                    val installed = appsByPkg.containsKey(app.packageName)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (hostActivity != null) {
                                    controller.launchSelfSplitWithPartner(app.packageName, hostActivity = hostActivity)
                                } else {
                                    controller.launchSelfSplitWithPartner(app.packageName)
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = p.surfaceHigh,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (app.packageName == selfSplit.lastPartnerPkg) p.primary else p.outline.copy(alpha = 0.6f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            if (app.icon != null) {
                                Image(app.icon, app.label, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)))
                            } else {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)).background(p.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(app.label.take(1).uppercase(), fontWeight = FontWeight.Bold, color = p.onPrimaryContainer)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (!installed) "ยังไม่ได้ติดตั้ง" else if (!app.resizable) "อาจล็อกขนาด" else "แตะแบ่งจอ",
                                    fontSize = 10.5.sp,
                                    color = if (!installed) p.warning else p.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (recommended.size > 4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    recommended.drop(4).take(4).forEach { app ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (hostActivity != null) {
                                        controller.launchSelfSplitWithPartner(app.packageName, hostActivity = hostActivity)
                                    } else {
                                        controller.launchSelfSplitWithPartner(app.packageName)
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = p.surfaceLowest,
                            border = androidx.compose.foundation.BorderStroke(1.dp, p.outline.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (app.icon != null) {
                                    Image(app.icon, app.label, modifier = Modifier.size(28.dp).clip(RoundedCornerShape(7.dp)))
                                }
                                Text(app.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    repeat((4 - recommended.drop(4).take(4).size).coerceAtLeast(0)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            // 4. All Installed Apps Search & Grid
            if (showAllApps) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("ค้นหาแอปที่ติดตั้งบนกล่อง AI Box...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredAll, key = { it.packageName }) { app ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.surfaceHigh)
                                .clickable {
                                    if (hostActivity != null) {
                                        controller.launchSelfSplitWithPartner(app.packageName, hostActivity = hostActivity)
                                    } else {
                                        controller.launchSelfSplitWithPartner(app.packageName)
                                    }
                                }
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (app.icon != null) {
                                Image(app.icon, app.label, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(9.dp)))
                            }
                            Text(app.label, fontSize = 11.sp, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

// ==================== 4. TRIP A / B HISTORY ====================
@Composable
private fun TripHistoryDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val history by controller.tripHistory.collectAsState()

    CockpitDialogShell(
        title = "ประวัติการเดินทาง Trip A / Trip B (${history.size})",
        subtitle = "ข้อมูลที่กดบันทึกเก็บไว้ถาวรบนเครื่อง",
        widthFraction = 0.70f,
        onDismiss = controller::closeDialogs
    ) {
        if (history.isEmpty()) {
            Text("ยังไม่มีประวัติทริปที่บันทึกไว้", color = p.textMuted, modifier = Modifier.padding(vertical = 24.dp))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(history, key = { it.id }) { e ->
                    val kwh = if (e.usedEnergyKwh > 0.001) e.usedEnergyKwh else (e.distanceKm * e.consumptionKwh100 / 100.0)
                    val soc = if (e.usedSocPct > 0.001) e.usedSocPct else ((kwh / AION_V_BATTERY_CAPACITY_KWH) * 100.0)
                    val kmPerKwh = if (kwh > 0.005) e.distanceKm / kwh else 0.0
                    val cost = if (e.tripCostBaht > 0.001) e.tripCostBaht else (kwh * e.rateBahtPerKwh)
                    val perKm = if (e.distanceKm >= 0.1) cost / e.distanceKm else 0.0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.surfaceHigh)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "🛣️ ${e.slotName} • ${String.format(Locale.US, "%.1f", e.distanceKm)} กม.  (${efficiencyBadgeText(e.consumptionKwh100)})",
                                fontWeight = FontWeight.Bold,
                                color = p.textPrimary
                            )
                            Text(
                                "🔋 ${String.format(Locale.US, "%.1f", soc)}% (⚡ ${String.format(Locale.US, "%.1f", kwh)} kWh) • 📊 ${String.format(Locale.US, "%.1f", kmPerKwh)} กม./kWh • ${String.format(Locale.US, "%.2f", perKm)} ฿/กม. [${e.tariffLabel} ${String.format(Locale.US, "%.2f", e.rateBahtPerKwh)}฿] • ⏱ ${e.durationSec / 60} นาที",
                                fontSize = 10.5.sp,
                                color = p.textSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "💰 ${String.format(Locale.US, "%.2f", cost)} บาท",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = p.success
                            )
                            Text(e.savedAt, fontSize = 10.5.sp, color = p.textMuted)
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = { controller.clearTripHistory() }) {
                    Text("ล้างประวัติทั้งหมด")
                }
            }
        }
    }
}

// ==================== 4B. ELECTRICITY TARIFF & TRIP COST SETTINGS (2569 / 2026) ====================
@Composable
private fun TariffSettingsDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val tariff by controller.tariff.collectAsState()
    val tripA by controller.tripA.collectAsState()
    val tripB by controller.tripB.collectAsState()
    var customText by remember(tariff.customRateBaht) {
        mutableStateOf(String.format(Locale.US, "%.2f", tariff.customRateBaht))
    }

    val presets = listOf(
        Triple(TARIFF_TOU_OFF_PEAK, "🌙 TOU Off-Peak (2569) — 3.00 บาท/kWh", "ชาร์จบ้าน 22:00–09:00 น. & วันหยุด • ฐาน 2.6369 + Ft 0.1623 + VAT 7%"),
        Triple(TARIFF_TOU_ON_PEAK, "☀️ TOU On-Peak (2569) — 6.38 บาท/kWh", "ชาร์จบ้าน 09:00–22:00 น. จันทร์–ศุกร์ • ฐาน 5.7982 + Ft 0.1623 + VAT 7%"),
        Triple(TARIFF_DC_FAST, "⚡ DC Fast Charge เฉลี่ย (2569) — 8.00 บาท/kWh", "ช่วงเฉลี่ยตู้ชาร์จเร็ว DC สาธารณะในไทย 7.50–9.50 บาท/kWh")
    )

    CockpitDialogShell(
        title = "💰 ตั้งค่าเรทค่าไฟคำนวณค่าเดินทาง (ปี 2569)",
        subtitle = "เลือกอัตราค่าไฟสำหรับคำนวณต้นทุนในทริป A / ทริป B และบันทึกแนบลงประวัติทริปถาวร",
        widthFraction = 0.78f,
        maxHeightDp = 620,
        onDismiss = controller::closeDialogs
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            presets.forEach { (modeKey, title, desc) ->
                val selected = tariff.mode == modeKey
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { controller.setElectricityTariff(modeKey) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) p.primaryContainer.copy(alpha = 0.55f) else p.surfaceHigh,
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) p.primary else p.outline.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            Text(desc, fontSize = 11.sp, color = p.textSecondary)
                        }
                        RadioButton(selected = selected, onClick = { controller.setElectricityTariff(modeKey) })
                    }
                }
            }

            // Custom Rate Card
            val customSelected = tariff.mode == TARIFF_CUSTOM
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (customSelected) p.primaryContainer.copy(alpha = 0.45f) else p.surfaceHigh,
                border = androidx.compose.foundation.BorderStroke(
                    width = if (customSelected) 1.5.dp else 1.dp,
                    color = if (customSelected) p.primary else p.outline.copy(alpha = 0.6f)
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("✏️ กำหนดราคาเอง (Custom บาท/kWh)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = {
                            val v = ((customText.toDoubleOrNull() ?: tariff.customRateBaht) - 0.25).coerceIn(0.50, 30.00)
                            customText = String.format(Locale.US, "%.2f", v)
                            controller.setElectricityTariff(TARIFF_CUSTOM, v)
                        }) { Text("-0.25") }
                        OutlinedTextField(
                            value = customText,
                            onValueChange = { customText = it },
                            label = { Text("บาท/kWh") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = {
                            val v = ((customText.toDoubleOrNull() ?: tariff.customRateBaht) + 0.25).coerceIn(0.50, 30.00)
                            customText = String.format(Locale.US, "%.2f", v)
                            controller.setElectricityTariff(TARIFF_CUSTOM, v)
                        }) { Text("+0.25") }
                        Button(onClick = {
                            val parsed = customText.toDoubleOrNull()?.coerceIn(0.50, 30.00) ?: tariff.customRateBaht
                            customText = String.format(Locale.US, "%.2f", parsed)
                            controller.setElectricityTariff(TARIFF_CUSTOM, parsed)
                        }) { Text("ใช้เรทนี้") }
                    }
                }
            }

            // Live Cost Preview Banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = p.surfaceLowest,
                border = androidx.compose.foundation.BorderStroke(1.dp, p.success.copy(alpha = 0.55f))
            ) {
                Text(
                    "ตัวอย่างคำนวณตอนนี้ (${tariff.modeLabel} ${String.format(Locale.US, "%.2f", tariff.rateBahtPerKwh)}฿): " +
                        "ทริป A = ${String.format(Locale.US, "%.2f", tripA.estimatedCostBaht(tariff.rateBahtPerKwh))} บาท (${String.format(Locale.US, "%.2f", tripA.costPerKmBaht(tariff.rateBahtPerKwh))} ฿/กม.) • " +
                        "ทริป B = ${String.format(Locale.US, "%.2f", tripB.estimatedCostBaht(tariff.rateBahtPerKwh))} บาท",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = p.success,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

// ==================== 6. NETWORK STATUS, AUTO-REFRESH & CELLULAR DATA-SAVER ====================
@Composable
private fun NetworkSwitcherDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val net by controller.network.collectAsState()
    val sync by controller.syncSettings.collectAsState()

    CockpitDialogShell(
        title = "สถานะเครือข่าย & สลับการเชื่อมต่อ",
        subtitle = "สลับการเชื่อมต่อ Wi-Fi / ซิมมือถือ และตั้งค่ารีเฟรชข้อมูลอัตโนมัติ",
        widthFraction = 0.76f,
        maxHeightDp = 640,
        onDismiss = controller::closeDialogs
    ) {
        val transportLabel = when (net.transport.lowercase(Locale.US)) {
            "wifi" -> "Wi-Fi"
            "cellular" -> net.cellularGen.ifBlank { "4G/5G" }
            "ethernet" -> "สายแลน"
            else -> "ออฟไลน์"
        }
        val routeLabel = when (net.boundTransport.lowercase(Locale.US)) {
            "wifi" -> "Wi-Fi"
            "cellular" -> "ซิม 4G/5G"
            else -> "อัตโนมัติ"
        }
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoBox(Modifier.weight(1f), "ชนิดการเชื่อมต่อ", transportLabel, p)
                InfoBox(Modifier.weight(1f), "ชื่อเครือข่าย / ซิม", net.networkName.ifBlank { if (net.online) "เชื่อมต่อแล้ว" else "ออฟไลน์" }, p)
                InfoBox(Modifier.weight(1f), "สัญญาณ", if (net.signalLevel >= 0) "${net.signalLevel}/4" else "—", p)
                InfoBox(Modifier.weight(1f), "เส้นทางข้อมูล", routeLabel, p)
            }
            if (net.switchMessage.isNotBlank()) {
                Text(net.switchMessage, fontSize = 11.5.sp, color = p.primary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("auto" to "อัตโนมัติ", "wifi" to "Wi-Fi", "cellular" to "Cellular 4G/5G").forEach { (mode, label) ->
                    val active = net.preferredMode == mode
                    val activeFg = if (p.isNeon) Color(0xFF001822) else p.onPrimary
                    Button(
                        onClick = { controller.requestNetworkMode(mode) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) p.primary else p.surfaceHigh,
                            contentColor = if (active) activeFg else p.textPrimary
                        )
                    ) { Text(label) }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { controller.openNetworkSettings("WIFI_PANEL") }, modifier = Modifier.weight(1f)) {
                    Text("ตั้งค่า Wi-Fi")
                }
                FilledTonalButton(onClick = { controller.openNetworkSettings("MOBILE_DATA") }, modifier = Modifier.weight(1f)) {
                    Text("ตั้งค่าซิม / Data")
                }
                FilledTonalButton(onClick = { controller.openNetworkSettings("INTERNET_PANEL") }, modifier = Modifier.weight(1f)) {
                    Text("แผงอินเทอร์เน็ต")
                }
            }

            HorizontalDivider(color = p.outline)

            // Auto-Refresh on Reconnect / Resume & Cellular Data-Saver
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.surfaceHigh)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("รีเฟรชข้อมูลรถ & อากาศอัตโนมัติหลังต่อเน็ต", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                        Text(
                            if (sync.lastAutoRefreshNote.isNotBlank()) "ล่าสุด: ${sync.lastAutoRefreshNote}"
                            else "ทริกเกอร์ซิงค์อัตโนมัติเมื่อเน็ตกลับมาหรือฟื้นจากพักเครื่อง",
                            fontSize = 10.5.sp,
                            color = p.textSecondary
                        )
                    }
                    Switch(
                        checked = sync.autoRefreshOnReconnect,
                        onCheckedChange = controller::setAutoRefreshOnReconnect
                    )
                }

                Text("โหมดประหยัดดาต้า Cellular (ความถี่ซิงค์ GAC เมื่อใช้ซิม 4G/5G):", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30 to "30 วิ", 90 to "90 วิ (แนะนำ)", 180 to "3 นาที", 0 to "กดซิงค์เอง").forEach { (sec, label) ->
                        val active = sync.cellularPollIntervalSec == sec
                        FilterChip(
                            selected = active,
                            onClick = { controller.setCellularPollIntervalSec(sec) },
                            label = { Text(label, maxLines = 1, softWrap = false, fontSize = 11.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

// ==================== 10. SYSTEM TOOLS: HOME/APP RECOVERY & BACKUP/RESTORE ====================
@Composable
private fun SystemToolsDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val apps by controller.installedApps.collectAsState()
    val recent by controller.recentPackages.collectAsState()
    val quickSlots by controller.quickAppSlots.collectAsState()
    val backupStatus by controller.backupStatus.collectAsState()

    val candidatePkgs = remember(recent, quickSlots) {
        (recent + quickSlots.filter { it.isNotBlank() }).distinct().take(6)
    }

    CockpitDialogShell(
        title = "เครื่องมือดูแลระบบ & สำรองการตั้งค่า",
        subtitle = "กลับหน้าหลัก แก้ปัญหาแอปค้าง และสำรองหรือกู้คืนการตั้งค่า",
        widthFraction = 0.80f,
        maxHeightDp = 640,
        onDismiss = controller::closeDialogs
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Section 1: Home & App Recovery
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.surfaceHigh)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("1) กู้คืนหน้าโฮม & จัดการแอปค้าง", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { controller.openDialog(ActiveDialog.FEEDBACK_REPORT) }) {
                            Text("💬 แจ้งปัญหา", maxLines = 1, softWrap = false)
                        }
                        Button(onClick = { controller.returnToLauncherHome() }) {
                            Text("🏠 กลับหน้าโฮมทันที", maxLines = 1, softWrap = false)
                        }
                    }
                }
                Text(
                    "หมายเหตุ: ปุ่ม 'เปิดใหม่' จะรีสตาร์ทแอปที่ค้างให้ทันที ส่วน 'บังคับหยุด' จะเปิดหน้าตั้งค่าแอปของระบบ",
                    fontSize = 10.5.sp,
                    color = p.textMuted
                )

                if (candidatePkgs.isEmpty()) {
                    Text("ยังไม่มีรายการแอปที่เปิดล่าสุด", fontSize = 12.sp, color = p.textSecondary)
                } else {
                    candidatePkgs.forEach { pkg ->
                        val info = apps.firstOrNull { it.packageName == pkg }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(p.surfaceLowest)
                                .border(1.dp, p.outline.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (info?.icon != null) {
                                Image(info.icon, info.label, modifier = Modifier.size(30.dp).clip(RoundedCornerShape(7.dp)))
                            } else {
                                Icon(Icons.Rounded.Apps, null, tint = p.primary, modifier = Modifier.size(28.dp))
                            }
                            Text(
                                info?.label ?: pkg.substringAfterLast('.'),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = { controller.restartApp(pkg) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("🔄 เปิดใหม่", fontSize = 11.sp, maxLines = 1, softWrap = false) }
                            OutlinedButton(
                                onClick = { controller.openForceStopAppInfo(pkg) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("⛔ บังคับหยุด", fontSize = 11.sp, maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }

            // Section 2: Backup & Restore
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(p.surfaceHigh)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("2) สำรองและกู้คืนการตั้งค่า", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Text(
                    "รวมแอปด่วน คู่แอปแบ่งจอ ทริป A/B ประวัติทริป และสไตล์หน้าจอ (ไม่รวมข้อมูลบัญชีรถเพื่อความปลอดภัย)",
                    fontSize = 10.5.sp,
                    color = p.textSecondary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { controller.exportBackupToDevice() },
                        modifier = Modifier.weight(1f)
                    ) { Text("📤 สำรองการตั้งค่า", maxLines = 1, softWrap = false) }
                    FilledTonalButton(
                        onClick = { controller.importBackupFromDevice() },
                        modifier = Modifier.weight(1f)
                    ) { Text("📥 กู้คืนจากไฟล์สำรอง", maxLines = 1, softWrap = false) }
                    OutlinedButton(
                        onClick = { controller.importBackupFromClipboard() },
                        modifier = Modifier.weight(1f)
                    ) { Text("📋 กู้คืนจากคลิปบอร์ด", maxLines = 1, softWrap = false) }
                }
                if (backupStatus.isNotBlank()) {
                    Text(backupStatus, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = p.primary)
                }
            }
        }
    }
}

@Composable
private fun InfoBox(modifier: Modifier, label: String, value: String, p: CockpitPalette) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(p.surfaceHigh)
            .padding(10.dp)
    ) {
        Text(label, fontSize = 9.5.sp, color = p.textMuted)
        Text(value, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

// ==================== 7. GAC AION LOGIN (PHONE + SNAP CAPTCHA + OTP ONLY) ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GacSnapCaptchaLoginDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val st by controller.gacAuth.collectAsState()

    CockpitDialogShell(
        title = "เข้าสู่ระบบบัญชีรถ GAC",
        subtitle = "เชื่อมต่อข้อมูลรถของคุณด้วยเบอร์มือถือ • เลื่อนภาพยืนยัน • รับรหัส SMS OTP",
        widthFraction = 0.74f,
        maxHeightDp = 660,
        onDismiss = controller::closeDialogs
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (st.authenticated) {
                val maskedVin = if (st.activeVin.length > 6) "•••${st.activeVin.takeLast(6)}" else st.activeVin.ifBlank { "—" }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = p.successContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("✅ เชื่อมต่อบัญชีรถแล้ว (${st.region})", fontWeight = FontWeight.Bold, color = p.success)
                            Text("เลขตัวถัง: $maskedVin", fontSize = 11.sp, color = p.textPrimary)
                        }
                        OutlinedButton(onClick = { controller.logoutGac() }) {
                            Text("ออกจากระบบ")
                        }
                    }
                }
                if (st.vehicles.isNotEmpty()) {
                    Text("เลือกรถที่ผูกกับบัญชี:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.textSecondary)
                    st.vehicles.forEach { v ->
                        val shortVin = if (v.vin.length > 6) "•••${v.vin.takeLast(6)}" else v.vin
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (v.vin == st.activeVin) p.primaryContainer else p.surfaceHigh)
                                .clickable { controller.selectGacVehicle(v.vin) }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${v.model} ${if (v.plate.isNotBlank()) "(${v.plate})" else ""}", fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                            Text(shortVin, fontSize = 11.sp, color = p.textSecondary)
                        }
                    }
                }
            }

            // Step 1: Region + Mobile + Load Verification Puzzle
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                var regMenu by remember { mutableStateOf(false) }
                Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                    OutlinedButton(
                        onClick = { regMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("${st.region} (${st.telCode})", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    DropdownMenu(
                        expanded = regMenu,
                        onDismissRequest = { regMenu = false },
                        modifier = Modifier.heightIn(max = 320.dp)
                    ) {
                        controller.getSupportedGacRegions().forEach { r ->
                            DropdownMenuItem(
                                text = { Text("${r.labelTh} (${r.tel})") },
                                onClick = {
                                    controller.updateGacRegion(r.code)
                                    regMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = st.phone,
                    onValueChange = controller::updateGacPhone,
                    label = { Text("เบอร์มือถือที่ผูกกับรถ") },
                    placeholder = { Text("เช่น 0812345678") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).widthIn(min = 170.dp)
                )
                Button(
                    onClick = { controller.startGacCaptcha() },
                    enabled = !st.captchaLoading && !st.busy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(52.dp).align(Alignment.CenterVertically)
                ) {
                    Text(if (st.captchaLoading) "กำลังโหลด..." else "🧩 โหลดภาพยืนยัน", maxLines = 1, softWrap = false)
                }
            }

            if (st.statusMessage.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (st.isError) p.errorContainer else p.primaryContainer.copy(alpha = 0.55f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (st.isError) p.error.copy(alpha = 0.7f) else p.primary.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        st.statusMessage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (st.isError) p.error else p.textPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            // Step 2: Interactive Snap Block-Puzzle Captcha (pixel-exact 310x155 / 47x155 geometry)
            if (st.captchaBackground != null) {
                val density = LocalDensity.current.density
                val currentSliderX by rememberUpdatedState(st.captchaSliderX)
                var dragFloatX by remember(st.captchaAttempt, st.captchaBackground) {
                    mutableFloatStateOf(st.captchaSliderX.toFloat())
                }
                LaunchedEffect(st.captchaSliderX) {
                    if ((dragFloatX - st.captchaSliderX).absoluteValue >= 1f) {
                        dragFloatX = st.captchaSliderX.toFloat()
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.surfaceHigh)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.width(310.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (st.captchaAttempt > 1) "เลื่อนชิ้นจิ๊กซอว์ให้ตรงช่องว่าง (ครั้งที่ ${st.captchaAttempt})" else "เลื่อนชิ้นจิ๊กซอว์ให้ตรงช่องว่าง",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(width = 310.dp, height = 155.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .pointerInput(st.captchaAttempt, st.captchaBackground, density) {
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        dragFloatX = currentSliderX.toFloat()
                                    }
                                ) { _, dragAmount ->
                                    dragFloatX = (dragFloatX + dragAmount / density).coerceIn(0f, 263f)
                                    controller.updateCaptchaSlider(dragFloatX.roundToInt())
                                }
                            }
                    ) {
                        Image(
                            bitmap = st.captchaBackground!!,
                            contentDescription = "Snap Captcha Background",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.size(width = 310.dp, height = 155.dp)
                        )
                        if (st.captchaPiece != null) {
                            Image(
                                bitmap = st.captchaPiece!!,
                                contentDescription = "Puzzle Piece",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier
                                    .size(width = 47.dp, height = 155.dp)
                                    .offset { IntOffset(st.captchaSliderX.dp.roundToPx(), 0) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.width(340.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(onClick = { controller.updateCaptchaSlider(st.captchaSliderX - 1) }) {
                            Icon(Icons.Rounded.ChevronLeft, null)
                        }
                        Slider(
                            value = st.captchaSliderX.toFloat(),
                            onValueChange = {
                                dragFloatX = it
                                controller.updateCaptchaSlider(it.roundToInt())
                            },
                            valueRange = 0f..263f,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { controller.updateCaptchaSlider(st.captchaSliderX + 1) }) {
                            Icon(Icons.Rounded.ChevronRight, null)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { controller.submitGacCaptchaAndSendOtp() },
                            enabled = !st.busy
                        ) { Text("📨 ยืนยันและรับรหัส OTP") }
                        OutlinedButton(onClick = { controller.startGacCaptcha(isRetry = false) }) { Text("↻ ภาพใหม่") }
                    }
                }
            }

            // Step 3: OTP Code Verification (uniform 52.dp height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = st.otpCode,
                    onValueChange = controller::updateGacOtp,
                    label = { Text("รหัส OTP จาก SMS") },
                    placeholder = { Text("4–6 หลัก") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { controller.verifyGacOtpAndLogin() },
                    enabled = !st.busy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(52.dp)
                ) { Text("✅ ยืนยัน OTP") }
            }
        }
    }
}

// ==================== 8. SETUP WIZARD (Restricted Settings + Accessibility Shortcut) ====================
@Composable
private fun SetupWizardDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val steps by controller.wizardSteps.collectAsState()
    var selectedId by remember { mutableStateOf(steps.firstOrNull { !it.granted }?.id ?: "location") }
    val activeStep = steps.firstOrNull { it.id == selectedId } ?: steps.firstOrNull()

    CockpitDialogShell(
        title = "ตั้งค่าสิทธิ์การใช้งานบนกล่อง AI Box",
        subtitle = "ตั้งค่าสิทธิ์ที่จำเป็นเพื่อให้หน้าจอหลัก เพลง การแบ่งหน้าจอ และข้อมูลรถทำงานได้ครบถ้วน",
        widthFraction = 0.86f,
        onDismiss = controller::closeDialogs
    ) {
        if (activeStep != null) {
            Row(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LazyColumn(modifier = Modifier.weight(0.42f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(steps, key = { it.id }) { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (s.id == activeStep.id) p.primaryContainer else p.surfaceHigh)
                                .clickable { selectedId = s.id }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${s.code} • ${s.shortLabel}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                                Text(if (s.granted) "อนุญาตแล้ว" else "รอดำเนินการ", fontSize = 10.sp, color = if (s.granted) p.success else p.warning)
                            }
                            Icon(
                                if (s.granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                null,
                                tint = if (s.granted) p.success else p.textMuted
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.surfaceHigh)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("${activeStep.code} — ${activeStep.title}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Text("เหตุผลที่ต้องใช้:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.primary)
                    Text(activeStep.why, fontSize = 12.5.sp, color = p.textSecondary)
                    Text("วิธีตั้งค่า:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.primary)
                    Text(activeStep.howTo, fontSize = 12.5.sp, color = p.textPrimary)
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = { controller.triggerWizardStep(activeStep.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("เปิดหน้าตั้งค่าขั้นตอนนี้") }
                }
            }
        }
    }
}

// ==================== 9. APP UPDATER (OTA) ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GitUpdaterDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val u by controller.updater.collectAsState()

    CockpitDialogShell(
        title = "อัปเดตแอปพลิเคชัน",
        subtitle = "ตรวจสอบและติดตั้งอัปเดตเวอร์ชันล่าสุดแบบออนไลน์",
        widthFraction = 0.72f,
        maxHeightDp = 560,
        onDismiss = controller::closeDialogs
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoBox(Modifier.weight(1f), "เวอร์ชันปัจจุบันในเครื่อง", "v${u.currentVersion}", p)
                InfoBox(
                    Modifier.weight(1f),
                    "เวอร์ชันล่าสุด",
                    if (u.latestVersion.isNotBlank()) "v${u.latestVersion}" else "—",
                    p
                )
            }

            if (!u.canInstallPackages) {
                Surface(shape = RoundedCornerShape(12.dp), color = p.warningContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("กรุณาเปิดอนุญาตการติดตั้งอัปเดตแอปก่อนดำเนินการ", fontSize = 11.5.sp, color = p.warning, modifier = Modifier.weight(1f))
                        TextButton(onClick = { controller.openUnknownSourcesSettings() }) { Text("เปิดตั้งค่า") }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(12.dp), color = p.surfaceHigh, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(u.message, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.primary)
                    if (u.releaseNotes.isNotBlank()) {
                        Text(u.releaseNotes, fontSize = 11.5.sp, color = p.textSecondary)
                    }
                }
            }

            if (u.downloading || u.downloadPercent > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { (u.downloadPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp))
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${u.downloadPercent}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.primary)
                        if (u.downloading) {
                            TextButton(onClick = { controller.cancelGitApkDownload() }) { Text("ยกเลิก") }
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { controller.checkGitUpdate(false) },
                    enabled = u.status != "checking" && !u.downloading
                ) { Text("🔄 เช็กอัปเดต", maxLines = 1, softWrap = false) }
                FilledTonalButton(
                    onClick = { controller.startGitApkDownload() },
                    enabled = (u.apkDownloadUrl.isNotBlank() || u.apkApiAssetUrl.isNotBlank()) && !u.downloading
                ) { Text("⬇️ ดาวน์โหลด & ติดตั้ง", maxLines = 1, softWrap = false) }
                if (u.hasDownloadedApk) {
                    FilledTonalButton(onClick = { controller.installPendingApk() }) { Text("📦 ติดตั้งไฟล์ที่โหลด", maxLines = 1, softWrap = false) }
                }
            }
        }
    }
}

// ==================== 11. POST-LOGIN VEHICLE CONFIRMATION & PERSONALIZATION MODAL ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VehiclePersonalizeDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val savedProfile by controller.ownerProfile.collectAsState()
    val gacAuth by controller.gacAuth.collectAsState()
    val vehicle by controller.vehicle.collectAsState()

    var draft by remember(savedProfile.vin) { mutableStateOf(savedProfile) }
    var provinceMenu by remember { mutableStateOf(false) }

    val activeBrand = remember(draft.modelId) { GacVehicleCatalog.byId(draft.modelId) }

    CockpitDialogShell(
        title = if (draft.confirmed) "ปรับแต่งข้อมูลรถ โลโก้ & ทะเบียน" else "ยืนยันข้อมูลรถ GAC ของคุณ",
        subtitle = "เลือกรุ่นรถ รุ่นย่อย โลโก้ สไตล์หน้าจอ ชื่อเล่น และป้ายทะเบียนรถของคุณ",
        widthFraction = 0.90f,
        maxHeightDp = 660,
        onDismiss = controller::closeDialogs
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Multi-VIN selector (shown only when account has 2+ vehicles)
            if (gacAuth.vehicles.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    gacAuth.vehicles.forEach { v ->
                        val selected = v.vin == gacAuth.activeVin
                        FilterChip(
                            selected = selected,
                            onClick = {
                                controller.selectGacVehicle(v.vin)
                            },
                            label = {
                                Text(
                                    "${v.model}${if (v.plate.isNotBlank()) " · ${v.plate}" else ""} (•••${v.vin.takeLast(5)})",
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left Pane (43%): Live Showroom Preview Card (previews selected M3 Theme Swatch live!)
                AionCockpitTheme(
                    darkTheme = p.isDark,
                    swatch = draft.themeSwatch,
                    modelDefaultSwatch = activeBrand.defaultAccentPalette
                ) {
                    val prevP = LocalCockpitPalette.current
                    Column(
                        modifier = Modifier
                            .weight(0.43f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .background(prevP.surfaceLowest)
                            .border(1.dp, prevP.outline, RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            GacDynamicModelLogo(
                                profile = activeBrand,
                                trimBadge = draft.trimBadge,
                                logoStyle = draft.logoStyle,
                                compact = false
                            )
                            if (draft.carNickname.isNotBlank()) {
                                Text(
                                    text = "“${draft.carNickname.trim()}”",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = prevP.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (draft.vin == "DEMO_LOCAL" || draft.vin.isBlank()) {
                                    "ความจุแบตเตอรี่ ${activeBrand.batteryCapacityKwh} kWh"
                                } else {
                                    "เลขตัวถัง •••${draft.vin.takeLast(6)} • แบต ${activeBrand.batteryCapacityKwh} kWh"
                                },
                                fontSize = 10.sp,
                                color = prevP.textMuted
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                VehicleThemeStageBackdrop(
                                    p = prevP,
                                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight(0.92f)
                                        .aspectRatio(0.49f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    StructuralChassisCanvas(
                                        modifier = Modifier.fillMaxSize(),
                                        vehicle = vehicle,
                                        p = prevP,
                                        modelId = draft.modelId
                                    )
                                    CarCenterBatteryBadge(
                                        socPct = vehicle.socPct,
                                        isCharging = vehicle.isCharging,
                                        compact = true,
                                        p = prevP,
                                        modifier = Modifier.offset(y = 4.dp)
                                    )
                                }
                            }
                            ThaiLicensePlateBadge(
                                plate = draft.licensePlate,
                                province = draft.plateProvince,
                                masked = draft.plateMasked,
                                compact = true,
                                onToggleMask = { draft = draft.copy(plateMasked = !draft.plateMasked) }
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (draft.licensePlate.isNotBlank()) {
                                Text(
                                    "แตะที่ป้ายทะเบียนเพื่อซ่อนหรือแสดงเลขทะเบียน",
                                    fontSize = 9.5.sp,
                                    color = prevP.textMuted
                                )
                            }
                            Text(
                                "ธีมที่เลือก: ${draft.themeSwatch.labelTh}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = prevP.primary
                            )
                        }
                    }
                }

                // Right Pane (57%): Scrollable Configuration Form
                Column(
                    modifier = Modifier
                        .weight(0.57f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("1) รุ่นรถ GAC (ประเทศไทย)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GacVehicleCatalog.MODELS.forEach { m ->
                            FilterChip(
                                selected = draft.modelId == m.modelId,
                                onClick = {
                                    draft = draft.copy(
                                        modelId = m.modelId,
                                        trimBadge = m.defaultTrimBadges.first(),
                                        colorCode = m.colorOptions.first().code
                                    )
                                },
                                label = { Text(m.displayName, maxLines = 1, softWrap = false, fontSize = 11.5.sp) }
                            )
                        }
                    }

                    Text("2) ป้ายรุ่นย่อย (Trim Badge)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        activeBrand.defaultTrimBadges.forEach { trim ->
                            FilterChip(
                                selected = draft.trimBadge.equals(trim, ignoreCase = true),
                                onClick = { draft = draft.copy(trimBadge = trim) },
                                label = { Text(trim, maxLines = 1, softWrap = false, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = draft.trimBadge,
                        onValueChange = { draft = draft.copy(trimBadge = it) },
                        label = { Text("กำหนดชื่อรุ่นย่อยเอง") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("3) สไตล์โลโก้ส่วนหัว", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VehicleLogoStyle.values().forEach { ls ->
                            FilterChip(
                                selected = draft.logoStyle == ls,
                                onClick = { draft = draft.copy(logoStyle = ls) },
                                label = { Text(ls.labelTh, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                            )
                        }
                    }

                    Text("4) 🎨 สไตล์ห้องโดยสาร (Cockpit Theme Style)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.primary)
                    ThemeArchitectureGallery(
                        selected = draft.themeSwatch,
                        isDark = p.isDark,
                        columns = 2,
                        p = p,
                        onSelect = { draft = draft.copy(themeSwatch = it) }
                    )

                    Text("5) ชื่อเล่นรถ & ป้ายทะเบียนไทย", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.primary)
                    OutlinedTextField(
                        value = draft.carNickname,
                        onValueChange = { draft = draft.copy(carNickname = it) },
                        label = { Text("ชื่อเล่นรถ (ไม่บังคับ)") },
                        placeholder = { Text("เช่น น้องส้ม, My AION") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = draft.licensePlate,
                            onValueChange = { draft = draft.copy(licensePlate = it) },
                            label = { Text("เลขทะเบียน") },
                            placeholder = { Text("เช่น 1กข 9999") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = draft.plateProvince,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("จังหวัด") },
                                trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Box(modifier = Modifier.matchParentSize().clickable { provinceMenu = true })
                            DropdownMenu(
                                expanded = provinceMenu,
                                onDismissRequest = { provinceMenu = false },
                                modifier = Modifier.heightIn(max = 280.dp)
                            ) {
                                GacVehicleCatalog.THAI_PROVINCES.forEach { prov ->
                                    DropdownMenuItem(
                                        text = { Text(prov) },
                                        onClick = {
                                            draft = draft.copy(plateProvince = prov)
                                            provinceMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = controller::closeDialogs) {
                    Text("ยกเลิก")
                }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = {
                        controller.saveOwnerVehicleCustomization(draft.copy(confirmed = true), closeModal = true)
                        controller.showToast("บันทึกข้อมูล ${activeBrand.displayName} ${draft.trimBadge} เรียบร้อยแล้ว")
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("✅ ยืนยันและบันทึกข้อมูลรถ", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==================== 12. CONSOLIDATED SETTINGS HUB (Phase 3 Full UI) ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsHubDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val ownerProfile by controller.ownerProfile.collectAsState()
    val brand = remember(ownerProfile.modelId) { GacVehicleCatalog.byId(ownerProfile.modelId) }
    val brightnessMode by controller.themeBrightnessMode.collectAsState()
    val vehicle by controller.vehicle.collectAsState()
    val updater by controller.updater.collectAsState()
    val wizardSteps by controller.wizardSteps.collectAsState()
    val tariff by controller.tariff.collectAsState()
    val network by controller.network.collectAsState()

    val grantedCount = wizardSteps.count { it.granted }

    CockpitDialogShell(
        title = "⚙️ ตั้งค่าระบบ",
        subtitle = "จัดการข้อมูลรถ สไตล์หน้าจอ บัญชีเชื่อมต่อ และการอัปเดตแอป",
        widthFraction = 0.86f,
        maxHeightDp = 660,
        onDismiss = controller::closeDialogs
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Section 1: My GAC Vehicle Profile & Personalization
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = p.surfaceHigh,
                border = androidx.compose.foundation.BorderStroke(1.dp, p.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("รถของคุณ & การตกแต่ง", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = p.primary)
                        GacDynamicModelLogo(brand, ownerProfile.trimBadge, ownerProfile.logoStyle, compact = true)
                        Text(
                            buildString {
                                if (ownerProfile.carNickname.isNotBlank()) append("“${ownerProfile.carNickname}” · ")
                                if (ownerProfile.vin == "DEMO_LOCAL" || !vehicle.isCloudConnected) {
                                    append("โหมดตัวอย่าง")
                                } else {
                                    append("เลขตัวถัง •••${ownerProfile.vin.takeLast(6)}")
                                }
                                if (ownerProfile.licensePlate.isNotBlank()) {
                                    append(" · ")
                                    append(if (ownerProfile.plateMasked) "••• ••••" else ownerProfile.licensePlate)
                                }
                            },
                            fontSize = 11.sp,
                            color = p.textSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { controller.openDialog(ActiveDialog.CHARGING_PLANNER) }) {
                            Text("⚡ คำนวณเวลาชาร์จ", maxLines = 1, softWrap = false)
                        }
                        Button(onClick = { controller.openDialog(ActiveDialog.VEHICLE_PERSONALIZE) }) {
                            Text("ปรับแต่งรถ / โลโก้", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            // Section 2: Cockpit Theme Architecture Studio Gallery
            Surface(
                shape = p.subCardShape,
                color = p.surfaceHigh,
                border = androidx.compose.foundation.BorderStroke(1.dp, p.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("🎨 สไตล์ห้องโดยสาร (Cockpit Theme Style)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            Text(
                                if (p.forcesDarkAtmosphere) "โทนมืดเฉพาะสไตล์ (ล็อกพื้นหลังเข้มเพื่อให้แสงนีออน/คาร์บอน/ทองสมจริง)"
                                else "สไตล์ M3 Minimal และ Aero Glass รองรับปรับโหมดสว่าง/มืดได้",
                                fontSize = 10.5.sp,
                                color = p.textMuted
                            )
                        }
                        if (!p.forcesDarkAtmosphere) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ThemeBrightnessMode.values().forEach { bm ->
                                    FilterChip(
                                        selected = brightnessMode == bm,
                                        onClick = { controller.setThemeBrightnessMode(bm) },
                                        label = { Text(bm.labelTh, maxLines = 1, softWrap = false, fontSize = 11.5.sp) }
                                    )
                                }
                            }
                        }
                    }

                    ThemeArchitectureGallery(
                        selected = ownerProfile.themeSwatch,
                        isDark = p.isDark,
                        columns = 3,
                        p = p,
                        onSelect = { controller.setThemeSwatch(it) }
                    )
                }
            }

            // Section 3: Account, Connectivity & Tariff
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsTileCard(
                    modifier = Modifier.weight(1f),
                    title = "บัญชีรถ GAC",
                    subtitle = when (vehicle.gacSessionState) {
                        "connected" -> "เชื่อมต่อรถแล้ว"
                        "auth_expired" -> "กรุณายืนยันบัญชีใหม่"
                        else -> "ยังไม่ได้เชื่อมต่อบัญชี"
                    },
                    accent = if (vehicle.gacSessionState == "auth_expired") p.error else p.primary,
                    p = p,
                    onClick = { controller.openDialog(ActiveDialog.GAC_LOGIN) }
                )
                val friendlyNetSubtitle = if (network.online) {
                    val kind = when (network.transport.lowercase(Locale.US)) {
                        "wifi" -> "Wi-Fi"
                        "cellular" -> network.cellularGen.ifBlank { "4G/5G" }
                        "ethernet" -> "สายแลน"
                        else -> "เชื่อมต่อแล้ว"
                    }
                    if (network.networkName.isNotBlank()) "$kind · ${network.networkName}" else kind
                } else {
                    "ไม่ได้เชื่อมต่อ"
                }
                SettingsTileCard(
                    modifier = Modifier.weight(1f),
                    title = "เครือข่าย & ซิงค์",
                    subtitle = friendlyNetSubtitle,
                    accent = if (network.online) p.success else p.warning,
                    p = p,
                    onClick = { controller.openDialog(ActiveDialog.NETWORK_SWITCHER) }
                )
                SettingsTileCard(
                    modifier = Modifier.weight(1f),
                    title = "เรทค่าไฟทริป",
                    subtitle = "${tariff.modeLabel} (${String.format(Locale.US, "%.2f", tariff.rateBahtPerKwh)} ฿)",
                    accent = p.primary,
                    p = p,
                    onClick = { controller.openDialog(ActiveDialog.TARIFF_SETTINGS) }
                )
            }

            // Section 4: System, App Updater & Permissions
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsTileCard(
                    modifier = Modifier.weight(1f),
                    title = "อัปเดตแอป",
                    subtitle = "เวอร์ชัน ${updater.currentVersion}" + if (updater.hasUpdate) " • มีอัปเดตใหม่!" else " (ล่าสุด)",
                    accent = if (updater.hasUpdate) p.success else p.primary,
                    p = p,
                    onClick = { controller.openDialog(ActiveDialog.GIT_UPDATER) }
                )
                SettingsTileCard(
                    modifier = Modifier.weight(1f),
                    title = "สิทธิ์การใช้งาน",
                    subtitle = "ตั้งค่าแล้ว $grantedCount/${wizardSteps.size} รายการ",
                    accent = if (grantedCount == wizardSteps.size && wizardSteps.isNotEmpty()) p.success else p.warning,
                    p = p,
                    onClick = { controller.openDialog(ActiveDialog.SETUP_WIZARD) }
                )
                SettingsTileCard(
                    modifier = Modifier.weight(1f),
                    title = "ดูแลระบบ & สำรองค่า",
                    subtitle = "กลับหน้าหลัก / แก้แอปค้าง / สำรองค่า",
                    accent = p.primary,
                    p = p,
                    onClick = { controller.openDialog(ActiveDialog.SYSTEM_TOOLS) }
                )
            }

            // Section 5: User Feedback & Bug Reporting
            val fb by controller.feedback.collectAsState()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (fb.hasCrashReport) p.errorContainer.copy(alpha = 0.6f) else p.surfaceHigh,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (fb.hasCrashReport) p.error.copy(alpha = 0.7f) else p.outline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (fb.hasCrashReport) "🚨 ตรวจพบข้อผิดพลาดครั้งก่อน" else "💬 ข้อเสนอแนะ & แจ้งปัญหาการใช้งาน",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (fb.hasCrashReport) p.error else p.textPrimary
                        )
                        Text(
                            when {
                                fb.hasCrashReport -> "แตะเพื่อส่งข้อมูลข้อผิดพลาดให้ทีมพัฒนาช่วยแก้ไข (ตัดข้อมูลส่วนตัวออกอัตโนมัติ)"
                                fb.queuedCount > 0 -> "มีรายงานรอส่งอัตโนมัติ ${fb.queuedCount} รายการ • แตะเพื่อดูหรือส่งเพิ่ม"
                                else -> "แนะนำฟีเจอร์ ติชม หรือส่งข้อมูลเมื่อพบปัญหาบนกล่อง AI Box"
                            },
                            fontSize = 11.sp,
                            color = p.textSecondary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(onClick = { controller.openDialog(ActiveDialog.FEEDBACK_REPORT) }) {
                        Text("ส่งความคิดเห็น / แจ้งปัญหา", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeArchitectureGallery(
    selected: CockpitThemeSwatch,
    isDark: Boolean,
    columns: Int,
    p: CockpitPalette,
    onSelect: (CockpitThemeSwatch) -> Unit
) {
    val rows = CockpitThemeSwatch.values().toList().chunked(columns)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { sw ->
                    ThemeArchitectureCard(
                        modifier = Modifier.weight(1f),
                        sw = sw,
                        selected = selected == sw,
                        isDark = isDark,
                        p = p,
                        onClick = { onSelect(sw) }
                    )
                }
                repeat((columns - rowItems.size).coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ThemeArchitectureCard(
    modifier: Modifier,
    sw: CockpitThemeSwatch,
    selected: Boolean,
    isDark: Boolean,
    p: CockpitPalette,
    onClick: () -> Unit
) {
    val cardShape = when (sw) {
        CockpitThemeSwatch.SPORT_TRACK -> CutCornerShape(10.dp)
        CockpitThemeSwatch.CYBER_NEON -> RoundedCornerShape(10.dp)
        CockpitThemeSwatch.LUXURY_EXECUTIVE -> RoundedCornerShape(9.dp)
        CockpitThemeSwatch.AERO_GLASS -> RoundedCornerShape(16.dp)
        else -> RoundedCornerShape(12.dp)
    }
    val previewBg: Brush = when (sw) {
        CockpitThemeSwatch.CYBER_NEON -> Brush.linearGradient(listOf(Color(0xFF02040A), Color(0xFF06253D), Color(0xFF031324)))
        CockpitThemeSwatch.LUXURY_EXECUTIVE -> Brush.linearGradient(listOf(Color(0xFF14100C), Color(0xFF281F12), Color(0xFF0A0806)))
        CockpitThemeSwatch.SPORT_TRACK -> Brush.linearGradient(listOf(Color(0xFF0B0E14), Color(0xFF191F2A), Color(0xFF2C100C)))
        CockpitThemeSwatch.AERO_GLASS -> Brush.linearGradient(
            if (isDark) listOf(Color(0xFF081B33), Color(0xFF1C2957), Color(0xFF09322C))
            else listOf(Color(0xFFC6E9FA), Color(0xFFDCE4FD), Color(0xFFD1FAE5))
        )
        CockpitThemeSwatch.M3_MINIMAL -> Brush.linearGradient(
            if (isDark) listOf(Color(0xFF121215), Color(0xFF18181B)) else listOf(Color(0xFFFFFFFF), Color(0xFFF4F4F5))
        )
        CockpitThemeSwatch.AUTO_MODEL -> Brush.linearGradient(listOf(Color(0xFF0A192F), Color(0xFF1D3557)))
    }
    val c1 = Color(sw.previewHexDark)
    val c2 = Color(sw.previewHexLight)
    val onPreview = if ((sw == CockpitThemeSwatch.M3_MINIMAL || sw == CockpitThemeSwatch.AERO_GLASS) && !isDark) Color(0xFF0F172A) else Color(0xFFF8FAFC)

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(previewBg)
            .border(
                width = if (selected) 2.dp else 1.dp,
                brush = Brush.linearGradient(listOf(if (selected) c1 else c1.copy(alpha = 0.45f), if (selected) c2 else p.outline)),
                shape = cardShape
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(16.dp, 5.dp).clip(RoundedCornerShape(99.dp)).background(c1))
                Box(modifier = Modifier.size(10.dp, 5.dp).clip(RoundedCornerShape(99.dp)).background(c2))
            }
            if (selected) {
                Text("✓ ใช้อยู่", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = c1)
            }
        }
        Text(
            sw.labelTh,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = onPreview,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            sw.subtitleTh,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            color = onPreview.copy(alpha = 0.72f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsTileCard(
    modifier: Modifier,
    title: String,
    subtitle: String,
    accent: Color,
    p: CockpitPalette,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = p.surfaceHigh,
        border = androidx.compose.foundation.BorderStroke(1.dp, p.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(accent))
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(subtitle, fontSize = 11.sp, color = p.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ==================== 13. EV CHARGING TIME CALCULATOR & DIRECT GAC SCHEDULE ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChargingPlannerDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val vehicle by controller.vehicle.collectAsState()
    val planner by controller.chargingPlanner.collectAsState()
    val ownerProfile by controller.ownerProfile.collectAsState()
    val tariff by controller.tariff.collectAsState()
    val brand = remember(ownerProfile.modelId) { GacVehicleCatalog.byId(ownerProfile.modelId) }

    val hasLivePower = vehicle.isCharging && vehicle.chargePowerKw >= 0.5
    val useLive = planner.useLiveCarPower && hasLivePower
    val effectiveKw = if (useLive) vehicle.chargePowerKw else planner.chargerKw
    val (startH, startM) = resolveChargingStartClock(planner)
    val plan = computeChargingPlan(
        currentSocPct = vehicle.socPct,
        targetSocPct = planner.targetSocPct,
        batteryCapacityKwh = brand.batteryCapacityKwh,
        chargerKw = effectiveKw,
        useLiveCarPower = useLive,
        includeObcLoss = planner.includeObcLoss,
        startHour = startH,
        startMinute = startM,
        tariffRateBahtPerKwh = tariff.rateBahtPerKwh
    )

    val currentScheduleLabel = when (vehicle.chargingMode) {
        "free" -> "ชาร์จทันที (Free Mode)"
        "once" -> if (vehicle.chargeWindowStart.isNotBlank() && vehicle.chargeWindowStop.isNotBlank()) {
            "ตั้งเวลาครั้งเดียว (${vehicle.chargeWindowStart}–${vehicle.chargeWindowStop} น.)"
        } else {
            "โหมดตั้งเวลาครั้งเดียว (ยังไม่ได้ระบุช่วงเวลา)"
        }
        "loop" -> if (vehicle.chargeWindowStart.isNotBlank() && vehicle.chargeWindowStop.isNotBlank()) {
            "ตั้งซ้ำ (${vehicle.chargeWindowStart}–${vehicle.chargeWindowStop} น.)"
        } else {
            "โหมดตั้งซ้ำตามตาราง"
        }
        else -> if (vehicle.isCloudConnected) "รอข้อมูลตารางจากรถ" else "โหมดตัวอย่าง"
    }

    val tabStyle = TextStyle(fontFeatureSettings = "tnum")

    CockpitDialogShell(
        title = "⚡ คำนวณเวลาชาร์จจริง & ตั้งเวลาลงรถ",
        subtitle = "คำนวณเวลาหยุดชาร์จจากแบตเตอรี่ล่าสุด และสั่งตั้งเวลาชาร์จไฟบ้านอัตโนมัติ",
        widthFraction = 0.86f,
        maxHeightDp = 660,
        onDismiss = controller::closeDialogs
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT COLUMN: Controls (52%)
            Column(
                modifier = Modifier
                    .weight(0.52f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Current Battery Strip
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = p.surfaceHigh,
                    border = androidx.compose.foundation.BorderStroke(1.dp, p.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "แบตปัจจุบัน ${String.format(Locale.US, "%.1f", vehicle.socPct)}% (${vehicle.rangeKm} กม.)",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = p.textPrimary,
                                style = tabStyle
                            )
                            Text(
                                "${brand.displayName} • ความจุ ${String.format(Locale.US, "%.1f", brand.batteryCapacityKwh)} kWh" +
                                    if (vehicle.isCharging) " • ⚡ กำลังชาร์จ ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)} kW" else "",
                                fontSize = 10.5.sp,
                                color = if (vehicle.isCharging) p.success else p.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (vehicle.isCloudConnected) {
                            IconButton(
                                onClick = { controller.fetchGacVehicleStatusNow() },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "ซิงค์แบตล่าสุด", tint = p.primary, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }

                // Target SoC Selector
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.surfaceHigh)
                        .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("1. เป้าหมาย % แบตเตอรี่", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                        Text(
                            "${planner.targetSocPct}%",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = p.primary,
                            style = tabStyle
                        )
                    }
                    Slider(
                        value = planner.targetSocPct.toFloat(),
                        onValueChange = { controller.updateChargingTargetSoc(it.roundToInt()) },
                        valueRange = 50f..100f,
                        steps = 49
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(80, 85, 90, 95, 100).forEach { pct ->
                            FilterChip(
                                selected = planner.targetSocPct == pct,
                                onClick = { controller.updateChargingTargetSoc(pct) },
                                label = { Text("$pct%", style = tabStyle, maxLines = 1, softWrap = false, fontSize = 11.5.sp) }
                            )
                        }
                    }
                }

                // Charger Power Selector
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.surfaceHigh)
                        .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("2. กำลังไฟตู้ชาร์จ (kW)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = { controller.updateChargingPowerKw((effectiveKw - 0.5).coerceAtLeast(1.0), useLive = false) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) { Text("-0.5", fontSize = 11.sp, style = tabStyle) }
                            Text(
                                "${String.format(Locale.US, "%.1f", effectiveKw)} kW",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = p.primary,
                                style = tabStyle
                            )
                            OutlinedButton(
                                onClick = { controller.updateChargingPowerKw((effectiveKw + 0.5).coerceAtMost(250.0), useLive = false) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) { Text("+0.5", fontSize = 11.sp, style = tabStyle) }
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(2.2, 3.5, 7.0, 11.0).forEach { kw ->
                            FilterChip(
                                selected = !useLive && (planner.chargerKw - kw).absoluteValue < 0.05,
                                onClick = { controller.updateChargingPowerKw(kw, useLive = false) },
                                label = { Text("${String.format(Locale.US, "%.1f", kw)} kW", style = tabStyle, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                            )
                        }
                        if (hasLivePower) {
                            FilterChip(
                                selected = useLive,
                                onClick = { controller.updateChargingPowerKw(vehicle.chargePowerKw, useLive = true) },
                                label = { Text("⚡ สด ${String.format(Locale.US, "%.1f", vehicle.chargePowerKw)} kW", style = tabStyle, fontSize = 11.sp, maxLines = 1, softWrap = false) }
                            )
                        }
                        FilterChip(
                            selected = planner.includeObcLoss && !useLive,
                            enabled = !useLive,
                            onClick = { controller.setChargingIncludeObcLoss(!planner.includeObcLoss) },
                            label = { Text("คิดสูญเสีย AC 8%", fontSize = 10.5.sp, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                // Start Time Selector
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(p.surfaceHigh)
                        .border(1.dp, p.outline, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("3. เวลาเริ่มชาร์จ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = planner.startMode == "now",
                            onClick = { controller.setChargingStartMode("now") },
                            label = { Text("เริ่มทันที", fontSize = 11.5.sp, maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = planner.startMode == "tou_22",
                            onClick = { controller.setChargingStartMode("tou_22") },
                            label = { Text("🌙 TOU 22:00", fontSize = 11.5.sp, maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = planner.startMode == "custom",
                            onClick = { controller.setChargingStartMode("custom") },
                            label = { Text("กำหนดเอง", fontSize = 11.5.sp, maxLines = 1, softWrap = false) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { controller.adjustChargingCustomStart(-15) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(34.dp)
                        ) { Text("-15น.", fontSize = 11.sp, style = tabStyle) }
                        OutlinedButton(
                            onClick = { controller.adjustChargingCustomStart(-5) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(34.dp)
                        ) { Text("-5น.", fontSize = 11.sp, style = tabStyle) }
                        Text(
                            "${plan.startHHmm} น.",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = p.textPrimary,
                            style = tabStyle,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        OutlinedButton(
                            onClick = { controller.adjustChargingCustomStart(5) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(34.dp)
                        ) { Text("+5น.", fontSize = 11.sp, style = tabStyle) }
                        OutlinedButton(
                            onClick = { controller.adjustChargingCustomStart(15) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.height(34.dp)
                        ) { Text("+15น.", fontSize = 11.sp, style = tabStyle) }
                    }
                }
            }

            // RIGHT COLUMN: Hero Stop Time Result & Direct GAC Cloud Schedule (48%)
            Column(
                modifier = Modifier
                    .weight(0.48f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Hero Result Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.primaryContainer.copy(alpha = if (p.isDark) 0.42f else 0.72f),
                    border = androidx.compose.foundation.BorderStroke(1.4.dp, p.primary.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            if (plan.totalMinutes > 0) "เวลาหยุดชาร์จที่แนะนำ" else "สถานะเป้าหมาย",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.primary
                        )
                        if (plan.totalMinutes > 0) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "${plan.stopHHmm} น.",
                                    fontSize = 36.sp,
                                    lineHeight = 38.sp,
                                    fontWeight = FontWeight.Black,
                                    color = p.textPrimary,
                                    style = tabStyle
                                )
                                if (plan.crossesMidnight) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = p.warningContainer,
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    ) {
                                        Text(
                                            "พรุ่งนี้",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = p.warning,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                "ช่วงเวลา ${plan.startHHmm} → ${plan.stopHHmm} น. • ใช้เวลา ${plan.durationLabel}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = p.textPrimary,
                                style = tabStyle
                            )
                        } else {
                            Text(
                                "แบตถึงเป้าหมายแล้ว ✅",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = p.success
                            )
                        }

                        HorizontalDivider(color = p.primary.copy(alpha = 0.25f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("พลังงานที่เติม", fontSize = 10.sp, color = p.textSecondary)
                                Text(
                                    "+${String.format(Locale.US, "%.1f", plan.deltaSocPct)}% (+${String.format(Locale.US, "%.1f", plan.energyToBatteryKwh)} kWh)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.textPrimary,
                                    style = tabStyle
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ค่าไฟโดยประมาณ (${tariff.modeLabel})", fontSize = 10.sp, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "💰 ${String.format(Locale.US, "%.2f", plan.estimatedCostBaht)} บาท",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.success,
                                    style = tabStyle
                                )
                            }
                        }

                        Text(
                            buildString {
                                append("ใช้ไฟจากตู้ ~${String.format(Locale.US, "%.1f", plan.gridEnergyKwh)} kWh ")
                                append("(กำลังสุทธิ ${String.format(Locale.US, "%.2f", plan.effectiveBatteryKw)} kW)")
                                if (plan.taperMinutes > 0) append(" • รวมชะลอท้าย ${plan.taperMinutes} นาที")
                                if (vehicle.isCharging && vehicle.chargeRemainMin > 0) {
                                    append("\nรถแจ้งเหลือชาร์จอีก ~${vehicle.chargeRemainMin} นาที (ถึงขีดจำกัดรถ)")
                                }
                            },
                            fontSize = 10.5.sp,
                            color = p.textSecondary,
                            style = tabStyle
                        )
                    }
                }

                // Direct GAC Cloud Scheduling Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = p.surfaceHigh,
                    border = androidx.compose.foundation.BorderStroke(1.dp, p.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "ตั้งเวลาชาร์จไปยังรถโดยตรง",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textPrimary
                        )
                        Text(
                            "สถานะตารางบนรถ: $currentScheduleLabel",
                            fontSize = 11.sp,
                            color = p.textSecondary,
                            style = tabStyle
                        )
                        Text(
                            "หมายเหตุ: ระบบจะตั้งช่วงเวลาเริ่ม–หยุดชาร์จไฟบ้าน (AC) ให้อัตโนมัติตามเวลาที่คำนวณ (สำหรับตู้ชาร์จเร็ว DC รถจะชาร์จทันที)",
                            fontSize = 10.sp,
                            color = p.textMuted
                        )

                        if (vehicle.isCloudConnected) {
                            Button(
                                onClick = { controller.applyCalculatedChargeSchedule(loopDaily = false) },
                                enabled = !planner.sending && plan.totalMinutes > 0,
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    if (planner.sending) "กำลังส่งคำสั่ง..." else "📅 ตั้งเวลาชาร์จนี้ลงรถ (ครั้งเดียว)",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { controller.applyCalculatedChargeSchedule(loopDaily = true) },
                                    enabled = !planner.sending && plan.totalMinutes > 0,
                                    modifier = Modifier.weight(1f).height(40.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("🔁 ตั้งซ้ำทุกวัน", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(
                                    onClick = { controller.setChargeNowOnVehicle() },
                                    enabled = !planner.sending,
                                    modifier = Modifier.weight(1f).height(40.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("⚡ ชาร์จทันที", fontSize = 12.sp, maxLines = 1, softWrap = false)
                                }
                            }
                        } else {
                            Button(
                                onClick = { controller.openDialog(ActiveDialog.GAC_LOGIN) },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("🔑 เข้าสู่ระบบบัญชีรถเพื่อสั่งตั้งเวลา", maxLines = 1, softWrap = false)
                            }
                        }

                        if (planner.statusMessage.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (planner.isError) p.errorContainer else p.successContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    planner.statusMessage,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (planner.isError) p.error else p.success,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== 14. USER FEEDBACK, BUG REPORT & CRASH DIAGNOSTICS ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedbackReportDialog(controller: CockpitController) {
    val p = LocalCockpitPalette.current
    val fb by controller.feedback.collectAsState()
    val ownerProfile by controller.ownerProfile.collectAsState()
    val brand = remember(ownerProfile.modelId) { GacVehicleCatalog.byId(ownerProfile.modelId) }
    val diagPreview = remember(fb.includeDiagnostics, fb.recentErrorCount, fb.hasCrashReport) {
        controller.buildSanitizedDiagnosticsSummary()
    }

    CockpitDialogShell(
        title = "💬 ข้อเสนอแนะ & แจ้งปัญหาการใช้งาน",
        subtitle = "ส่งตรงถึงทีมพัฒนาได้ทันที ไม่ต้องล็อกอินอีเมลหรือบัญชีอื่น",
        widthFraction = 0.86f,
        maxHeightDp = 660,
        onDismiss = controller::closeDialogs
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // LEFT COLUMN (56%): Form Controls
            Column(
                modifier = Modifier
                    .weight(0.56f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("1) เลือกประเภทเรื่อง", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.primary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val cats = buildList {
                        add("feature" to "💡 ข้อเสนอแนะ")
                        add("bug" to "🐛 แจ้งปัญหา")
                        add("review" to "⭐ รีวิว")
                        if (fb.hasCrashReport) add("crash" to "🚨 รายงานแอปเด้ง")
                    }
                    cats.forEach { (id, label) ->
                        FilterChip(
                            selected = fb.category == id,
                            onClick = { controller.updateFeedbackCategory(id) },
                            label = { Text(label, maxLines = 1, softWrap = false, fontSize = 11.5.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("2) ความพึงพอใจโดยรวม", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        (1..5).forEach { star ->
                            IconButton(
                                onClick = { controller.updateFeedbackRating(star) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (star <= fb.rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = "$star ดาว",
                                    tint = if (star <= fb.rating) Color(0xFFF5C84C) else p.textMuted,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }

                Text("หัวข้อยอดนิยม (แตะเพื่อเติมข้อความอัตโนมัติ):", fontSize = 11.sp, color = p.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("ล็อกอิน GAC", "แบ่ง 2 หน้าจอ", "เพลง Spotify/YT", "การชาร์จ/ทริป", "หน้าจอ/ธีม").forEach { tag ->
                        AssistChip(
                            onClick = { controller.appendFeedbackQuickTag(tag) },
                            label = { Text("+ $tag", fontSize = 11.sp, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                OutlinedTextField(
                    value = fb.message,
                    onValueChange = controller::updateFeedbackMessage,
                    label = { Text("รายละเอียดข้อเสนอแนะหรือปัญหาที่พบ") },
                    placeholder = { Text("เช่น กดปุ่มไหนแล้วเกิดอะไร หรืออยากให้เพิ่มฟีเจอร์อะไร...") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = fb.contact,
                    onValueChange = controller::updateFeedbackContact,
                    label = { Text("ช่องทางติดต่อกลับ (ไม่บังคับ)") },
                    placeholder = { Text("LINE ID / เบอร์โทร / อีเมล") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // RIGHT COLUMN (44%): Crash Banner, Privacy-Safe Diagnostics & Submit
            Column(
                modifier = Modifier
                    .weight(0.44f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (fb.hasCrashReport) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = p.errorContainer,
                        border = androidx.compose.foundation.BorderStroke(1.dp, p.error.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("🚨 ตรวจพบแอปปิดตัวผิดปกติ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.error)
                                TextButton(
                                    onClick = { controller.clearStoredCrashReport() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) { Text("ล้างประวัติ", fontSize = 10.5.sp) }
                            }
                            Text(
                                fb.crashSummary,
                                fontSize = 10.5.sp,
                                color = p.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = p.surfaceHigh,
                    border = androidx.compose.foundation.BorderStroke(1.dp, p.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("แนบข้อมูลรุ่นกล่อง & บันทึกปัญหา", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                                Text(
                                    "${brand.displayName} • ข้อผิดพลาดล่าสุด ${fb.recentErrorCount} รายการ",
                                    fontSize = 10.5.sp,
                                    color = p.textSecondary
                                )
                            }
                            Switch(
                                checked = fb.includeDiagnostics,
                                onCheckedChange = controller::setFeedbackIncludeDiagnostics
                            )
                        }
                        if (fb.includeDiagnostics) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = p.surfaceLowest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    diagPreview,
                                    fontSize = 9.5.sp,
                                    lineHeight = 13.5.sp,
                                    color = p.textSecondary,
                                    maxLines = 8,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(9.dp)
                                )
                            }
                        }
                        Text(
                            "🔒 ไม่ส่งเบอร์โทร รหัสผ่าน ทะเบียนรถ หรือเลขตัวถัง (VIN)",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = p.success
                        )
                    }
                }

                if (fb.queuedCount > 0) {
                    Text(
                        "มีรายงานรอส่งอัตโนมัติในเครื่อง ${fb.queuedCount} รายการ",
                        fontSize = 11.sp,
                        color = p.warning
                    )
                }

                Button(
                    onClick = { controller.submitUserFeedback() },
                    enabled = !fb.sending,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        if (fb.sending) "กำลังส่งข้อความ..." else "📨 ส่งถึงทีมพัฒนา",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OutlinedButton(
                    onClick = { controller.copyFeedbackReportToClipboard() },
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("📋 คัดลอกข้อความรายงาน", fontSize = 12.sp, maxLines = 1, softWrap = false)
                }

                if (fb.statusMessage.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (fb.isError) p.errorContainer else p.successContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            fb.statusMessage,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (fb.isError) p.error else p.success,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}
