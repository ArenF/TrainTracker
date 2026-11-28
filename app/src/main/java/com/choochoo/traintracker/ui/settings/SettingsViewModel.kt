package com.choochoo.traintracker.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.choochoo.traintracker.data.repository.AppSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val appSettingsRepository = AppSettingsRepository(application)
    private val _favoriteStations = MutableStateFlow(appSettingsRepository.getFavoriteList())

    val favoriteStations: StateFlow<List<String>> = _favoriteStations

    fun favoriteSave(stationName: String) {
        val updated = _favoriteStations.value.toMutableList()

        if (stationName in updated) {
            updated.remove(stationName)
        } else {
            updated.add(stationName)
        }

        appSettingsRepository.setFavoriteList(updated)
        _favoriteStations.value = updated
    }
}
