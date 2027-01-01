package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ClinicReport
import com.example.data.ClinicToken
import com.example.data.SyncState
import com.example.ui.components.ClinicConfirmDialog
import com.example.ui.components.HeaderSyncPill
import com.example.ui.screens.DoctorsScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SyncScreen
import com.example.ui.sheets.ImportJsonDialog
import com.example.ui.sheets.ReportEditorSheet
import com.example.ui.sheets.TokenEditorSheet
import kotlinx.coroutines.flow.collectLatest

enum class ClinicTab(
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    QUEUE(Icons.Rounded.ConfirmationNumber, Icons.Outlined.ConfirmationNumber),
    DOCTORS(Icons.Rounded.MedicalServices, Icons.Outlined.MedicalServices),
    REPORTS(Icons.Rounded.Biotech, Icons.Outlined.Biotech),
    SYNC(Icons.Rounded.CloudSync, Icons.Outlined.CloudSync),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClinicApp(viewModel: ClinicViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalClinicStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(ClinicTab.QUEUE) }
    var showTokenSheet by remember { mutableStateOf(false) }
    var editingToken by remember { mutableStateOf<ClinicToken?>(null) }
    var prefillDoctor by remember { mutableStateOf("") }
    var prefillDepartment by remember { mutableStateOf("") }
    var showReportSheet by remember { mutableStateOf(false) }
    var editingReport by remember { mutableStateOf<ClinicReport?>(null) }
    var pendingDeleteToken by remember { mutableStateOf<ClinicToken?>(null) }
    var pendingDeleteReport by remember { mutableStateOf<ClinicReport?>(null) }
    var showClearQueueDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.exportJsonEvent.collectLatest { json ->
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Zam Zam JSON", json))
            snackbarHostState.showSnackbar("Copied data.json snapshot to clipboard")
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                    navigationIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp),
                        ) {
                            HeaderSyncPill(
                                syncState = state.syncState,
                                hasServerUrl = state.settings.serverUrl.isNotBlank(),
                                dirty = state.syncMeta.dirty,
                                ver = state.syncMeta.ver,
                                onClick = { currentTab = ClinicTab.SYNC },
                            )
                        }
                    },
                    title = {
                        Text(
                            text = when (currentTab) {
                                ClinicTab.QUEUE -> strings.appTitle
                                ClinicTab.DOCTORS -> strings.navDoctors
                                ClinicTab.REPORTS -> strings.navReports
                                ClinicTab.SYNC -> strings.navSync
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    },
                    actions = {
                        if (state.settings.serverUrl.isNotBlank()) {
                            IconButton(
                                onClick = { viewModel.syncNow() },
                                enabled = state.syncState !is SyncState.Syncing,
                                modifier = Modifier.testTag("topbar_sync_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = stringResource(R.string.action_sync_now),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                    },
                )
            },
            floatingActionButton = {
                when (currentTab) {
                    ClinicTab.QUEUE -> {
                        ExtendedFloatingActionButton(
                            onClick = {
                                editingToken = null
                                prefillDoctor = ""
                                prefillDepartment = ""
                                showTokenSheet = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("fab_new_token"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_token),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.newToken, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    ClinicTab.DOCTORS -> Unit
                    ClinicTab.REPORTS -> {
                        ExtendedFloatingActionButton(
                            onClick = {
                                editingReport = null
                                showReportSheet = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("fab_new_report"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_report),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.newReport, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    ClinicTab.SYNC -> Unit
                }
            },
            bottomBar = {
                if (!useRail) {
                    Surface(tonalElevation = 3.dp) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            ClinicTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val label = when (tab) {
                                    ClinicTab.QUEUE -> strings.navQueue
                                    ClinicTab.DOCTORS -> strings.navDoctors
                                    ClinicTab.REPORTS -> strings.navReports
                                    ClinicTab.SYNC -> strings.navSync
                                }
                                val badgeCount = when (tab) {
                                    ClinicTab.QUEUE -> state.waitingCount
                                    ClinicTab.DOCTORS -> 0
                                    ClinicTab.REPORTS -> state.readyReportsCount
                                    ClinicTab.SYNC -> 0
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        if (badgeCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge { Text(badgeCount.toString()) }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = label,
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label,
                                            )
                                        }
                                    },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalArrangement = Arrangement.Start,
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.weight(0.2f))
                        ClinicTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = when (tab) {
                                ClinicTab.QUEUE -> strings.navQueue
                                ClinicTab.DOCTORS -> strings.navDoctors
                                ClinicTab.REPORTS -> strings.navReports
                                ClinicTab.SYNC -> strings.navSync
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Crossfade(targetState = currentTab, label = "clinic_tab_fade") { tab ->
                        when (tab) {
                            ClinicTab.QUEUE -> QueueScreen(
                                state = state,
                                onCallNext = viewModel::callNextToken,
                                onSetStatus = viewModel::setTokenStatus,
                                onEditToken = {
                                    editingToken = it
                                    prefillDoctor = ""
                                    prefillDepartment = ""
                                    showTokenSheet = true
                                },
                                onDeleteToken = { pendingDeleteToken = it },
                                onFilterSelected = viewModel::setQueueFilter,
                                onQueryChange = viewModel::setTokenQuery,
                                onNewToken = {
                                    editingToken = null
                                    prefillDoctor = ""
                                    prefillDepartment = ""
                                    showTokenSheet = true
                                },
                            )
                            ClinicTab.DOCTORS -> DoctorsScreen(
                                onBookDoctorToken = { doc ->
                                    editingToken = null
                                    prefillDoctor = doc.nameBn
                                    prefillDepartment = doc.departmentName
                                    showTokenSheet = true
                                },
                            )
                            ClinicTab.REPORTS -> ReportsScreen(
                                state = state,
                                onFilterSelected = viewModel::setReportFilter,
                                onQueryChange = viewModel::setReportQuery,
                                onSetStatus = viewModel::setReportStatus,
                                onEditReport = {
                                    editingReport = it
                                    showReportSheet = true
                                },
                                onDeleteReport = { pendingDeleteReport = it },
                                onNewReport = {
                                    editingReport = null
                                    showReportSheet = true
                                },
                            )
                            ClinicTab.SYNC -> SyncScreen(
                                state = state,
                                onSaveSettings = viewModel::saveSettings,
                                onSyncNow = { u, p -> viewModel.syncNow(u, p) },
                                onPullLatest = { u, p -> viewModel.pullFromServer(u, p) },
                                onLanguageChange = viewModel::setLanguage,
                                onExportJson = viewModel::requestExportJson,
                                onOpenImportJson = { showImportDialog = true },
                                onClearQueue = { showClearQueueDialog = true },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTokenSheet) {
        TokenEditorSheet(
            existing = editingToken,
            defaultDepartment = state.settings.defaultDepartment,
            prefillDoctor = prefillDoctor,
            prefillDepartment = prefillDepartment,
            onDismiss = {
                showTokenSheet = false
                editingToken = null
                prefillDoctor = ""
                prefillDepartment = ""
            },
            onSaveNew = viewModel::addToken,
            onSaveEdit = viewModel::updateToken,
        )
    }

    if (showReportSheet) {
        ReportEditorSheet(
            existing = editingReport,
            onDismiss = {
                showReportSheet = false
                editingReport = null
            },
            onSaveNew = viewModel::addReport,
            onSaveEdit = viewModel::updateReport,
        )
    }

    pendingDeleteToken?.let { token ->
        ClinicConfirmDialog(
            title = "${strings.deleteConfirmTitle} (#${token.number})",
            body = strings.deleteConfirmBody,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = { viewModel.deleteToken(token) },
            onDismiss = { pendingDeleteToken = null },
        )
    }

    pendingDeleteReport?.let { report ->
        ClinicConfirmDialog(
            title = "${strings.deleteConfirmTitle} (R-${report.id})",
            body = strings.deleteConfirmBody,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = { viewModel.deleteReport(report) },
            onDismiss = { pendingDeleteReport = null },
        )
    }

    if (showClearQueueDialog) {
        ClinicConfirmDialog(
            title = strings.clearQueue,
            body = strings.clearQueueConfirm,
            confirmLabel = strings.delete,
            cancelLabel = strings.cancel,
            onConfirm = viewModel::clearAllTokens,
            onDismiss = { showClearQueueDialog = false },
        )
    }

    if (showImportDialog) {
        ImportJsonDialog(
            onImport = viewModel::importJson,
            onDismiss = { showImportDialog = false },
        )
    }
}
