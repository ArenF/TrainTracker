package com.choochoo.traintracker.data.ui.compose

import android.content.Context
import android.view.View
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidViewBinding
import androidx.navigation.fragment.NavHostFragment
import com.choochoo.traintracker.databinding.ActivityUiPreviewBinding
import com.choochoo.traintracker.R
import com.choochoo.traintracker.data.ui.SCREEN
import com.choochoo.traintracker.data.ui.ScreenMananger

class MainScreen(
    val context: Context,
    val screenManager: ScreenMananger
) {

    //    하단 탭 색 (디자인 기준서: 2호선 초록 / 선택 배경 민트 / 보조 글자)
    private val NavSelected = Color(0xFF00A84D)
    private val NavIndicator = Color(0xFFE4F6EC)
    private val NavUnselected = Color(0xFF6E847C)

    @Composable
    fun Setup(
        modifier: Modifier = Modifier,
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize(),
            bottomBar = { NavFooter() }
        ) { innerPadding ->
            SwitchableScreen(modifier, innerPadding)
        }
    }


    @Composable
    private fun SwitchableScreen(
        modifier: Modifier = Modifier,
        innerPadding: PaddingValues,
    ) {
        Column(
            modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (screenManager.curScreen == SCREEN.MAP) {
                MapCanvas(context).SubwayMap()
            }
 //            캔버스 화면
            AndroidViewBinding(
                factory = ActivityUiPreviewBinding::inflate,
                modifier = Modifier.fillMaxSize()
            ) {
                val navHost = navHostUiPreview.getFragment<NavHostFragment>()
                screenManager.navController = navHost.navController

                root.visibility = if (screenManager.curScreen == SCREEN.MAP) View.GONE else View.VISIBLE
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

        val curScreen = screenManager.curScreen
        val navController = screenManager.navController

        NavigationBar(
            containerColor = Color.White,
            windowInsets = WindowInsets(0, 0, 0, 0),

        ) {
            NavigationBarItem(
                selected = curScreen == SCREEN.MAP,
                onClick = { screenManager.switchTo(SCREEN.MAP) },
                icon = { Icon(Icons.Filled.Map, contentDescription = "지도") },
                label = { Text("지도") },
                colors = navItemColors
            )
            NavigationBarItem(
                selected = curScreen == SCREEN.SEARCH,
                onClick = {
                    if (curScreen == SCREEN.SEARCH) {
                        navController?.popBackStack(R.id.searchFragment, false)
                    } else {
                        screenManager.switchTo(SCREEN.SEARCH)
                    }
                },
                icon = { Icon(Icons.Filled.Search, contentDescription = "검색") },
                label = { Text("검색") },
                colors = navItemColors
            )
        }
    }
}
