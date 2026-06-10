package com.yun.poke

import android.content.Context

data class WolSettings(
    val id: String = "",
    val password: String = "",
    val baseUrl: String = WolRepository.DEFAULT_BASE_URL,
)

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("poke_settings", Context.MODE_PRIVATE)

    fun load(): WolSettings = WolSettings(
        id = prefs.getString(KEY_ID, "") ?: "",
        password = prefs.getString(KEY_PASSWORD, "") ?: "",
        baseUrl = prefs.getString(KEY_BASE_URL, WolRepository.DEFAULT_BASE_URL)
            ?: WolRepository.DEFAULT_BASE_URL,
    )

    fun save(settings: WolSettings) {
        prefs.edit()
            .putString(KEY_ID, settings.id)
            .putString(KEY_PASSWORD, settings.password)
            .putString(KEY_BASE_URL, settings.baseUrl)
            .apply()
    }

    private companion object {
        const val KEY_ID = "router_id"
        const val KEY_PASSWORD = "router_password"
        const val KEY_BASE_URL = "base_url"
    }
}
