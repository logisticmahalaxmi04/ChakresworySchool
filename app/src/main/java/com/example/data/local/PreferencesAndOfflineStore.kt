package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.StudyMaterial
import com.example.localization.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.schoolPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chakreswory_school_prefs"
)

/**
 * Stores ONLY non-sensitive app preferences (language, last sync time) and
 * explicitly downloaded educational study materials for offline reading.
 * Sensitive student records, grades, parent info, and attendance are NEVER cached here.
 */
class PreferencesAndOfflineStore(private val context: Context) {

    private val keyLanguage = stringPreferencesKey("preferred_language")
    private val keyLastSyncMs = longPreferencesKey("last_sync_epoch_ms")
    private val keyOfflineMaterials = stringPreferencesKey("offline_study_materials_json")

    val languageFlow: Flow<AppLanguage> = context.schoolPrefsDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLanguage])
    }

    val lastSyncEpochMsFlow: Flow<Long?> = context.schoolPrefsDataStore.data.map { prefs ->
        prefs[keyLastSyncMs]
    }

    val offlineMaterialsFlow: Flow<List<StudyMaterial>> = context.schoolPrefsDataStore.data.map { prefs ->
        decodeMaterials(prefs[keyOfflineMaterials] ?: "[]")
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.schoolPrefsDataStore.edit { prefs ->
            prefs[keyLanguage] = language.code
        }
    }

    suspend fun recordSuccessfulSync(epochMs: Long = System.currentTimeMillis()) {
        context.schoolPrefsDataStore.edit { prefs ->
            prefs[keyLastSyncMs] = epochMs
        }
    }

    suspend fun saveOfflineMaterial(material: StudyMaterial) {
        context.schoolPrefsDataStore.edit { prefs ->
            val current = decodeMaterials(prefs[keyOfflineMaterials] ?: "[]").toMutableList()
            current.removeAll { it.id == material.id }
            current.add(0, material)
            prefs[keyOfflineMaterials] = encodeMaterials(current)
        }
    }

    suspend fun removeOfflineMaterial(materialId: String) {
        context.schoolPrefsDataStore.edit { prefs ->
            val current = decodeMaterials(prefs[keyOfflineMaterials] ?: "[]")
                .filterNot { it.id == materialId }
            prefs[keyOfflineMaterials] = encodeMaterials(current)
        }
    }

    private fun encodeMaterials(items: List<StudyMaterial>): String {
        val arr = JSONArray()
        items.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("title", m.title)
                    put("description", m.description)
                    put("gradeLevel", m.gradeLevel)
                    put("subjectName", m.subjectName)
                    put("chapterName", m.chapterName)
                    put("resourceType", m.resourceType)
                    put("contentBody", m.contentBody)
                    put("resourceUrl", m.resourceUrl)
                    put("fileSizeLabel", m.fileSizeLabel)
                    put("teacherName", m.teacherName)
                    put("demo", m.demo)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeMaterials(raw: String): List<StudyMaterial> {
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        StudyMaterial(
                            id = obj.optString("id", ""),
                            title = obj.optString("title", ""),
                            description = obj.optString("description", ""),
                            gradeLevel = obj.optLong("gradeLevel", 0L),
                            subjectName = obj.optString("subjectName", ""),
                            chapterName = obj.optString("chapterName", ""),
                            resourceType = obj.optString("resourceType", "NOTE"),
                            contentBody = obj.optString("contentBody", ""),
                            resourceUrl = obj.optString("resourceUrl", ""),
                            fileSizeLabel = obj.optString("fileSizeLabel", ""),
                            teacherName = obj.optString("teacherName", ""),
                            demo = obj.optBoolean("demo", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
