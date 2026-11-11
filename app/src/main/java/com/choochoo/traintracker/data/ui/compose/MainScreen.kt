package com.choochoo.traintracker.data.ui.compose

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidViewBinding
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.choochoo.traintracker.databinding.ActivityUiPreviewBinding
import com.choochoo.traintracker.R

enum class SCREEN {
    COMPOSE, VIEW
}

class MainScreen(
    val canvasCompose: MapCanvas,
) {

    @Composable
    fun Setup(
        modifier: Modifier = Modifier,
    ) {
        var curScreen by remember { mutableStateOf(SCREEN.COMPOSE) }
        var navController by remember { mutableStateOf<NavController?>(null) }

        if (curScreen == SCREEN.VIEW) {
            BackHandler {
                if (navController?.popBackStack() != true) {
                    navController = null
                    curScreen = SCREEN.COMPOSE
                }
            }
        }

        Column(modifier = modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                when (curScreen) {
                    SCREEN.COMPOSE -> canvasCompose.SubwayMap(Modifier.fillMaxSize())
                    SCREEN.VIEW -> AndroidViewBinding(
                        ActivityUiPreviewBinding::inflate,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        navController = navHostUiPreview
                            .getFragment<NavHostFragment>()
                            .navController
                    }
                }
            }

            NavigationBar {
                NavigationBarItem(
                    selected = curScreen == SCREEN.COMPOSE,
                    onClick = {
                        navController = null
                        curScreen = SCREEN.COMPOSE
                    },
                    icon = { Icon(Icons.Filled.Map, contentDescription = "지도") },
                    label = { Text("지도") }
                )
                NavigationBarItem(
                    selected = curScreen == SCREEN.VIEW,
                    onClick = {
                        if (curScreen == SCREEN.VIEW) {
                            navController?.popBackStack(R.id.searchFragment, false)
                        } else {
                            navController = null
                            curScreen = SCREEN.VIEW
                        }
                    },
                    icon = { Icon(Icons.Filled.Search, contentDescription = "검색") },
                    label = { Text("검색") }
                )
            }
        }
    }
}
