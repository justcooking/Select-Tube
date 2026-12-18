package com.selecttube.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "app_prefs")

enum class AppMode {
    ADULT,
    CHILD,
}

/**
 * DataStore preferences wrapper for Select Tube.
 *
 * Stores:
 *   - [onboardingCompleted] Whether initial onboarding setup has been finished.
 *   - [appMode] Whether the app runs in ADULT mode or CHILD (Parental Controls) mode.
 *   - [passwordHash] BCrypt hash of the parent's master password (in CHILD mode).
 *   - Parental control flags (Shorts disabled, search disabled, watch limits, bedtime).
 */
@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private companion object {
        val KEY_PASSWORD_HASH = stringPreferencesKey("password_hash")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_FIRST_SETUP_CONSUMED = booleanPreferencesKey("first_setup_consumed")
        val KEY_APP_MODE = stringPreferencesKey("app_mode")
        val KEY_PARENTAL_SHORTS_DISABLED = booleanPreferencesKey("parental_shorts_disabled")
        val KEY_PARENTAL_SEARCH_DISABLED = booleanPreferencesKey("parental_search_disabled")
        val KEY_PARENTAL_DAILY_LIMIT_MINUTES = intPreferencesKey("parental_daily_limit_minutes")
        val KEY_DAILY_WATCH_SECONDS = intPreferencesKey("daily_watch_seconds")
        val KEY_DAILY_WATCH_DATE = stringPreferencesKey("daily_watch_date")
        val KEY_PARENTAL_BEDTIME_ENABLED = booleanPreferencesKey("parental_bedtime_enabled")
        val KEY_PARENTAL_BEDTIME_START_HOUR = intPreferencesKey("parental_bedtime_start_hour")
        val KEY_PARENTAL_BEDTIME_END_HOUR = intPreferencesKey("parental_bedtime_end_hour")
        val KEY_CATEGORISATION_ENABLED = booleanPreferencesKey("categorisation_enabled")
        val KEY_SELECTED_CATEGORY_ID = stringPreferencesKey("selected_category_id")
    }

    /** Emits whether initial onboarding/mode setup has been completed. */
    val onboardingCompleted: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[KEY_ONBOARDING_COMPLETED] ?: false }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    /** Emits whether the first-time setup exemption has been consumed. */
    val firstSetupConsumed: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[KEY_FIRST_SETUP_CONSUMED] ?: false }

    suspend fun setFirstSetupConsumed(consumed: Boolean) {
        context.dataStore.edit { it[KEY_FIRST_SETUP_CONSUMED] = consumed }
    }

    /** Emits the active AppMode (defaults to ADULT). */
    val appMode: Flow<AppMode> = context.dataStore.data
        .map { prefs ->
            val raw = prefs[KEY_APP_MODE]
            if (raw == AppMode.CHILD.name) AppMode.CHILD else AppMode.ADULT
        }

    suspend fun setAppMode(mode: AppMode) {
        context.dataStore.edit { it[KEY_APP_MODE] = mode.name }
    }

    val categorisationEnabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[KEY_CATEGORISATION_ENABLED] ?: false }

    suspend fun setCategorisationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_CATEGORISATION_ENABLED] = enabled }
    }

    val selectedCategoryId: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[KEY_SELECTED_CATEGORY_ID] }

    suspend fun setSelectedCategoryId(categoryId: String?) {
        context.dataStore.edit {
            if (categoryId == null) it.remove(KEY_SELECTED_CATEGORY_ID)
            else it[KEY_SELECTED_CATEGORY_ID] = categoryId
        }
    }

    /** Emits the stored BCrypt hash, or null if no password has been set yet. */
    val passwordHash: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[KEY_PASSWORD_HASH] }

    suspend fun setPasswordHash(hash: String?) {
        context.dataStore.edit {
            if (hash == null) {
                it.remove(KEY_PASSWORD_HASH)
            } else {
                it[KEY_PASSWORD_HASH] = hash
            }
        }
    }

    // -------------------------------------------------------------
    // Parental Controls Preferences
    // -------------------------------------------------------------

    /** When true, Shorts tabs and vertical video players are blocked/hidden. */
    val parentalShortsDisabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[KEY_PARENTAL_SHORTS_DISABLED] ?: false }

    suspend fun setParentalShortsDisabled(disabled: Boolean) {
        context.dataStore.edit { it[KEY_PARENTAL_SHORTS_DISABLED] = disabled }
    }

    /** When true, search functionality is hidden/disabled across the app. */
    val parentalSearchDisabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[KEY_PARENTAL_SEARCH_DISABLED] ?: false }

    suspend fun setParentalSearchDisabled(disabled: Boolean) {
        context.dataStore.edit { it[KEY_PARENTAL_SEARCH_DISABLED] = disabled }
    }

    /** Daily screen time limit in minutes. 0 means unlimited. */
    val parentalDailyLimitMinutes: Flow<Int> = context.dataStore.data
        .map { prefs -> prefs[KEY_PARENTAL_DAILY_LIMIT_MINUTES] ?: 0 }

    suspend fun setParentalDailyLimitMinutes(minutes: Int) {
        context.dataStore.edit { it[KEY_PARENTAL_DAILY_LIMIT_MINUTES] = minutes }
    }

    /** Emits accumulated watch seconds for today. */
    val dailyWatchSeconds: Flow<Int> = context.dataStore.data
        .map { prefs -> prefs[KEY_DAILY_WATCH_SECONDS] ?: 0 }

    /** Emits the recorded date string ("yyyy-MM-dd") for accumulated watch seconds. */
    val dailyWatchDate: Flow<String?> = context.dataStore.data
        .map { prefs -> prefs[KEY_DAILY_WATCH_DATE] }

    /**
     * Accumulates watch seconds for today's date.
     * If the date has changed since the last recording, resets counter and starts fresh.
     * Returns the updated total watch seconds for today.
     */
    suspend fun recordWatchSeconds(additionalSeconds: Int, todayDate: String): Int {
        var updatedSeconds = 0
        context.dataStore.edit { prefs ->
            val recordedDate = prefs[KEY_DAILY_WATCH_DATE]
            val current = if (recordedDate == todayDate) {
                prefs[KEY_DAILY_WATCH_SECONDS] ?: 0
            } else {
                0
            }
            updatedSeconds = current + additionalSeconds
            prefs[KEY_DAILY_WATCH_DATE] = todayDate
            prefs[KEY_DAILY_WATCH_SECONDS] = updatedSeconds
        }
        return updatedSeconds
    }

    suspend fun resetDailyWatchSeconds(todayDate: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DAILY_WATCH_DATE] = todayDate
            prefs[KEY_DAILY_WATCH_SECONDS] = 0
        }
    }

    /** Bedtime restriction toggle. */
    val parentalBedtimeEnabled: Flow<Boolean> = context.dataStore.data
        .map { prefs -> prefs[KEY_PARENTAL_BEDTIME_ENABLED] ?: false }

    suspend fun setParentalBedtimeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_PARENTAL_BEDTIME_ENABLED] = enabled }
    }

    /** Bedtime start hour (0-23, default 21 = 9 PM). */
    val parentalBedtimeStartHour: Flow<Int> = context.dataStore.data
        .map { prefs -> prefs[KEY_PARENTAL_BEDTIME_START_HOUR] ?: 21 }

    suspend fun setParentalBedtimeStartHour(hour: Int) {
        context.dataStore.edit { it[KEY_PARENTAL_BEDTIME_START_HOUR] = hour }
    }

    /** Bedtime end hour (0-23, default 7 = 7 AM). */
    val parentalBedtimeEndHour: Flow<Int> = context.dataStore.data
        .map { prefs -> prefs[KEY_PARENTAL_BEDTIME_END_HOUR] ?: 7 }

    suspend fun setParentalBedtimeEndHour(hour: Int) {
        context.dataStore.edit { it[KEY_PARENTAL_BEDTIME_END_HOUR] = hour }
    }
}
