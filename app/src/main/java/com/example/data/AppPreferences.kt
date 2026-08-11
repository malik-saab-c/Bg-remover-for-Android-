package com.example.data

import android.content.Context
import android.content.SharedPreferences

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("bg_remover_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_MODEL_PATH = "active_model_path"
        private const val KEY_MODEL_NAME = "active_model_name"
        private const val KEY_MODEL_SIZE = "active_model_size"
        private const val KEY_MODEL_SHAPE = "active_model_shape"
    }

    fun saveModelDetails(path: String, fileName: String, sizeMb: Float, shapeStr: String) {
        prefs.edit()
            .putString(KEY_MODEL_PATH, path)
            .putString(KEY_MODEL_NAME, fileName)
            .putFloat(KEY_MODEL_SIZE, sizeMb)
            .putString(KEY_MODEL_SHAPE, shapeStr)
            .apply()
    }

    fun getSavedModelPath(): String? = prefs.getString(KEY_MODEL_PATH, null)
    fun getSavedModelName(): String? = prefs.getString(KEY_MODEL_NAME, null)
    fun getSavedModelSize(): Float = prefs.getFloat(KEY_MODEL_SIZE, 0f)
    fun getSavedModelShape(): String? = prefs.getString(KEY_MODEL_SHAPE, null)

    fun clearSavedModel() {
        prefs.edit().clear().apply()
    }
}
