package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ReaderFontFamily
import com.example.ui.theme.ReaderSettings
import com.example.ui.theme.ReadingTheme
import com.example.ui.theme.SpacingPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.readerDataStore: DataStore<Preferences> by preferencesDataStore(name = "texread_preferences")

class ReaderPreferences(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("reading_theme_id")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_HEIGHT = floatPreferencesKey("line_height")
        val SPACING_PRESET = stringPreferencesKey("spacing_preset")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val HORIZONTAL_MARGIN_DP = intPreferencesKey("horizontal_margin_dp")
        val HAS_SEEDED_STARTER = booleanPreferencesKey("has_seeded_starter")
    }

    val settingsFlow: Flow<ReaderSettings> = context.readerDataStore.data.map { prefs ->
        ReaderSettings(
            theme = ReadingTheme.fromId(prefs[Keys.THEME_ID]),
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 16.5f).coerceIn(13f, 24f),
            lineHeight = (prefs[Keys.LINE_HEIGHT] ?: 1.60f).coerceIn(1.30f, 1.85f),
            spacingPreset = SpacingPreset.fromId(prefs[Keys.SPACING_PRESET]),
            fontFamily = ReaderFontFamily.fromId(prefs[Keys.FONT_FAMILY]),
            horizontalMarginDp = (prefs[Keys.HORIZONTAL_MARGIN_DP] ?: 18).let {
                if (it in setOf(12, 18, 26)) it else 18
            }
        )
    }

    suspend fun hasSeededStarter(): Boolean {
        return context.readerDataStore.data.first()[Keys.HAS_SEEDED_STARTER] ?: false
    }

    suspend fun markStarterSeeded() {
        context.readerDataStore.edit { it[Keys.HAS_SEEDED_STARTER] = true }
    }

    suspend fun setTheme(theme: ReadingTheme) {
        context.readerDataStore.edit { it[Keys.THEME_ID] = theme.id }
    }

    suspend fun setFontSize(sizeSp: Float) {
        context.readerDataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(13f, 24f) }
    }

    suspend fun setLineHeight(multiplier: Float) {
        context.readerDataStore.edit { it[Keys.LINE_HEIGHT] = multiplier.coerceIn(1.30f, 1.85f) }
    }

    suspend fun setSpacingPreset(preset: SpacingPreset) {
        context.readerDataStore.edit { it[Keys.SPACING_PRESET] = preset.id }
    }

    suspend fun setFontFamily(family: ReaderFontFamily) {
        context.readerDataStore.edit { it[Keys.FONT_FAMILY] = family.id }
    }

    suspend fun setHorizontalMargin(marginDp: Int) {
        context.readerDataStore.edit { it[Keys.HORIZONTAL_MARGIN_DP] = marginDp }
    }
}
