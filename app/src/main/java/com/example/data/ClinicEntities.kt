package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tokens")
data class TokenEntity(
    @PrimaryKey val id: Long,
    val number: String,
    val patientName: String,
    val age: String,
    val phone: String,
    val department: String,
    val doctor: String,
    val status: String,
    val priority: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: Int,
    val patientName: String,
    val phone: String,
    val testName: String,
    val tokenRef: String,
    val status: String,
    val resultSummary: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "sync_meta")
data class SyncMetaEntity(
    @PrimaryKey val key: Int = 1,
    val ver: Int = 0,
    val rid: Int = 0,
    val lastSyncedAt: Long = 0L,
    val dirty: Boolean = false,
)

fun TokenEntity.toModel(): ClinicToken = ClinicToken(
    id = id,
    number = number,
    patientName = patientName,
    age = age,
    phone = phone,
    department = department,
    doctor = doctor,
    status = TokenStatus.fromWire(status),
    priority = TokenPriority.fromWire(priority),
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ClinicToken.toEntity(): TokenEntity = TokenEntity(
    id = id,
    number = number,
    patientName = patientName,
    age = age,
    phone = phone,
    department = department,
    doctor = doctor,
    status = status.wire,
    priority = priority.wire,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ReportEntity.toModel(): ClinicReport = ClinicReport(
    id = id,
    patientName = patientName,
    phone = phone,
    testName = testName,
    tokenRef = tokenRef,
    status = ReportStatus.fromWire(status),
    resultSummary = resultSummary,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ClinicReport.toEntity(): ReportEntity = ReportEntity(
    id = id,
    patientName = patientName,
    phone = phone,
    testName = testName,
    tokenRef = tokenRef,
    status = status.wire,
    resultSummary = resultSummary,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
