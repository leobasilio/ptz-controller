package br.com.leobasilio.ptzapp.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import androidx.core.content.edit

class CameraRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getAll(): List<Camera> {
        val json = prefs.getString(KEY_CAMERAS, null) ?: return emptyList()
        val type = object : TypeToken<List<Camera>>() {}.type
        return gson.fromJson(json, type) ?: emptyList()
    }

    fun add(camera: Camera) {
        save(getAll() + camera)
    }

    fun remove(id: String) {
        save(getAll().filter { it.id != id })
    }

    private fun save(cameras: List<Camera>) {
        prefs.edit { putString(KEY_CAMERAS, gson.toJson(cameras)) }
    }

    companion object {
        private const val PREFS_NAME = "ptz_cameras"
        private const val KEY_CAMERAS = "cameras"
    }
}
