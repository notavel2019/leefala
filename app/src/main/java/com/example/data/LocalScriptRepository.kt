package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.PanelHeightMode
import com.example.model.ScriptDocument
import com.example.model.TeleprompterPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lightweight local storage for scripts (with manual sentence splits) and user preferences.
 * Uses an atomic JSON file in app-private filesDir and SharedPreferences — no heavy DB required.
 */
class LocalScriptRepository(context: Context) {

    private val appContext = context.applicationContext
    private val scriptsFile = File(appContext.filesDir, "escuta_e_grava_scripts.json")
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadScripts(): List<ScriptDocument> {
        if (!scriptsFile.exists()) return emptyList()
        return try {
            val content = scriptsFile.readText(Charsets.UTF_8)
            if (content.isBlank()) return emptyList()
            val array = JSONArray(content)
            val result = mutableListOf<ScriptDocument>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val sentencesArray = obj.optJSONArray("sentences")
                val sentences = mutableListOf<String>()
                if (sentencesArray != null) {
                    for (j in 0 until sentencesArray.length()) {
                        val s = sentencesArray.optString(j, "").trim()
                        if (s.isNotEmpty()) sentences.add(s)
                    }
                }
                result.add(
                    ScriptDocument(
                        id = obj.optString("id"),
                        title = obj.optString("title", ""),
                        rawText = obj.optString("rawText", ""),
                        sentences = sentences,
                        hasManualSplitEdits = obj.optBoolean("hasManualSplitEdits", false),
                        updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                    )
                )
            }
            result.sortedByDescending { it.updatedAtMillis }
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao carregar roteiros locais (${e.javaClass.simpleName})")
            emptyList()
        }
    }

    fun saveScripts(scripts: List<ScriptDocument>): Boolean {
        return try {
            val array = JSONArray()
            scripts.forEach { doc ->
                val obj = JSONObject().apply {
                    put("id", doc.id)
                    put("title", doc.title)
                    put("rawText", doc.rawText)
                    put("hasManualSplitEdits", doc.hasManualSplitEdits)
                    put("updatedAtMillis", doc.updatedAtMillis)
                    val sArr = JSONArray()
                    doc.sentences.forEach { sArr.put(it) }
                    put("sentences", sArr)
                }
                array.put(obj)
            }
            val tmpFile = File(appContext.filesDir, "escuta_e_grava_scripts.tmp")
            tmpFile.writeText(array.toString(), Charsets.UTF_8)
            if (!tmpFile.renameTo(scriptsFile)) {
                scriptsFile.writeText(array.toString(), Charsets.UTF_8)
                tmpFile.delete()
            }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao salvar roteiros locais (${e.javaClass.simpleName})")
            false
        }
    }

    fun loadLastScriptId(): String? = prefs.getString(KEY_LAST_SCRIPT_ID, null)

    fun saveLastScriptId(id: String?) {
        prefs.edit().putString(KEY_LAST_SCRIPT_ID, id).apply()
    }

    fun loadPreferences(): TeleprompterPreferences {
        val heightName = prefs.getString(KEY_PANEL_HEIGHT, PanelHeightMode.MEDIUM.name)
        val heightMode = PanelHeightMode.entries.firstOrNull { it.name == heightName }
            ?: PanelHeightMode.MEDIUM
        val styleName = prefs.getString(KEY_NARRATOR_STYLE, com.example.model.NarratorStyle.NARRATOR_FLUID.name)
        val narratorStyle = com.example.model.NarratorStyle.entries.firstOrNull { it.name == styleName }
            ?: com.example.model.NarratorStyle.NARRATOR_FLUID
        return TeleprompterPreferences(
            selectedVoiceName = prefs.getString(KEY_VOICE_NAME, null),
            speechRate = prefs.getFloat(KEY_SPEECH_RATE, 1.0f).coerceIn(0.6f, 1.3f),
            speechPitch = prefs.getFloat(KEY_SPEECH_PITCH, 0.94f).coerceIn(0.75f, 1.2f),
            pauseSeconds = prefs.getFloat(KEY_PAUSE_SECONDS, 1.0f).coerceIn(0f, 5.0f),
            narratorStyle = narratorStyle,
            naturalProsodyEnabled = prefs.getBoolean(KEY_NATURAL_PROSODY, true),
            preferGoogleTtsEngine = prefs.getBoolean(KEY_PREFER_GOOGLE_TTS, true),
            returnVolume = prefs.getFloat(KEY_RETURN_VOLUME, 0.75f).coerceIn(0f, 1f),
            teleprompterAudioEnabled = prefs.getBoolean(KEY_TELEPROMPTER_AUDIO_ENABLED, true),
            silentTapToAdvanceEnabled = prefs.getBoolean(KEY_SILENT_TAP_TO_ADVANCE, true),
            overlayFontSizeSp = prefs.getFloat(KEY_OVERLAY_FONT_SP, 19f).coerceIn(14f, 28f),
            panelHeightMode = heightMode,
            preferFrontCamera = prefs.getBoolean(KEY_PREFER_FRONT_CAMERA, true),
        )
    }

    fun savePreferences(preferences: TeleprompterPreferences) {
        prefs.edit()
            .putString(KEY_VOICE_NAME, preferences.selectedVoiceName)
            .putFloat(KEY_SPEECH_RATE, preferences.speechRate)
            .putFloat(KEY_SPEECH_PITCH, preferences.speechPitch)
            .putFloat(KEY_PAUSE_SECONDS, preferences.pauseSeconds)
            .putString(KEY_NARRATOR_STYLE, preferences.narratorStyle.name)
            .putBoolean(KEY_NATURAL_PROSODY, preferences.naturalProsodyEnabled)
            .putBoolean(KEY_PREFER_GOOGLE_TTS, preferences.preferGoogleTtsEngine)
            .putFloat(KEY_RETURN_VOLUME, preferences.returnVolume)
            .putBoolean(KEY_TELEPROMPTER_AUDIO_ENABLED, preferences.teleprompterAudioEnabled)
            .putBoolean(KEY_SILENT_TAP_TO_ADVANCE, preferences.silentTapToAdvanceEnabled)
            .putFloat(KEY_OVERLAY_FONT_SP, preferences.overlayFontSizeSp)
            .putString(KEY_PANEL_HEIGHT, preferences.panelHeightMode.name)
            .putBoolean(KEY_PREFER_FRONT_CAMERA, preferences.preferFrontCamera)
            .apply()
    }

    fun loadGithubRepo(): String = prefs.getString(KEY_GITHUB_REPO, "") ?: ""

    fun saveGithubRepo(repoSlug: String) {
        prefs.edit().putString(KEY_GITHUB_REPO, repoSlug.trim()).apply()
    }

    companion object {
        private const val TAG = "LocalScriptRepo"
        private const val PREFS_NAME = "escuta_e_grava_prefs"
        private const val KEY_LAST_SCRIPT_ID = "last_script_id"
        private const val KEY_VOICE_NAME = "voice_name"
        private const val KEY_SPEECH_RATE = "speech_rate"
        private const val KEY_SPEECH_PITCH = "speech_pitch"
        private const val KEY_PAUSE_SECONDS = "pause_seconds"
        private const val KEY_NARRATOR_STYLE = "narrator_style"
        private const val KEY_NATURAL_PROSODY = "natural_prosody"
        private const val KEY_PREFER_GOOGLE_TTS = "prefer_google_tts"
        private const val KEY_RETURN_VOLUME = "return_volume"
        private const val KEY_TELEPROMPTER_AUDIO_ENABLED = "teleprompter_audio_enabled"
        private const val KEY_SILENT_TAP_TO_ADVANCE = "silent_tap_to_advance"
        private const val KEY_OVERLAY_FONT_SP = "overlay_font_sp"
        private const val KEY_PANEL_HEIGHT = "panel_height"
        private const val KEY_PREFER_FRONT_CAMERA = "prefer_front_camera"
        private const val KEY_GITHUB_REPO = "github_repo_slug"
    }
}
