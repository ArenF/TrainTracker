package com.choochoo.traintracker.data.repository

import android.app.Activity
import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.content.SharedPreferences
import org.json.JSONArray
import androidx.core.content.edit

// 확장: 다크모드 구현
class AppSettingsRepository(context: Context) {
    val settingsPrefs: SharedPreferences = context.getSharedPreferences("app_settings", MODE_PRIVATE)

    fun getFavoriteList(): List<String> {
        val favoriteList = settingsPrefs.getString("favorite_stations","[]") ?: "[]"

        val array = JSONArray(favoriteList)
        return List (array.length()) {index -> array.getString(index)}
    }

    fun setFavoriteList(favoriteList: List<String>) {
        val array = JSONArray(favoriteList).toString()
        settingsPrefs.edit { putString("favorite_stations", array) }
    }

}
