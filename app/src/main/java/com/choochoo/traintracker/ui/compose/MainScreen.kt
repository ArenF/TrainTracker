package com.choochoo.traintracker.ui.compose

import android.annotation.SuppressLint
import android.content.Context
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidViewBinding
import com.choochoo.traintracker.databinding.ActivityUiPreviewBinding
import com.choochoo.traintracker.ui.ScreenViewModel
import com.choochoo.traintracker.ui.Tab
import com.choochoo.traintracker.ui.search.StationSelectViewModel
import com.choochoo.traintracker.ui.tracking.TrackingCardData
import com.choochoo.traintracker.ui.tracking.TrackingViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainScreen(
    val context: Context,
    val screenViewModel: ScreenViewModel,
    val selection: StationSelectViewModel,
    val tracking: TrackingViewModel
) {

    //    하단 탭 색 (디자인 기준서: 2호선 초록 / 선택 배경 민트 / 보조 글자)
    private val NavSelected = Color(0xFF00A84D)
    private val NavIndicator = Color(0xFFE4F6EC)
    private val NavUnselected = Color(0xFF6E847C)

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @Composable
    fun Setup(
        modifier: Modifier = Modifier,
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = { NavFooter() }
        ) { innerPadding ->
//            지도는 padding 을 넣으면 중심이 무너지므로 전체 화면을 그대로 쓰고,
//            탭 바 높이는 지도 위에 떠 있는 카드만 피하도록 따로 넘긴다
            SwitchableScreen(
                modifier = modifier,
                bottomInset = innerPadding.calculateBottomPadding()
            )
        }
    }


    @Composable
    private fun SwitchableScreen(
        modifier: Modifier = Modifier,
//        지도 아래를 덮는 탭 바 높이 (추적 카드를 그만큼 올린다)
        bottomInset: Dp = 0.dp
    ) {
        val mapCanvas = remember {
            MapCanvas(
                context = context,
                onStationClick = { stationName -> selection.select(stationName) }
            )
        }

        val trackingCard by tracking.cardData.collectAsState()
        val trains by tracking.trains.collectAsState()

//            바깥에서 온 초점 요청을 지도에 전달한다.
        LaunchedEffect(Unit) {
            launch {
                selection.focus.filterNotNull().collectLatest {
                    selection.consumeFocus()
                    mapCanvas.focusOn(it)
                }
            }
//            추적을 시작하면(열차 번호가 생기거나 바뀜) 따라가기를 켜고, 끝나면 끈다.
//            (SubwayMap 안에서 하면 탭을 옮겼다 올 때마다 다시 켜져서 여기서 한다)
            launch {
                tracking.request
                    .map { request -> request?.trainNo }
                    .distinctUntilChanged()
                    .collect { trainNo ->
                        if (trainNo != null) {
                            mapCanvas.follow()
                        }
                        else {
                            mapCanvas.unfollow()
                        }
                    }
            }
        }

        Column(
            modifier = modifier.fillMaxSize()
        ) {
 //            캔버스 화면
            when (screenViewModel.curTab) {
                Tab.MAP -> {
                    mapCanvas.SubwayMap(
                        modifier = modifier,
                        trains = trains,
                        trackingCardData = trackingCard,
                        onStopTracking = { tracking.stop() },
                        bottomInset = bottomInset
                    )
                }
                Tab.SEARCH -> {
                    AndroidViewBinding(
                        factory = ActivityUiPreviewBinding::inflate,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    @Composable
    fun NavFooter() {
//            MainActivity 가 이미 시스템 바 여백을 주므로 탭에서는 여백을 다시 넣지 않는다
        val navItemColors = NavigationBarItemDefaults.colors(
            selectedIconColor = NavSelected,
            selectedTextColor = NavSelected,
            indicatorColor = NavIndicator,
            unselectedIconColor = NavUnselected,
            unselectedTextColor = NavUnselected
        )

        val curTab = screenViewModel.curTab

        NavigationBar(
            containerColor = Color.White,
            windowInsets = WindowInsets(0, 0, 0, 0),
        ) {
            NavigationBarItem(
                selected = curTab == Tab.MAP,
                onClick = {
                    if (curTab != Tab.MAP)
                    screenViewModel.showMap()
                },
                icon = { Icon(Icons.Filled.Map, contentDescription = "지도") },
                label = { Text("지도") },
                colors = navItemColors
            )
            NavigationBarItem(
                selected = curTab == Tab.SEARCH,
                onClick = {
                    screenViewModel.showSearch()
                },
                icon = { Icon(Icons.Filled.Search, contentDescription = "검색") },
                label = { Text("검색") },
                colors = navItemColors
            )
        }
    }
}
