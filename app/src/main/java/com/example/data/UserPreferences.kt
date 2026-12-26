package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.GridStyle
import com.example.ui.theme.AppThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sudokuPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pure_sudoku_preferences"
)

data class UserSettings(
    val themeStyle: AppThemeStyle = AppThemeStyle.PAPER_INK,
    val gridStyle: GridStyle = GridStyle.SQUARE,
    val autoClearNotes: Boolean = true,
    val highlightSameNumber: Boolean = true,
    val highlightPeers: Boolean = true,
    val showRemainingCounts: Boolean = true,
    val instantMistakeCheck: Boolean = true,
    val mistakeLimitEnabled: Boolean = true,
    val showTimer: Boolean = true,
    val closeNotesPopupOnInsert: Boolean = false,
    val showExclusiveCandidateIndicator: Boolean = false,
    val techniqueMastery: Map<String, Int> = emptyMap()
)

class UserPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.sudokuPreferencesDataStore

    private object Keys {
        val THEME_STYLE = stringPreferencesKey("theme_style")
        val GRID_STYLE = stringPreferencesKey("grid_style")
        val AUTO_CLEAR_NOTES = booleanPreferencesKey("auto_clear_notes")
        val HIGHLIGHT_SAME = booleanPreferencesKey("highlight_same")
        val HIGHLIGHT_PEERS = booleanPreferencesKey("highlight_peers")
        val SHOW_REMAINING = booleanPreferencesKey("show_remaining")
        val INSTANT_MISTAKE_CHECK = booleanPreferencesKey("instant_mistake_check")
        val MISTAKE_LIMIT = booleanPreferencesKey("mistake_limit")
        val SHOW_TIMER = booleanPreferencesKey("show_timer")
        val CLOSE_NOTES_POPUP_ON_INSERT = booleanPreferencesKey("close_notes_popup_on_insert")
        val SHOW_EXCLUSIVE_CANDIDATE_INDICATOR = booleanPreferencesKey("show_exclusive_candidate_indicator")
        val TECHNIQUE_MASTERY = stringPreferencesKey("technique_mastery")
    }

    val settingsFlow: Flow<UserSettings> = dataStore.data.map { prefs ->
        UserSettings(
            themeStyle = AppThemeStyle.fromName(prefs[Keys.THEME_STYLE]),
            gridStyle = GridStyle.fromName(prefs[Keys.GRID_STYLE]),
            autoClearNotes = prefs[Keys.AUTO_CLEAR_NOTES] ?: true,
            highlightSameNumber = prefs[Keys.HIGHLIGHT_SAME] ?: true,
            highlightPeers = prefs[Keys.HIGHLIGHT_PEERS] ?: true,
            showRemainingCounts = prefs[Keys.SHOW_REMAINING] ?: true,
            instantMistakeCheck = prefs[Keys.INSTANT_MISTAKE_CHECK] ?: true,
            mistakeLimitEnabled = prefs[Keys.MISTAKE_LIMIT] ?: true,
            showTimer = prefs[Keys.SHOW_TIMER] ?: true,
            closeNotesPopupOnInsert = prefs[Keys.CLOSE_NOTES_POPUP_ON_INSERT] ?: false,
            showExclusiveCandidateIndicator = prefs[Keys.SHOW_EXCLUSIVE_CANDIDATE_INDICATOR] ?: false,
            techniqueMastery = deserializeMastery(prefs[Keys.TECHNIQUE_MASTERY])
        )
    }

    suspend fun setThemeStyle(style: AppThemeStyle) {
        dataStore.edit { it[Keys.THEME_STYLE] = style.name }
    }

    suspend fun setGridStyle(style: GridStyle) {
        dataStore.edit { it[Keys.GRID_STYLE] = style.name }
    }

    suspend fun setAutoClearNotes(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_CLEAR_NOTES] = enabled }
    }

    suspend fun setHighlightSameNumber(enabled: Boolean) {
        dataStore.edit { it[Keys.HIGHLIGHT_SAME] = enabled }
    }

    suspend fun setHighlightPeers(enabled: Boolean) {
        dataStore.edit { it[Keys.HIGHLIGHT_PEERS] = enabled }
    }

    suspend fun setShowRemainingCounts(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_REMAINING] = enabled }
    }

    suspend fun setInstantMistakeCheck(enabled: Boolean) {
        dataStore.edit { it[Keys.INSTANT_MISTAKE_CHECK] = enabled }
    }

    suspend fun setMistakeLimitEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.MISTAKE_LIMIT] = enabled }
    }

    suspend fun setShowTimer(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_TIMER] = enabled }
    }

    suspend fun setCloseNotesPopupOnInsert(enabled: Boolean) {
        dataStore.edit { it[Keys.CLOSE_NOTES_POPUP_ON_INSERT] = enabled }
    }

    suspend fun setShowExclusiveCandidateIndicator(enabled: Boolean) {
        dataStore.edit { it[Keys.SHOW_EXCLUSIVE_CANDIDATE_INDICATOR] = enabled }
    }

    suspend fun incrementTechniqueMastery(lessonId: String) {
        dataStore.edit { prefs ->
            val current = deserializeMastery(prefs[Keys.TECHNIQUE_MASTERY]).toMutableMap()
            current[lessonId] = (current[lessonId] ?: 0) + 1
            prefs[Keys.TECHNIQUE_MASTERY] = current.entries.joinToString(",") { "${it.key}:${it.value}" }
        }
    }

    private fun deserializeMastery(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            val id = parts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val count = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            id to count
        }.toMap()
    }
}
