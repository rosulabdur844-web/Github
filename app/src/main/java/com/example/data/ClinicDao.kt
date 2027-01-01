package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ClinicDao {
    @Query("SELECT * FROM tokens ORDER BY createdAt ASC, id ASC")
    fun observeTokens(): Flow<List<TokenEntity>>

    @Query("SELECT * FROM tokens ORDER BY createdAt ASC, id ASC")
    suspend fun getAllTokens(): List<TokenEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertToken(token: TokenEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTokens(tokens: List<TokenEntity>)

    @Query("DELETE FROM tokens WHERE id = :id")
    suspend fun deleteTokenById(id: Long)

    @Query("DELETE FROM tokens")
    suspend fun clearTokens()

    @Query("SELECT * FROM reports ORDER BY id DESC")
    fun observeReports(): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports ORDER BY id DESC")
    suspend fun getAllReports(): List<ReportEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReport(report: ReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReports(reports: List<ReportEntity>)

    @Query("DELETE FROM reports WHERE id = :id")
    suspend fun deleteReportById(id: Int)

    @Query("DELETE FROM reports")
    suspend fun clearReports()

    @Query("SELECT * FROM sync_meta WHERE key = 1")
    fun observeSyncMeta(): Flow<SyncMetaEntity?>

    @Query("SELECT * FROM sync_meta WHERE key = 1")
    suspend fun getSyncMeta(): SyncMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncMeta(meta: SyncMetaEntity)

    @Transaction
    suspend fun replaceSnapshot(
        tokens: List<TokenEntity>,
        reports: List<ReportEntity>,
        meta: SyncMetaEntity,
    ) {
        clearTokens()
        if (tokens.isNotEmpty()) upsertTokens(tokens)
        clearReports()
        if (reports.isNotEmpty()) upsertReports(reports)
        upsertSyncMeta(meta)
    }
}
