package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.ClinicDatabase
import com.example.data.ClinicPrefs
import com.example.data.ClinicReport
import com.example.data.ClinicRepository
import com.example.data.ClinicSettings
import com.example.data.ClinicSyncClient
import com.example.data.ClinicToken
import com.example.data.ReportStatus
import com.example.data.SyncMetaEntity
import com.example.data.SyncState
import com.example.data.TokenPriority
import com.example.data.TokenStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class QueueFilter { ALL, WAITING, CALLED, DONE }
enum class ReportFilter { ALL, PENDING, PROCESSING, READY, DELIVERED }

data class ClinicUiState(
    val tokens: List<ClinicToken> = emptyList(),
    val reports: List<ClinicReport> = emptyList(),
    val syncMeta: SyncMetaEntity = SyncMetaEntity(),
    val settings: ClinicSettings = ClinicSettings(),
    val syncState: SyncState = SyncState.Idle,
    val queueFilter: QueueFilter = QueueFilter.ALL,
    val reportFilter: ReportFilter = ReportFilter.ALL,
    val tokenQuery: String = "",
    val reportQuery: String = "",
) {
    val activeCalledToken: ClinicToken?
        get() = tokens.filter { it.status == TokenStatus.CALLED }.maxByOrNull { it.updatedAt }

    val waitingCount: Int get() = tokens.count { it.status == TokenStatus.WAITING }
    val calledCount: Int get() = tokens.count { it.status == TokenStatus.CALLED }
    val doneCount: Int get() = tokens.count { it.status == TokenStatus.DONE }
    val urgentWaitingCount: Int get() = tokens.count {
        it.status == TokenStatus.WAITING && it.priority == TokenPriority.URGENT
    }

    val pendingReportsCount: Int get() = reports.count { it.status == ReportStatus.PENDING }
    val processingReportsCount: Int get() = reports.count { it.status == ReportStatus.PROCESSING }
    val readyReportsCount: Int get() = reports.count { it.status == ReportStatus.READY }
    val deliveredReportsCount: Int get() = reports.count { it.status == ReportStatus.DELIVERED }

    val filteredTokens: List<ClinicToken>
        get() {
            val q = tokenQuery.trim().lowercase()
            return tokens
                .filter { token ->
                    when (queueFilter) {
                        QueueFilter.ALL -> true
                        QueueFilter.WAITING -> token.status == TokenStatus.WAITING
                        QueueFilter.CALLED -> token.status == TokenStatus.CALLED
                        QueueFilter.DONE -> token.status == TokenStatus.DONE || token.status == TokenStatus.CANCELLED
                    }
                }
                .filter { token ->
                    q.isEmpty() ||
                        token.patientName.lowercase().contains(q) ||
                        token.number.lowercase().contains(q) ||
                        token.phone.lowercase().contains(q) ||
                        token.department.lowercase().contains(q) ||
                        token.doctor.lowercase().contains(q)
                }
                .sortedWith(
                    compareBy<ClinicToken> {
                        when (it.status) {
                            TokenStatus.CALLED -> 0
                            TokenStatus.WAITING -> 1
                            TokenStatus.DONE -> 2
                            TokenStatus.CANCELLED -> 3
                        }
                    }
                        .thenByDescending { it.priority == TokenPriority.URGENT && it.status == TokenStatus.WAITING }
                        .thenBy { it.createdAt }
                        .thenBy { it.id }
                )
        }

    val filteredReports: List<ClinicReport>
        get() {
            val q = reportQuery.trim().lowercase()
            return reports
                .filter { report ->
                    when (reportFilter) {
                        ReportFilter.ALL -> true
                        ReportFilter.PENDING -> report.status == ReportStatus.PENDING
                        ReportFilter.PROCESSING -> report.status == ReportStatus.PROCESSING
                        ReportFilter.READY -> report.status == ReportStatus.READY
                        ReportFilter.DELIVERED -> report.status == ReportStatus.DELIVERED
                    }
                }
                .filter { report ->
                    q.isEmpty() ||
                        report.id.toString().contains(q) ||
                        "r-${report.id}".contains(q) ||
                        report.patientName.lowercase().contains(q) ||
                        report.testName.lowercase().contains(q) ||
                        report.phone.lowercase().contains(q) ||
                        report.tokenRef.lowercase().contains(q)
                }
        }
}

class ClinicViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = ClinicPrefs(application)
    private val db = ClinicDatabase.getInstance(application)
    private val repository = ClinicRepository(db.clinicDao(), ClinicSyncClient())

    private val settingsFlow = MutableStateFlow(prefs.load())
    private val syncStateFlow = MutableStateFlow<SyncState>(SyncState.Idle)
    private val queueFilterFlow = MutableStateFlow(QueueFilter.ALL)
    private val reportFilterFlow = MutableStateFlow(ReportFilter.ALL)
    private val tokenQueryFlow = MutableStateFlow("")
    private val reportQueryFlow = MutableStateFlow("")

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _exportJsonEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val exportJsonEvent: SharedFlow<String> = _exportJsonEvent.asSharedFlow()

    private var autoSyncJob: Job? = null

    val uiState: StateFlow<ClinicUiState> = combine(
        combine(
            repository.tokensFlow,
            repository.reportsFlow,
            repository.syncMetaFlow,
        ) { tokens, reports, meta -> Triple(tokens, reports, meta) },
        combine(
            settingsFlow,
            syncStateFlow,
            queueFilterFlow,
            reportFilterFlow,
            combine(tokenQueryFlow, reportQueryFlow) { tq, rq -> tq to rq },
        ) { settings, sync, qf, rf, queries ->
            UiControls(settings, sync, qf, rf, queries.first, queries.second)
        },
    ) { (tokens, reports, meta), controls ->
        ClinicUiState(
            tokens = tokens,
            reports = reports,
            syncMeta = meta,
            settings = controls.settings,
            syncState = controls.syncState,
            queueFilter = controls.queueFilter,
            reportFilter = controls.reportFilter,
            tokenQuery = controls.tokenQuery,
            reportQuery = controls.reportQuery,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ClinicUiState(settings = prefs.load()),
    )

    private data class UiControls(
        val settings: ClinicSettings,
        val syncState: SyncState,
        val queueFilter: QueueFilter,
        val reportFilter: ReportFilter,
        val tokenQuery: String,
        val reportQuery: String,
    )

    fun setQueueFilter(filter: QueueFilter) {
        queueFilterFlow.value = filter
    }

    fun setReportFilter(filter: ReportFilter) {
        reportFilterFlow.value = filter
    }

    fun setTokenQuery(query: String) {
        tokenQueryFlow.value = query
    }

    fun setReportQuery(query: String) {
        reportQueryFlow.value = query
    }

    fun setLanguage(language: AppLanguage) {
        prefs.setLanguage(language)
        settingsFlow.value = settingsFlow.value.copy(language = language)
    }

    fun saveSettings(
        serverUrl: String,
        serverPassword: String,
        autoSync: Boolean,
        defaultDepartment: String,
    ) {
        val updated = settingsFlow.value.copy(
            serverUrl = serverUrl.trim(),
            serverPassword = serverPassword,
            autoSync = autoSync,
            defaultDepartment = defaultDepartment.trim().ifBlank { "General" },
        )
        prefs.save(updated)
        settingsFlow.value = updated
        _events.tryEmit(
            if (updated.language == AppLanguage.BN) "সেটিংস সংরক্ষণ করা হয়েছে"
            else "Server settings saved"
        )
    }

    fun addToken(
        patientName: String,
        age: String,
        phone: String,
        department: String,
        doctor: String,
        priority: TokenPriority,
        notes: String,
    ) {
        viewModelScope.launch {
            val created = repository.addToken(
                patientName = patientName,
                age = age,
                phone = phone,
                department = department,
                doctor = doctor,
                priority = priority,
                notes = notes,
            )
            _events.tryEmit("Token #${created.number} issued for ${created.patientName}")
            scheduleAutoSync()
        }
    }

    fun updateToken(token: ClinicToken) {
        viewModelScope.launch {
            repository.updateToken(token)
            _events.tryEmit("Token #${token.number} updated")
            scheduleAutoSync()
        }
    }

    fun setTokenStatus(token: ClinicToken, status: TokenStatus) {
        viewModelScope.launch {
            repository.setTokenStatus(token, status)
            scheduleAutoSync()
        }
    }

    fun callNextToken() {
        viewModelScope.launch {
            val next = repository.callNextToken()
            if (next != null) {
                _events.tryEmit("Calling token #${next.number} — ${next.patientName}")
                scheduleAutoSync()
            } else {
                _events.tryEmit(
                    if (settingsFlow.value.language == AppLanguage.BN) "অপেক্ষায় কোনো রোগী নেই"
                    else "No waiting tokens in queue"
                )
            }
        }
    }

    fun deleteToken(token: ClinicToken) {
        viewModelScope.launch {
            repository.deleteToken(token.id)
            _events.tryEmit("Token #${token.number} removed")
            scheduleAutoSync()
        }
    }

    fun clearAllTokens() {
        viewModelScope.launch {
            repository.resetQueueTokens()
            _events.tryEmit(
                if (settingsFlow.value.language == AppLanguage.BN) "আজকের টোকেন মুছে ফেলা হয়েছে"
                else "Queue cleared"
            )
            scheduleAutoSync()
        }
    }

    fun addReport(
        patientName: String,
        phone: String,
        testName: String,
        tokenRef: String,
        status: ReportStatus,
        resultSummary: String,
    ) {
        viewModelScope.launch {
            val created = repository.addReport(
                patientName = patientName,
                phone = phone,
                testName = testName,
                tokenRef = tokenRef,
                status = status,
                resultSummary = resultSummary,
            )
            _events.tryEmit("Report R-${created.id} added for ${created.patientName}")
            scheduleAutoSync()
        }
    }

    fun updateReport(report: ClinicReport) {
        viewModelScope.launch {
            repository.updateReport(report)
            _events.tryEmit("Report R-${report.id} updated")
            scheduleAutoSync()
        }
    }

    fun setReportStatus(report: ClinicReport, status: ReportStatus) {
        viewModelScope.launch {
            repository.updateReport(report.copy(status = status))
            scheduleAutoSync()
        }
    }

    fun deleteReport(report: ClinicReport) {
        viewModelScope.launch {
            repository.deleteReport(report.id)
            _events.tryEmit("Report R-${report.id} deleted")
            scheduleAutoSync()
        }
    }

    fun syncNow(
        urlOverride: String? = null,
        passwordOverride: String? = null,
    ) {
        val current = settingsFlow.value
        val url = (urlOverride ?: current.serverUrl).trim()
        val password = passwordOverride ?: current.serverPassword
        if (url.isBlank()) {
            val msg = if (current.language == AppLanguage.BN) "প্রথমে সার্ভার URL লিখুন"
            else "Enter your server URL first"
            syncStateFlow.value = SyncState.Error(msg)
            _events.tryEmit(msg)
            return
        }
        viewModelScope.launch {
            syncStateFlow.value = SyncState.Syncing
            val result = repository.syncWithServer(url, password)
            syncStateFlow.value = result
            when (result) {
                is SyncState.Success -> _events.tryEmit(result.message)
                is SyncState.ConflictResolved -> _events.tryEmit("Conflict merged & synced (v${result.ver})")
                is SyncState.Error -> _events.tryEmit(result.message)
                else -> Unit
            }
        }
    }

    fun pullFromServer(
        urlOverride: String? = null,
        passwordOverride: String? = null,
    ) {
        val current = settingsFlow.value
        val url = (urlOverride ?: current.serverUrl).trim()
        val password = passwordOverride ?: current.serverPassword
        if (url.isBlank()) {
            val msg = if (current.language == AppLanguage.BN) "প্রথমে সার্ভার URL লিখুন"
            else "Enter your server URL first"
            syncStateFlow.value = SyncState.Error(msg)
            _events.tryEmit(msg)
            return
        }
        viewModelScope.launch {
            syncStateFlow.value = SyncState.Syncing
            val result = repository.pullOnly(url, password)
            syncStateFlow.value = result
            when (result) {
                is SyncState.Success -> _events.tryEmit(result.message)
                is SyncState.Error -> _events.tryEmit(result.message)
                else -> Unit
            }
        }
    }

    fun requestExportJson() {
        viewModelScope.launch {
            val json = repository.exportJsonSnapshot()
            _exportJsonEvent.tryEmit(json)
        }
    }

    fun importJson(rawJson: String) {
        viewModelScope.launch {
            repository.importJsonSnapshot(rawJson)
                .onSuccess { payload ->
                    _events.tryEmit("Imported ${payload.tokens.size} tokens & ${payload.reports.size} reports")
                }
                .onFailure { err ->
                    _events.tryEmit("Invalid JSON: ${err.localizedMessage ?: "Parse error"}")
                }
        }
    }

    private fun scheduleAutoSync() {
        val settings = settingsFlow.value
        if (!settings.autoSync || settings.serverUrl.isBlank()) return
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            delay(800)
            syncStateFlow.value = SyncState.Syncing
            val result = repository.syncWithServer(settings.serverUrl, settings.serverPassword)
            syncStateFlow.value = result
        }
    }
}
