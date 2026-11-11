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
import androidx.compose.runtime.mutableIntStateOf

enum class SCREEN {
    COMPOSE, VIEW
}

//    데모 열차: 발표 시연용. false 로 바꾸면 데모 열차가 사라진다.
private const val DEMO_TRAIN = true
private const val DEMO_STEP_MS = 2_000L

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

//        데모 열차: DEMO_STEP_MS 마다 본선을 따라 다음 역으로 한 칸씩 이동 (외선, 시계 방향)
        val ring = canvasCompose.ringStationNames
        var demoIndex by remember { mutableIntStateOf(0) }
        if (DEMO_TRAIN) {
            LaunchedEffect(Unit) {
                while (true) {
                    delay(DEMO_STEP_MS)
                    demoIndex = (demoIndex + 1) % ring.size
                }
            }
        }
        val demoTrain = Train(
            trainNo = "DEMO",
            statnNm = ring[demoIndex],
            updnLine = 1,
            trainSttus = 1,
            statnTnm = "",
            recptnDt = ""
        )
        val mapTrains = if (DEMO_TRAIN) trains + demoTrain else trains

        Box(
            modifier = modifier.fillMaxSize(),
        ) {
            when (curScreen) {
                SCREEN.COMPOSE -> {
                    canvasCompose.SubwayMap(modifier.fillMaxSize(), trains = mapTrains)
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