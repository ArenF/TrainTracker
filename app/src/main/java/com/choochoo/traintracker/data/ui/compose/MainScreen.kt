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
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.graphics.Color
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
import android.util.Log
import androidx.compose.runtime.LaunchedEffect
import com.choochoo.traintracker.data.dao.FirebaseTrainDao
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.repository.TrainRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableIntStateOf
import com.choochoo.traintracker.R

enum class SCREEN {
    COMPOSE, VIEW
}

//    데모 열차: 발표 시연용. false 로 바꾸면 데모 열차가 사라진다.
private const val DEMO_TRAIN = true
private const val DEMO_STEP_MS = 2_000L

//    하단 탭 색 (디자인 기준서: 2호선 초록 / 선택 배경 민트 / 보조 글자)
private val NavSelected = Color(0xFF00A84D)
private val NavIndicator = Color(0xFFE4F6EC)
private val NavUnselected = Color(0xFF6E847C)

class MainScreen(
    val canvasCompose: MapCanvas,
) {

    @Composable
    fun Setup(
        modifier: Modifier = Modifier,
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
                    SCREEN.COMPOSE -> canvasCompose.SubwayMap(Modifier.fillMaxSize(), trains = mapTrains)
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

//            MainActivity 가 이미 시스템 바 여백을 주므로 탭에서는 여백을 다시 넣지 않는다
            val navItemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = NavSelected,
                selectedTextColor = NavSelected,
                indicatorColor = NavIndicator,
                unselectedIconColor = NavUnselected,
                unselectedTextColor = NavUnselected
            )
            NavigationBar(
                containerColor = Color.White,
                windowInsets = WindowInsets(0, 0, 0, 0)
            ) {
                NavigationBarItem(
                    selected = curScreen == SCREEN.COMPOSE,
                    onClick = {
                        navController = null
                        curScreen = SCREEN.COMPOSE
                    },
                    icon = { Icon(Icons.Filled.Map, contentDescription = "지도") },
                    label = { Text("지도") },
                    colors = navItemColors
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
                    label = { Text("검색") },
                    colors = navItemColors
                )
            }
        }
    }
}
