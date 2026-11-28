package com.choochoo.traintracker.ui.compose.feature

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

class MapTracker {

    @Composable
    fun TrackingUI(
        modifier: Modifier = Modifier
    ) {

    }

    @Composable
    fun CancelButton(
        modifier: Modifier = Modifier
    ) {
        Button(
            modifier = modifier,
            onClick = {}
        ) {
            Text("추적 해제.")
        }
    }
}