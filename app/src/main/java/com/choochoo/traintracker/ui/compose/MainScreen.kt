package com.choochoo.traintracker.ui.compose

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidViewBinding
import com.choochoo.traintracker.databinding.ActivityUiPreviewBinding
import com.choochoo.traintracker.ui.ScreenViewModel
import com.choochoo.traintracker.ui.Tab
import com.choochoo.traintracker.ui.compose.feature.ResetScaleButton
import com.choochoo.traintracker.ui.search.StationSelectViewModel
import com.choochoo.traintracker.ui.sheet.StationDetailSheet
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class MainScreen(
    val context: Context,
    val screenViewModel: ScreenViewModel,
    val selection: StationSelectViewModel,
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
        ) { _ -> //padding을 넣으면 중심이 무너지기에 무시용으로 언더바 처리.
            SwitchableScreen(modifier)
        }
    }


    @Composable
    private fun SwitchableScreen(
        modifier: Modifier = Modifier
    ) {
        val mapCanvas = remember {
            MapCanvas(
                context = context,
                onStationClick = { stationName -> selection.select(stationName) }
            )
        }

//            바깥에서 온 초점 요청을 지도에 전달한다.
        LaunchedEffect(Unit) {
            launch { selection.focus.filterNotNull().collect { mapCanvas.focusOn(it); selection.consumeFocus() } }
        }

        Column(
            modifier = modifier.fillMaxSize()
        ) {
 //            캔버스 화면
            when (screenViewModel.curTab) {
                Tab.MAP -> {
                    mapCanvas.SubwayMap(
                        modifier = modifier
                    )
                }
                Tab.SEARCH -> {
                    AndroidViewBinding(
                        factory = ActivityUiPreviewBinding::inflate,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    return@Column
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
