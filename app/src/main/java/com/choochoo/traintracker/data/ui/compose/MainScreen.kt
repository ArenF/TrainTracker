package com.choochoo.traintracker.data.ui.compose

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidViewBinding
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.choochoo.traintracker.databinding.ActivityUiPreviewBinding
import android.util.Log
import androidx.compose.runtime.LaunchedEffect
import com.choochoo.traintracker.data.dao.FirebaseTrainDao
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.repository.TrainRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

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

//        열차 위치: 1분마다 Firebase 에서 다시 받아온다 (서버 갱신 주기와 동일)
        val trainRepository = remember { TrainRepository(FirebaseTrainDao()) }
        var trains by remember { mutableStateOf<List<Train>>(emptyList()) }
        LaunchedEffect(Unit) {
            while (true) {
                try {
                    trains = trainRepository.getTrains()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("TrainMap", "열차 위치 불러오기 실패: ${e.message}", e)
                }
                delay(60_000L)
            }
        }

        Box(
            modifier = modifier.fillMaxSize(),
        ) {
            when (curScreen) {
                SCREEN.COMPOSE -> {
                    canvasCompose.SubwayMap(modifier.fillMaxSize(), trains = trains)
                    IconButton(
                        modifier = Modifier
                            .size(64.dp)
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        shape = CircleShape,
                        enabled = true,
                        onClick = {
                            curScreen = SCREEN.VIEW
                        },
                        colors = IconButtonColors(
                            containerColor = Color.Blue,
                            contentColor = Color.White,
                            disabledContainerColor = Color.Transparent,
                            disabledContentColor = Color.Transparent
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "검색",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                SCREEN.VIEW -> {
                    BackHandler {
                        if (navController == null || !(navController!!.popBackStack())) {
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