package com.choochoo.traintracker.data.ui.compose.feature

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

class MapTracker {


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