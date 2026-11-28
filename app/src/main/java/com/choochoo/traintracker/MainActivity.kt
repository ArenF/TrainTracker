package com.choochoo.traintracker

import android.os.Bundle
import android.util.Log
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.choochoo.traintracker.data.dao.FirebaseArrivalDao
import com.choochoo.traintracker.data.dao.FirebaseTrainDao
import com.choochoo.traintracker.data.repository.ArrivalRepository
import com.choochoo.traintracker.data.repository.TrainRepository
import com.choochoo.traintracker.ui.ScreenViewModel
import com.choochoo.traintracker.ui.compose.MainScreen
import com.choochoo.traintracker.ui.search.StationSelectViewModel
import com.choochoo.traintracker.ui.sheet.StationDetailSheet
import com.choochoo.traintracker.ui.sheet.StationSheetViewModel
import com.choochoo.traintracker.ui.tracking.TrackingViewModel
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {


    private val screenViewModel = ScreenViewModel()
//    검색 화면·지도·시트가 함께 쓰는 역 선택 (Activity 범위, Fragment 에서는 activityViewModels)
    private val selection: StationSelectViewModel by viewModels()
    private val sheetViewer: StationSheetViewModel by viewModels()
//    TODO: 추적모드용 변수 미리 생성
    private val tracking: TrackingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val screen = remember { MainScreen(context, screenViewModel, selection) }
                screen.Setup()
            }
        }
        findViewById<FrameLayout>(R.id.compose_container).addView(composeView)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

//        역 선택(지도 탭·검색 결과): 지도 탭으로 전환 -> 상세 시트 표시
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                selection.selected.collect { name ->
                    name ?: return@collect
                    screenViewModel.showMap()
                    StationDetailSheet.show(supportFragmentManager, name)
                    selection.consume()
                }
            }
        }
    }
}
