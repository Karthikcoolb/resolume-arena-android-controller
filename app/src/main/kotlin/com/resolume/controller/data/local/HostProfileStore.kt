package com.resolume.controller.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.resolume.controller.data.model.AppSettings
import com.resolume.controller.data.model.HostProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "resolume_settings")

class HostProfileStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val profilesKey = stringPreferencesKey("host_profiles_json")
    private val activeProfileIdKey = stringPreferencesKey("active_profile_id")
    private val appSettingsKey = stringPreferencesKey("app_settings_json")

    val profilesFlow: Flow<List<HostProfile>> = context.dataStore.data.map { prefs ->
        val raw = prefs[profilesKey]
        if (raw.isNullOrBlank()) {
            defaultProfiles()
        } else {
            runCatching { json.decodeFromString<List<HostProfile>>(raw) }
                .getOrElse { defaultProfiles() }
                .ifEmpty { defaultProfiles() }
        }
    }

    val activeProfileIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[activeProfileIdKey] ?: defaultProfiles().first().id
    }

    val appSettingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val raw = prefs[appSettingsKey]
        if (raw.isNullOrBlank()) {
            AppSettings()
        } else {
            runCatching { json.decodeFromString<AppSettings>(raw) }
                .getOrElse { AppSettings() }
        }
    }

    suspend fun saveProfiles(profiles: List<HostProfile>) {
        context.dataStore.edit { prefs ->
            prefs[profilesKey] = json.encodeToString(profiles)
        }
    }

    suspend fun setActiveProfileId(id: String) {
        context.dataStore.edit { prefs ->
            prefs[activeProfileIdKey] = id
        }
    }

    suspend fun saveAppSettings(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[appSettingsKey] = json.encodeToString(settings)
        }
    }

    private fun defaultProfiles(): List<HostProfile> = listOf(
        HostProfile(
            id = "local-wifi",
            name = "Windows PC (Local Wi-Fi)",
            host = "192.168.1.100",
            port = 8080,
            useHttps = false
        ),
        HostProfile(
            id = "tailscale-remote",
            name = "Windows PC (Tailscale / Remote)",
            host = "100.64.0.10",
            port = 8080,
            useHttps = false
        )
    )
}
