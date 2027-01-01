package com.example.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface SyncHttpResult {
    data class Ok(val payload: ClinicServerPayload) : SyncHttpResult
    data object Conflict : SyncHttpResult
    data class Unauthorized(val message: String) : SyncHttpResult
    data class Failure(val message: String, val code: Int? = null) : SyncHttpResult
}

/**
 * HTTP client speaking the exact Python clinic server protocol:
 * - GET  {baseUrl}/data
 * - POST {baseUrl}/data  with {"ver": Int, "db": {"tokens": [...], "reports": [...], "rid": Int}}
 * - Auth: Basic base64("clinic:" + password)
 * - 409 Conflict indicates version mismatch (another desk wrote concurrently)
 */
class ClinicSyncClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json".toMediaType()

    private fun normalizeBaseUrl(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return if (withScheme.endsWith("/data", ignoreCase = true)) {
            withScheme.dropLast(5)
        } else {
            withScheme
        }
    }

    private fun authHeader(password: String): String {
        val raw = "clinic:$password".toByteArray(Charsets.UTF_8)
        return "Basic " + Base64.encodeToString(raw, Base64.NO_WRAP)
    }

    suspend fun fetchData(serverUrl: String, password: String): SyncHttpResult =
        withContext(Dispatchers.IO) {
            val base = normalizeBaseUrl(serverUrl)
                ?: return@withContext SyncHttpResult.Failure("Server URL is empty.")
            val request = try {
                Request.Builder()
                    .url("$base/data")
                    .header("Authorization", authHeader(password))
                    .header("Cache-Control", "no-store")
                    .get()
                    .build()
            } catch (e: IllegalArgumentException) {
                return@withContext SyncHttpResult.Failure("Invalid server URL: ${e.message}")
            }

            try {
                client.newCall(request).execute().use { response ->
                    when (response.code) {
                        200 -> {
                            val body = response.body?.string().orEmpty()
                            val payload = parsePayload(body)
                            SyncHttpResult.Ok(payload)
                        }
                        401 -> SyncHttpResult.Unauthorized("Authentication failed (401). Check password.")
                        else -> SyncHttpResult.Failure("Server returned HTTP ${response.code}", response.code)
                    }
                }
            } catch (e: IOException) {
                SyncHttpResult.Failure("Could not reach server: ${e.localizedMessage ?: "Network error"}")
            } catch (e: Exception) {
                SyncHttpResult.Failure("Unexpected sync error: ${e.localizedMessage ?: e.javaClass.simpleName}")
            }
        }

    suspend fun pushData(
        serverUrl: String,
        password: String,
        payload: ClinicServerPayload,
    ): SyncHttpResult = withContext(Dispatchers.IO) {
        val base = normalizeBaseUrl(serverUrl)
            ?: return@withContext SyncHttpResult.Failure("Server URL is empty.")
        val jsonBody = encodePayload(payload).toString()
        val request = try {
            Request.Builder()
                .url("$base/data")
                .header("Authorization", authHeader(password))
                .header("Content-Type", "application/json")
                .post(jsonBody.toRequestBody(jsonMediaType))
                .build()
        } catch (e: IllegalArgumentException) {
            return@withContext SyncHttpResult.Failure("Invalid server URL: ${e.message}")
        }

        try {
            client.newCall(request).execute().use { response ->
                when (response.code) {
                    200, 201, 204 -> {
                        val body = response.body?.string().orEmpty()
                        val updated = if (body.isNotBlank() && body.trimStart().startsWith("{")) {
                            runCatching { parsePayload(body) }.getOrElse {
                                payload.copy(ver = payload.ver + 1)
                            }
                        } else {
                            payload.copy(ver = payload.ver + 1)
                        }
                        SyncHttpResult.Ok(updated)
                    }
                    401 -> SyncHttpResult.Unauthorized("Authentication failed (401). Check password.")
                    409 -> SyncHttpResult.Conflict
                    else -> SyncHttpResult.Failure("Server returned HTTP ${response.code}", response.code)
                }
            }
        } catch (e: IOException) {
            SyncHttpResult.Failure("Could not reach server: ${e.localizedMessage ?: "Network error"}")
        } catch (e: Exception) {
            SyncHttpResult.Failure("Unexpected push error: ${e.localizedMessage ?: e.javaClass.simpleName}")
        }
    }

    companion object {
        fun encodePayload(payload: ClinicServerPayload): JSONObject {
            val tokensArray = JSONArray()
            payload.tokens.forEach { t ->
                tokensArray.put(
                    JSONObject().apply {
                        put("id", t.id)
                        put("number", t.number)
                        put("patientName", t.patientName)
                        put("age", t.age)
                        put("phone", t.phone)
                        put("department", t.department)
                        put("doctor", t.doctor)
                        put("status", t.status.wire)
                        put("priority", t.priority.wire)
                        put("notes", t.notes)
                        put("createdAt", t.createdAt)
                        put("updatedAt", t.updatedAt)
                    }
                )
            }

            val reportsArray = JSONArray()
            payload.reports.forEach { r ->
                reportsArray.put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("patientName", r.patientName)
                        put("phone", r.phone)
                        put("testName", r.testName)
                        put("tokenRef", r.tokenRef)
                        put("status", r.status.wire)
                        put("resultSummary", r.resultSummary)
                        put("createdAt", r.createdAt)
                        put("updatedAt", r.updatedAt)
                    }
                )
            }

            val db = JSONObject().apply {
                put("tokens", tokensArray)
                put("reports", reportsArray)
                put("rid", payload.rid)
            }

            return JSONObject().apply {
                put("ver", payload.ver)
                put("db", db)
            }
        }

        fun parsePayload(rawJson: String): ClinicServerPayload {
            val root = JSONObject(rawJson)
            val ver = root.optInt("ver", 0)
            val db = root.optJSONObject("db") ?: JSONObject()
            val rid = db.optInt("rid", 0)

            val tokens = mutableListOf<ClinicToken>()
            val tokensArr = db.optJSONArray("tokens") ?: JSONArray()
            for (i in 0 until tokensArr.length()) {
                val obj = tokensArr.optJSONObject(i) ?: continue
                val now = System.currentTimeMillis()
                val rawId = obj.optLong("id", 0L).let { if (it > 0L) it else (i + 1).toLong() }
                val rawNum = obj.optString("number").ifBlank {
                    obj.optString("num").ifBlank {
                        rawId.toString().padStart(3, '0')
                    }
                }
                val rawName = obj.optString("patientName").ifBlank {
                    obj.optString("name", "Patient #$rawNum")
                }
                tokens.add(
                    ClinicToken(
                        id = rawId,
                        number = rawNum,
                        patientName = rawName,
                        age = obj.optString("age", ""),
                        phone = obj.optString("phone", ""),
                        department = obj.optString("department", obj.optString("dept", "General")),
                        doctor = obj.optString("doctor", ""),
                        status = TokenStatus.fromWire(obj.optString("status", "waiting")),
                        priority = TokenPriority.fromWire(obj.optString("priority", "normal")),
                        notes = obj.optString("notes", ""),
                        createdAt = obj.optLong("createdAt", now),
                        updatedAt = obj.optLong("updatedAt", obj.optLong("createdAt", now)),
                    )
                )
            }

            val reports = mutableListOf<ClinicReport>()
            val reportsArr = db.optJSONArray("reports") ?: JSONArray()
            var maxRid = rid
            for (i in 0 until reportsArr.length()) {
                val obj = reportsArr.optJSONObject(i) ?: continue
                val now = System.currentTimeMillis()
                val id = obj.optInt("id", i + 1)
                if (id > maxRid) maxRid = id
                reports.add(
                    ClinicReport(
                        id = id,
                        patientName = obj.optString("patientName").ifBlank {
                            obj.optString("name", "Patient")
                        },
                        phone = obj.optString("phone", ""),
                        testName = obj.optString("testName").ifBlank {
                            obj.optString("test", "Lab Test")
                        },
                        tokenRef = obj.optString("tokenRef", obj.optString("token", "")),
                        status = ReportStatus.fromWire(obj.optString("status", "pending")),
                        resultSummary = obj.optString("resultSummary", obj.optString("result", "")),
                        createdAt = obj.optLong("createdAt", now),
                        updatedAt = obj.optLong("updatedAt", obj.optLong("createdAt", now)),
                    )
                )
            }

            return ClinicServerPayload(
                ver = ver,
                tokens = tokens,
                reports = reports,
                rid = maxRid,
            )
        }
    }
}
