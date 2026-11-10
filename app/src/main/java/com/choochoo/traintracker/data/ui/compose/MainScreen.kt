package com.choochoo.traintracker.data.ui.compose

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidViewBinding
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.choochoo.traintracker.databinding.ActivityUiPreviewBinding

enum class SCREEN {
    COMPOSE, VIEW
}

class MainScreen(
    val canvasCompose: MapCanvas,
) {

    @Composable
    fun Setup(
        modifier:Modifier = Modifier,
    ) {
        var curScreen by remember { mutableStateOf(SCREEN.COMPOSE) }
        var navController by remember { mutableStateOf<NavController?>(null) }

        Box(
            modifier = modifier.fillMaxSize(),
        ) {
            when (curScreen) {
                SCREEN.COMPOSE -> {
                    canvasCompose.SubwayMap(modifier.fillMaxSize())
                    Button(
                        modifier = Modifier
                            .size(48.dp)
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        shape = CircleShape,
                        enabled = true,
                        onClick = {
                            curScreen = SCREEN.VIEW
                        }
                    ) {
                        Text("+")
                    }
                }
                SCREEN.VIEW -> {
                    BackHandler {
                        val nav = navController
                        if (nav == null || !nav.popBackStack()) {
                            curScreen = SCREEN.COMPOSE
                        }
                    }
                    AndroidViewBinding(
                        ActivityUiPreviewBinding::inflate,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val navHost = navHostUiPreview.getFragment<NavHostFragment>()
                        navController = navHost.navController
                    }
                }
            }
        }
    }
}