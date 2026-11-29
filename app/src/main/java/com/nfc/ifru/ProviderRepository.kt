package com.nfc.ifru

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ProviderRepository(context: Context) {
    private val appContext = context.applicationContext
    private val masterKey = MasterKey.Builder(appContext)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        appContext,
        PREFS_NAME,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    private val json = Json { ignoreUnknownKeys = true }

    fun allProfiles(): List<ProviderProfile> {
        val raw = prefs.getString(KEY_PROFILES, null) ?: return emptyList()
        return try {
            json.decodeFromString<List<ProviderProfile>>(raw)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveProfiles(profiles: List<ProviderProfile>) {
        prefs.edit().putString(KEY_PROFILES, json.encodeToString(profiles)).apply()
    }

    fun upsert(profile: ProviderProfile) {
        val list = allProfiles().toMutableList()
        val index = list.indexOfFirst { it.id == profile.id }
        if (index >= 0) list[index] = profile else list.add(profile)
        saveProfiles(list)
    }

    fun delete(id: String) {
        saveProfiles(allProfiles().filterNot { it.id == id })
        if (primaryId == id) primaryId = null
        if (backupId == id) backupId = null
    }

    fun setEnabled(id: String, enabled: Boolean) {
        val profile = allProfiles().firstOrNull { it.id == id } ?: return
        upsert(profile.copy(enabled = enabled))
    }

    var primaryId: String?
        get() = prefs.getString(KEY_PRIMARY, null)
        set(value) {
            if (value == null) prefs.edit().remove(KEY_PRIMARY).apply()
            else prefs.edit().putString(KEY_PRIMARY, value).apply()
        }

    var backupId: String?
        get() = prefs.getString(KEY_BACKUP, null)
        set(value) {
            if (value == null) prefs.edit().remove(KEY_BACKUP).apply()
            else prefs.edit().putString(KEY_BACKUP, value).apply()
        }

    init {
        if (!prefs.contains(KEY_PROFILES)) {
            val defaults = listOf(
                ProviderProfile(
                    id = ID_GROQ,
                    displayName = "Groq",
                    baseUrl = AppConfig.GROQ_BASE_URL,
                    modelName = AppConfig.GROQ_MODEL,
                ),
                ProviderProfile(
                    id = ID_GEMINI,
                    displayName = "Google Gemini",
                    baseUrl = AppConfig.GEMINI_BASE_URL,
                    modelName = AppConfig.GEMINI_MODEL,
                ),
            )
            saveProfiles(defaults)
            primaryId = ID_GROQ
            backupId = ID_GEMINI
        }
    }

    var historyEnabled: Boolean
        get() = prefs.getBoolean(KEY_HISTORY, true)
        set(value) = prefs.edit().putBoolean(KEY_HISTORY, value).apply()

    /** Settings key first, then the optional build-time secret for built-in profiles. */
    fun effectiveKey(profile: ProviderProfile): String =
        profile.apiKey.ifBlank { buildConfigKey(profile.id) }

    fun buildConfigKey(id: String): String = when (id) {
        ID_GROQ -> BuildConfig.GROQ_API_KEY
        ID_GEMINI -> BuildConfig.GEMINI_API_KEY
        else -> ""
    }

    fun knownKeys(): List<String> =
        allProfiles().map { it.apiKey } + listOf(BuildConfig.GROQ_API_KEY, BuildConfig.GEMINI_API_KEY)

    companion object {
        const val ID_GROQ = "groq"
        const val ID_GEMINI = "gemini"
        private const val PREFS_NAME = "nfc_ifru_secure_prefs"
        private const val KEY_PROFILES = "profiles"
        private const val KEY_PRIMARY = "primary_id"
        private const val KEY_BACKUP = "backup_id"
        private const val KEY_HISTORY = "history_enabled"
    }
}
