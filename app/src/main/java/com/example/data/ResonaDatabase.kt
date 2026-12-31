package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Zero-dependency native Android SQLiteOpenHelper for private on-device storage
 * of voice goal presets and recorded voice clip acoustic specs.
 */
class ResonaDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    companion object {
        private const val DB_NAME = "resona_studio.db"
        private const val DB_VERSION = 1

        private const val TABLE_PRESETS = "goal_presets"
        private const val TABLE_CLIPS = "voice_clips"

        @Volatile
        private var INSTANCE: ResonaDatabase? = null

        fun getInstance(context: Context): ResonaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ResonaDatabase(context).also { INSTANCE = it }
            }
        }
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_PRESETS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                is_built_in INTEGER NOT NULL DEFAULT 0,
                pitch_min_hz REAL NOT NULL,
                pitch_max_hz REAL NOT NULL,
                target_brightness_min REAL NOT NULL,
                target_brightness_max REAL NOT NULL,
                description TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_CLIPS (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                notes TEXT NOT NULL DEFAULT '',
                created_at_ms INTEGER NOT NULL,
                duration_ms INTEGER NOT NULL,
                audio_file_path TEXT NOT NULL,
                goal_preset_name TEXT NOT NULL,
                goal_min_hz REAL NOT NULL,
                goal_max_hz REAL NOT NULL,
                median_pitch_hz REAL NOT NULL,
                mean_pitch_hz REAL NOT NULL,
                min_pitch_hz REAL NOT NULL,
                max_pitch_hz REAL NOT NULL,
                pitch_range_semitones REAL NOT NULL,
                pitch_variability_hz REAL NOT NULL,
                in_target_zone_pct REAL NOT NULL,
                avg_brightness REAL NOT NULL,
                avg_centroid_hz REAL NOT NULL,
                avg_f1_hz REAL NOT NULL,
                avg_f2_hz REAL NOT NULL,
                avg_f3_hz REAL NOT NULL DEFAULT 0,
                avg_delta_f_hz REAL NOT NULL DEFAULT 0,
                avg_vtl_cm REAL NOT NULL DEFAULT 0,
                avg_h1_h2_db REAL NOT NULL DEFAULT 0,
                avg_vocal_weight REAL NOT NULL,
                voiced_ratio REAL NOT NULL,
                pitch_contour TEXT NOT NULL,
                brightness_contour TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PRESETS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CLIPS")
        onCreate(db)
    }

    fun getPresetCount(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_PRESETS", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun getAllPresets(): List<GoalPresetEntity> {
        val list = mutableListOf<GoalPresetEntity>()
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_PRESETS ORDER BY is_built_in DESC, id ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(c.toPreset())
            }
        }
        return list
    }

    fun insertPreset(preset: GoalPresetEntity): Long {
        return writableDatabase.insert(TABLE_PRESETS, null, preset.toValues())
    }

    fun updatePreset(preset: GoalPresetEntity) {
        writableDatabase.update(
            TABLE_PRESETS,
            preset.toValues(),
            "id = ?",
            arrayOf(preset.id.toString())
        )
    }

    fun deleteCustomPreset(id: Long) {
        writableDatabase.delete(
            TABLE_PRESETS,
            "id = ? AND is_built_in = 0",
            arrayOf(id.toString())
        )
    }

    fun getAllClips(): List<VoiceClipEntity> {
        val list = mutableListOf<VoiceClipEntity>()
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_CLIPS ORDER BY created_at_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(c.toClip())
            }
        }
        return list
    }

    fun insertClip(clip: VoiceClipEntity): Long {
        return writableDatabase.insert(TABLE_CLIPS, null, clip.toValues())
    }

    fun updateClipMetadata(id: Long, title: String, notes: String) {
        val cv = ContentValues().apply {
            put("title", title)
            put("notes", notes)
        }
        writableDatabase.update(TABLE_CLIPS, cv, "id = ?", arrayOf(id.toString()))
    }

    fun deleteClipById(id: Long) {
        writableDatabase.delete(TABLE_CLIPS, "id = ?", arrayOf(id.toString()))
    }

    private fun GoalPresetEntity.toValues() = ContentValues().apply {
        put("name", name)
        put("is_built_in", if (isBuiltIn) 1 else 0)
        put("pitch_min_hz", pitchMinHz)
        put("pitch_max_hz", pitchMaxHz)
        put("target_brightness_min", targetBrightnessMin)
        put("target_brightness_max", targetBrightnessMax)
        put("description", description)
    }

    private fun Cursor.toPreset() = GoalPresetEntity(
        id = getLong(getColumnIndexOrThrow("id")),
        name = getString(getColumnIndexOrThrow("name")),
        isBuiltIn = getInt(getColumnIndexOrThrow("is_built_in")) != 0,
        pitchMinHz = getFloat(getColumnIndexOrThrow("pitch_min_hz")),
        pitchMaxHz = getFloat(getColumnIndexOrThrow("pitch_max_hz")),
        targetBrightnessMin = getFloat(getColumnIndexOrThrow("target_brightness_min")),
        targetBrightnessMax = getFloat(getColumnIndexOrThrow("target_brightness_max")),
        description = getString(getColumnIndexOrThrow("description"))
    )

    private fun VoiceClipEntity.toValues() = ContentValues().apply {
        put("title", title)
        put("notes", notes)
        put("created_at_ms", createdAtEpochMs)
        put("duration_ms", durationMs)
        put("audio_file_path", audioFilePath)
        put("goal_preset_name", goalPresetName)
        put("goal_min_hz", goalMinHz)
        put("goal_max_hz", goalMaxHz)
        put("median_pitch_hz", medianPitchHz)
        put("mean_pitch_hz", meanPitchHz)
        put("min_pitch_hz", minPitchHz)
        put("max_pitch_hz", maxPitchHz)
        put("pitch_range_semitones", pitchRangeSemitones)
        put("pitch_variability_hz", pitchVariabilityHz)
        put("in_target_zone_pct", inTargetZonePercent)
        put("avg_brightness", avgBrightness)
        put("avg_centroid_hz", avgCentroidHz)
        put("avg_f1_hz", avgF1Hz)
        put("avg_f2_hz", avgF2Hz)
        put("avg_f3_hz", avgF3Hz)
        put("avg_delta_f_hz", avgDeltaFHz)
        put("avg_vtl_cm", avgVtlCm)
        put("avg_h1_h2_db", avgH1H2Db)
        put("avg_vocal_weight", avgVocalWeight)
        put("voiced_ratio", voicedRatio)
        put("pitch_contour", pitchContourEncoded)
        put("brightness_contour", brightnessContourEncoded)
    }

    private fun Cursor.toClip() = VoiceClipEntity(
        id = getLong(getColumnIndexOrThrow("id")),
        title = getString(getColumnIndexOrThrow("title")),
        notes = getString(getColumnIndexOrThrow("notes")),
        createdAtEpochMs = getLong(getColumnIndexOrThrow("created_at_ms")),
        durationMs = getLong(getColumnIndexOrThrow("duration_ms")),
        audioFilePath = getString(getColumnIndexOrThrow("audio_file_path")),
        goalPresetName = getString(getColumnIndexOrThrow("goal_preset_name")),
        goalMinHz = getFloat(getColumnIndexOrThrow("goal_min_hz")),
        goalMaxHz = getFloat(getColumnIndexOrThrow("goal_max_hz")),
        medianPitchHz = getFloat(getColumnIndexOrThrow("median_pitch_hz")),
        meanPitchHz = getFloat(getColumnIndexOrThrow("mean_pitch_hz")),
        minPitchHz = getFloat(getColumnIndexOrThrow("min_pitch_hz")),
        maxPitchHz = getFloat(getColumnIndexOrThrow("max_pitch_hz")),
        pitchRangeSemitones = getFloat(getColumnIndexOrThrow("pitch_range_semitones")),
        pitchVariabilityHz = getFloat(getColumnIndexOrThrow("pitch_variability_hz")),
        inTargetZonePercent = getFloat(getColumnIndexOrThrow("in_target_zone_pct")),
        avgBrightness = getFloat(getColumnIndexOrThrow("avg_brightness")),
        avgCentroidHz = getFloat(getColumnIndexOrThrow("avg_centroid_hz")),
        avgF1Hz = getFloat(getColumnIndexOrThrow("avg_f1_hz")),
        avgF2Hz = getFloat(getColumnIndexOrThrow("avg_f2_hz")),
        avgF3Hz = getFloat(getColumnIndexOrThrow("avg_f3_hz")),
        avgDeltaFHz = getFloat(getColumnIndexOrThrow("avg_delta_f_hz")),
        avgVtlCm = getFloat(getColumnIndexOrThrow("avg_vtl_cm")),
        avgH1H2Db = getFloat(getColumnIndexOrThrow("avg_h1_h2_db")),
        avgVocalWeight = getFloat(getColumnIndexOrThrow("avg_vocal_weight")),
        voicedRatio = getFloat(getColumnIndexOrThrow("voiced_ratio")),
        pitchContourEncoded = getString(getColumnIndexOrThrow("pitch_contour")),
        brightnessContourEncoded = getString(getColumnIndexOrThrow("brightness_contour"))
    )
}
