package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppPreferences
import com.example.data.model.GpuPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "winedock_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val GPU_PRESET = stringPreferencesKey("gpu_preset")
        val DETECTED_GPU = stringPreferencesKey("detected_gpu")
        val CAPTURE_GUIDE = booleanPreferencesKey("capture_guide")
        val ACTIVE_PROFILE = stringPreferencesKey("active_profile")
        val GYRO_OFFSET_X = floatPreferencesKey("gyro_offset_x")
        val GYRO_OFFSET_Y = floatPreferencesKey("gyro_offset_y")
        val GYRO_OFFSET_Z = floatPreferencesKey("gyro_offset_z")
        val NOTEPAD_TEXT = stringPreferencesKey("notepad_text")
        val FORK_REPO = stringPreferencesKey("fork_repo")
        val ENGINE_VARIANT = stringPreferencesKey("engine_variant")
        val CUSTOM_ENGINE_PKG = stringPreferencesKey("custom_engine_pkg")
        val ACTIONS_CHECKLIST = stringSetPreferencesKey("actions_checklist")
        val SINGLE_APK_CHECKLIST = stringSetPreferencesKey("single_apk_checklist")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val presetId = prefs[Keys.GPU_PRESET]
        val preset = GpuPreset.entries.find { it.id == presetId } ?: GpuPreset.ADRENO_730_PLUS
        AppPreferences(
            onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
            selectedGpuPreset = preset,
            detectedGpuRenderer = prefs[Keys.DETECTED_GPU] ?: "Detectando...",
            captureGuideButton = prefs[Keys.CAPTURE_GUIDE] ?: true,
            activeGamepadProfileId = prefs[Keys.ACTIVE_PROFILE] ?: "xbox_default",
            gyroOffsetX = prefs[Keys.GYRO_OFFSET_X] ?: 0f,
            gyroOffsetY = prefs[Keys.GYRO_OFFSET_Y] ?: 0f,
            gyroOffsetZ = prefs[Keys.GYRO_OFFSET_Z] ?: 0f,
            notepadText = prefs[Keys.NOTEPAD_TEXT]
                ?: "Notas de prefijo WineDock:\n- DXVK_HUD=fps,devinfo\n- WINEDEBUG=-all\n- Verificar espacio >= 4.5 GB\n- Desactivar Phantom Killer en Android 12+ via ADB.",
            forkRepo = prefs[Keys.FORK_REPO] ?: "Mine888885591/Something-random-but-with-emulation-",
            engineVariant = prefs[Keys.ENGINE_VARIANT] ?: "standard",
            customEnginePackage = prefs[Keys.CUSTOM_ENGINE_PKG] ?: "",
            actionsChecklistDone = prefs[Keys.ACTIONS_CHECKLIST] ?: emptySet(),
            singleApkChecklistDone = prefs[Keys.SINGLE_APK_CHECKLIST] ?: emptySet()
        )
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setSelectedGpuPreset(preset: GpuPreset) {
        context.dataStore.edit { it[Keys.GPU_PRESET] = preset.id }
    }

    suspend fun setDetectedGpuRenderer(renderer: String) {
        context.dataStore.edit { it[Keys.DETECTED_GPU] = renderer }
    }

    suspend fun setCaptureGuideButton(capture: Boolean) {
        context.dataStore.edit { it[Keys.CAPTURE_GUIDE] = capture }
    }

    suspend fun setActiveGamepadProfile(profileId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_PROFILE] = profileId }
    }

    suspend fun setGyroOffsets(x: Float, y: Float, z: Float) {
        context.dataStore.edit {
            it[Keys.GYRO_OFFSET_X] = x
            it[Keys.GYRO_OFFSET_Y] = y
            it[Keys.GYRO_OFFSET_Z] = z
        }
    }

    suspend fun setNotepadText(text: String) {
        context.dataStore.edit { it[Keys.NOTEPAD_TEXT] = text }
    }

    suspend fun setForkRepo(repo: String) {
        context.dataStore.edit { it[Keys.FORK_REPO] = repo }
    }

    suspend fun setEngineVariant(variant: String) {
        context.dataStore.edit { it[Keys.ENGINE_VARIANT] = variant }
    }

    suspend fun setCustomEnginePackage(pkg: String) {
        context.dataStore.edit { it[Keys.CUSTOM_ENGINE_PKG] = pkg }
    }

    suspend fun toggleActionsChecklistItem(stepId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.ACTIONS_CHECKLIST]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(stepId)) current.remove(stepId)
            prefs[Keys.ACTIONS_CHECKLIST] = current
        }
    }

    suspend fun toggleSingleApkChecklistItem(stepId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SINGLE_APK_CHECKLIST]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(stepId)) current.remove(stepId)
            prefs[Keys.SINGLE_APK_CHECKLIST] = current
        }
    }
}
