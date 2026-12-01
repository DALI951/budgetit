package com.budgetit.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.budgetit.app.data.model.DashboardSection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "budgetit_prefs")

data class AppPrefsState(
    val activeProfileId: Long = 1L,
    val dashboardOrder: List<DashboardSection> = DashboardSection.defaultOrder,
    val hiddenDashboardSections: Set<DashboardSection> = emptySet(),
    val appLockEnabled: Boolean = false,
    val pinHash: String = "",
    val biometricEnabled: Boolean = false,
    val autoLockDelaySeconds: Int = 0,
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val weekStartsMonday: Boolean = true,
    val hideBalances: Boolean = false,
    val lastUpdateCheckMs: Long = 0L,
    val skippedUpdateVersion: String = ""
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val DASHBOARD_ORDER = stringPreferencesKey("dashboard_order")
        val HIDDEN_SECTIONS = stringPreferencesKey("hidden_sections")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK_DELAY = intPreferencesKey("auto_lock_delay")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val WEEK_STARTS_MONDAY = booleanPreferencesKey("week_starts_monday")
        val HIDE_BALANCES = booleanPreferencesKey("hide_balances")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check")
        val SKIPPED_UPDATE_VERSION = stringPreferencesKey("skipped_update_version")
    }

    val stateFlow: Flow<AppPrefsState> = context.dataStore.data.map { prefs ->
        val savedOrder = prefs[Keys.DASHBOARD_ORDER]
            ?.split(",")
            ?.mapNotNull { DashboardSection.fromKey(it) }
            ?.takeIf { it.isNotEmpty() }
            ?: DashboardSection.defaultOrder
        val fullOrder = (savedOrder + DashboardSection.defaultOrder).distinct()

        val hidden = prefs[Keys.HIDDEN_SECTIONS]
            ?.split(",")
            ?.mapNotNull { DashboardSection.fromKey(it) }
            ?.toSet()
            ?: emptySet()

        AppPrefsState(
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: 1L,
            dashboardOrder = fullOrder,
            hiddenDashboardSections = hidden,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            autoLockDelaySeconds = prefs[Keys.AUTO_LOCK_DELAY] ?: 0,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            weekStartsMonday = prefs[Keys.WEEK_STARTS_MONDAY] ?: true,
            hideBalances = prefs[Keys.HIDE_BALANCES] ?: false,
            lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK] ?: 0L,
            skippedUpdateVersion = prefs[Keys.SKIPPED_UPDATE_VERSION] ?: ""
        )
    }

    suspend fun setActiveProfileId(id: Long) {
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = id }
    }

    suspend fun setDashboardLayout(order: List<DashboardSection>, hidden: Set<DashboardSection>) {
        context.dataStore.edit {
            it[Keys.DASHBOARD_ORDER] = order.joinToString(",") { s -> s.key }
            it[Keys.HIDDEN_SECTIONS] = hidden.joinToString(",") { s -> s.key }
        }
    }

    suspend fun setAppLock(enabled: Boolean, pin: String? = null, biometric: Boolean? = null) {
        context.dataStore.edit {
            it[Keys.APP_LOCK_ENABLED] = enabled
            if (pin != null) {
                it[Keys.PIN_HASH] = hashPin(pin)
            }
            if (biometric != null) {
                it[Keys.BIOMETRIC_ENABLED] = biometric
            }
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[Keys.BIOMETRIC_ENABLED] = enabled
            if (enabled) {
                it[Keys.APP_LOCK_ENABLED] = true
            }
        }
    }

    suspend fun clearPin() {
        context.dataStore.edit {
            it[Keys.PIN_HASH] = ""
            if (it[Keys.BIOMETRIC_ENABLED] != true) {
                it[Keys.APP_LOCK_ENABLED] = false
            }
        }
    }

    suspend fun setAutoLockDelaySeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.AUTO_LOCK_DELAY] = seconds }
    }

    suspend fun setReminders(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDERS_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour
            it[Keys.REMINDER_MINUTE] = minute
        }
    }

    suspend fun setWeekStartsMonday(monday: Boolean) {
        context.dataStore.edit { it[Keys.WEEK_STARTS_MONDAY] = monday }
    }

    suspend fun setHideBalances(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_BALANCES] = hide }
    }

    suspend fun setLastUpdateCheck(ts: Long) {
        context.dataStore.edit { it[Keys.LAST_UPDATE_CHECK] = ts }
    }

    suspend fun setSkippedUpdateVersion(version: String) {
        context.dataStore.edit { it[Keys.SKIPPED_UPDATE_VERSION] = version }
    }

    companion object {
        fun hashPin(pin: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
            return digest.digest(pin.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }
}
