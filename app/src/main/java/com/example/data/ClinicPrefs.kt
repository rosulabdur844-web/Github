package com.example.data

import android.content.Context
import android.content.SharedPreferences

data class ClinicSettings(
    val serverUrl: String = "",
    val serverPassword: String = "",
    val autoSync: Boolean = false,
    val language: AppLanguage = AppLanguage.EN,
    val defaultDepartment: String = "General",
)

class ClinicPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("clinicdesk_prefs", Context.MODE_PRIVATE)

    fun load(): ClinicSettings = ClinicSettings(
        serverUrl = prefs.getString(KEY_SERVER_URL, "") ?: "",
        serverPassword = prefs.getString(KEY_SERVER_PASSWORD, "") ?: "",
        autoSync = prefs.getBoolean(KEY_AUTO_SYNC, false),
        language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, "en")),
        defaultDepartment = prefs.getString(KEY_DEFAULT_DEPT, "General") ?: "General",
    )

    fun save(settings: ClinicSettings) {
        prefs.edit()
            .putString(KEY_SERVER_URL, settings.serverUrl.trim())
            .putString(KEY_SERVER_PASSWORD, settings.serverPassword)
            .putBoolean(KEY_AUTO_SYNC, settings.autoSync)
            .putString(KEY_LANGUAGE, settings.language.code)
            .putString(KEY_DEFAULT_DEPT, settings.defaultDepartment)
            .apply()
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    companion object {
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_SERVER_PASSWORD = "server_password"
        private const val KEY_AUTO_SYNC = "auto_sync"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_DEFAULT_DEPT = "default_dept"
    }
}
