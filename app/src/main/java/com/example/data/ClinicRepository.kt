package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.max

class ClinicRepository(
    private val dao: ClinicDao,
    private val syncClient: ClinicSyncClient,
) {
    val tokensFlow: Flow<List<ClinicToken>> =
        dao.observeTokens().map { list -> list.map { it.toModel() } }

    val reportsFlow: Flow<List<ClinicReport>> =
        dao.observeReports().map { list -> list.map { it.toModel() } }

    val syncMetaFlow: Flow<SyncMetaEntity> =
        dao.observeSyncMeta().map { it ?: SyncMetaEntity() }

    private suspend fun ensureMeta(): SyncMetaEntity = dao.getSyncMeta() ?: SyncMetaEntity()

    suspend fun addToken(
        patientName: String,
        age: String,
        phone: String,
        department: String,
        doctor: String,
        priority: TokenPriority,
        notes: String,
    ): ClinicToken {
        val existing = dao.getAllTokens()
        val now = System.currentTimeMillis()
        val nextId = (existing.maxOfOrNull { it.id } ?: 0L) + 1L
        val nextNumberInt = (existing.mapNotNull { it.number.toIntOrNull() }.maxOrNull() ?: existing.size) + 1
        val token = ClinicToken(
            id = nextId,
            number = nextNumberInt.toString().padStart(3, '0'),
            patientName = patientName.trim(),
            age = age.trim(),
            phone = phone.trim(),
            department = department.trim().ifBlank { "General" },
            doctor = doctor.trim(),
            status = TokenStatus.WAITING,
            priority = priority,
            notes = notes.trim(),
            createdAt = now,
            updatedAt = now,
        )
        dao.upsertToken(token.toEntity())
        val meta = ensureMeta()
        dao.upsertSyncMeta(meta.copy(dirty = true))
        return token
    }

    suspend fun updateToken(token: ClinicToken) {
        val updated = token.copy(updatedAt = System.currentTimeMillis())
        dao.upsertToken(updated.toEntity())
        val meta = ensureMeta()
        dao.upsertSyncMeta(meta.copy(dirty = true))
    }

    suspend fun setTokenStatus(token: ClinicToken, status: TokenStatus) {
        updateToken(token.copy(status = status))
    }

    suspend fun callNextToken(): ClinicToken? {
        val all = dao.getAllTokens().map { it.toModel() }
        // Complete any currently called token only if user taps complete; calling next simply prioritizes urgent waiting first
        val next = all
            .filter { it.status == TokenStatus.WAITING }
            .sortedWith(
                compareByDescending<ClinicToken> { it.priority == TokenPriority.URGENT }
                    .thenBy { it.createdAt }
                    .thenBy { it.id }
            )
            .firstOrNull() ?: return null

        val updated = next.copy(status = TokenStatus.CALLED, updatedAt = System.currentTimeMillis())
        dao.upsertToken(updated.toEntity())
        val meta = ensureMeta()
        dao.upsertSyncMeta(meta.copy(dirty = true))
        return updated
    }

    suspend fun deleteToken(id: Long) {
        dao.deleteTokenById(id)
        val meta = ensureMeta()
        dao.upsertSyncMeta(meta.copy(dirty = true))
    }

    suspend fun resetQueueTokens() {
        dao.clearTokens()
        val meta = ensureMeta()
        dao.upsertSyncMeta(meta.copy(dirty = true))
    }

    suspend fun addReport(
        patientName: String,
        phone: String,
        testName: String,
        tokenRef: String,
        status: ReportStatus,
        resultSummary: String,
    ): ClinicReport {
        val meta = ensureMeta()
        val existingMax = dao.getAllReports().maxOfOrNull { it.id } ?: 0
        val nextRid = max(meta.rid, existingMax) + 1
        val now = System.currentTimeMillis()
        val report = ClinicReport(
            id = nextRid,
            patientName = patientName.trim(),
            phone = phone.trim(),
            testName = testName.trim(),
            tokenRef = tokenRef.trim(),
            status = status,
            resultSummary = resultSummary.trim(),
            createdAt = now,
            updatedAt = now,
        )
        dao.upsertReport(report.toEntity())
        dao.upsertSyncMeta(meta.copy(rid = nextRid, dirty = true))
        return report
    }

    suspend fun updateReport(report: ClinicReport) {
        val updated = report.copy(updatedAt = System.currentTimeMillis())
        dao.upsertReport(updated.toEntity())
        val meta = ensureMeta()
        dao.upsertSyncMeta(meta.copy(rid = max(meta.rid, report.id), dirty = true))
    }

    suspend fun deleteReport(id: Int) {
        dao.deleteReportById(id)
        val meta = ensureMeta()
        dao.upsertSyncMeta(meta.copy(dirty = true))
    }

    suspend fun exportJsonSnapshot(): String {
        val meta = ensureMeta()
        val tokens = dao.getAllTokens().map { it.toModel() }
        val reports = dao.getAllReports().map { it.toModel() }
        val maxRid = max(meta.rid, reports.maxOfOrNull { it.id } ?: 0)
        return ClinicSyncClient.encodePayload(
            ClinicServerPayload(ver = meta.ver, tokens = tokens, reports = reports, rid = maxRid)
        ).toString(2)
    }

    suspend fun importJsonSnapshot(rawJson: String): Result<ClinicServerPayload> = runCatching {
        val payload = ClinicSyncClient.parsePayload(rawJson)
        val now = System.currentTimeMillis()
        dao.replaceSnapshot(
            tokens = payload.tokens.map { it.toEntity() },
            reports = payload.reports.map { it.toEntity() },
            meta = SyncMetaEntity(
                ver = payload.ver,
                rid = payload.rid,
                lastSyncedAt = now,
                dirty = true,
            ),
        )
        payload
    }

    /**
     * Pulls latest snapshot from the Python server, merges if local has unsynced edits,
     * and pushes back using optimistic concurrency control (retries up to 3 times on HTTP 409).
     */
    suspend fun syncWithServer(serverUrl: String, password: String): SyncState {
        val meta = ensureMeta()
        val localTokens = dao.getAllTokens().map { it.toModel() }
        val localReports = dao.getAllReports().map { it.toModel() }
        val localRid = max(meta.rid, localReports.maxOfOrNull { it.id } ?: 0)

        var resolvedConflict = false
        var attempt = 0

        while (attempt < 3) {
            attempt++
            when (val fetched = syncClient.fetchData(serverUrl, password)) {
                is SyncHttpResult.Unauthorized -> return SyncState.Error(fetched.message, 401)
                is SyncHttpResult.Failure -> return SyncHttpResult.Failure(fetched.message, fetched.code)
                    .let { SyncState.Error(it.message, it.code) }
                is SyncHttpResult.Conflict -> continue
                is SyncHttpResult.Ok -> {
                    val remote = fetched.payload
                    val shouldPush = meta.dirty || (localTokens.isNotEmpty() || localReports.isNotEmpty()) &&
                        remote.tokens.isEmpty() && remote.reports.isEmpty()

                    if (!shouldPush) {
                        val now = System.currentTimeMillis()
                        dao.replaceSnapshot(
                            tokens = remote.tokens.map { it.toEntity() },
                            reports = remote.reports.map { it.toEntity() },
                            meta = SyncMetaEntity(
                                ver = remote.ver,
                                rid = max(remote.rid, localRid),
                                lastSyncedAt = now,
                                dirty = false,
                            ),
                        )
                        return SyncState.Success(
                            ver = remote.ver,
                            syncedAt = now,
                            message = "Pulled ${remote.tokens.size} tokens & ${remote.reports.size} reports",
                        )
                    }

                    // If server ver matches our last synced ver, local edits (including deletions) are authoritative
                    val mergedTokens: List<ClinicToken>
                    val mergedReports: List<ClinicReport>
                    if (remote.ver == meta.ver) {
                        mergedTokens = localTokens
                        mergedReports = localReports
                    } else {
                        mergedTokens = mergeTokens(remote.tokens, localTokens)
                        mergedReports = mergeReports(remote.reports, localReports)
                    }
                    val mergedRid = maxOf(
                        remote.rid,
                        localRid,
                        mergedReports.maxOfOrNull { it.id } ?: 0,
                    )

                    val outbound = ClinicServerPayload(
                        ver = remote.ver,
                        tokens = mergedTokens,
                        reports = mergedReports,
                        rid = mergedRid,
                    )

                    when (val pushed = syncClient.pushData(serverUrl, password, outbound)) {
                        is SyncHttpResult.Ok -> {
                            val now = System.currentTimeMillis()
                            dao.replaceSnapshot(
                                tokens = mergedTokens.map { it.toEntity() },
                                reports = mergedReports.map { it.toEntity() },
                                meta = SyncMetaEntity(
                                    ver = pushed.payload.ver,
                                    rid = mergedRid,
                                    lastSyncedAt = now,
                                    dirty = false,
                                ),
                            )
                            return if (resolvedConflict) {
                                SyncState.ConflictResolved(ver = pushed.payload.ver, syncedAt = now)
                            } else {
                                SyncState.Success(
                                    ver = pushed.payload.ver,
                                    syncedAt = now,
                                    message = "Synced ${mergedTokens.size} tokens & ${mergedReports.size} reports",
                                )
                            }
                        }
                        is SyncHttpResult.Conflict -> {
                            resolvedConflict = true
                            continue
                        }
                        is SyncHttpResult.Unauthorized -> return SyncState.Error(pushed.message, 401)
                        is SyncHttpResult.Failure -> return SyncState.Error(pushed.message, pushed.code)
                    }
                }
            }
        }
        return SyncState.Error("Sync conflict persisted after 3 attempts (HTTP 409). Please retry.", 409)
    }

    suspend fun pullOnly(serverUrl: String, password: String): SyncState {
        return when (val fetched = syncClient.fetchData(serverUrl, password)) {
            is SyncHttpResult.Ok -> {
                val remote = fetched.payload
                val now = System.currentTimeMillis()
                dao.replaceSnapshot(
                    tokens = remote.tokens.map { it.toEntity() },
                    reports = remote.reports.map { it.toEntity() },
                    meta = SyncMetaEntity(
                        ver = remote.ver,
                        rid = max(remote.rid, remote.reports.maxOfOrNull { it.id } ?: 0),
                        lastSyncedAt = now,
                        dirty = false,
                    ),
                )
                SyncState.Success(
                    ver = remote.ver,
                    syncedAt = now,
                    message = "Loaded server state v${remote.ver}",
                )
            }
            is SyncHttpResult.Unauthorized -> SyncState.Error(fetched.message, 401)
            is SyncHttpResult.Conflict -> SyncState.Error("Server conflict (409)", 409)
            is SyncHttpResult.Failure -> SyncState.Error(fetched.message, fetched.code)
        }
    }

    private fun mergeTokens(remote: List<ClinicToken>, local: List<ClinicToken>): List<ClinicToken> {
        val map = linkedMapOf<Long, ClinicToken>()
        remote.forEach { map[it.id] = it }
        local.forEach { loc ->
            val existing = map[loc.id]
            if (existing == null || loc.updatedAt >= existing.updatedAt) {
                map[loc.id] = loc
            }
        }
        return map.values.sortedWith(compareBy<ClinicToken> { it.createdAt }.thenBy { it.id })
    }

    private fun mergeReports(remote: List<ClinicReport>, local: List<ClinicReport>): List<ClinicReport> {
        val map = linkedMapOf<Int, ClinicReport>()
        remote.forEach { map[it.id] = it }
        local.forEach { loc ->
            val existing = map[loc.id]
            if (existing == null || loc.updatedAt >= existing.updatedAt) {
                map[loc.id] = loc
            }
        }
        return map.values.sortedByDescending { it.id }
    }
}
