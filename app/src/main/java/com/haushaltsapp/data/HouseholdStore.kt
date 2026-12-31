package com.haushaltsapp.data

import android.content.Context
import com.haushaltsapp.domain.AppState

class HouseholdStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun loadState(): AppState {
        val json = preferences.getString(STATE_KEY, null) ?: return AppState.initial()
        return try {
            BackupCodec.fromJson(json)
        } catch (_: Exception) {
            AppState.initial()
        }
    }

    fun saveState(state: AppState) {
        preferences.edit().putString(STATE_KEY, BackupCodec.toJson(state)).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "haushalts_app"
        const val STATE_KEY = "state"
    }
}
