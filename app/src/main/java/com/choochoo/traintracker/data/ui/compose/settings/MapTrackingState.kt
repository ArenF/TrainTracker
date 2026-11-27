package com.choochoo.traintracker.data.ui.compose.settings

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Stable
class MapTrackingState {
    var isTracking by mutableStateOf(false)


}