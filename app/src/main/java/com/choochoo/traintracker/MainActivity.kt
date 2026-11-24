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
import com.choochoo.traintracker.data.ui.ScreenViewModel
import com.choochoo.traintracker.data.ui.compose.MainScreen
import com.choochoo.traintracker.data.ui.search.StationSelectViewModel
import com.choochoo.traintracker.data.ui.sheet.StationDetailSheet
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {


    private val screenViewModel = ScreenViewModel()
//    검색 화면·지도·시트가 함께 쓰는 역 선택 (Activity 범위, Fragment 에서는 activityViewModels)
    private val selection: StationSelectViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val screen = remember { MainScreen(context, screenViewModel) { selection.select(it) } }
                screen.Setup()
            }
        }
        findViewById<FrameLayout>(R.id.compose_container).addView(composeView)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        lifecycleScope.launch {
            Log.d("TrainTest", "앱 실행 확인")

            try {
                val dao = FirebaseTrainDao()
                val repository = TrainRepository(dao)
                val trains = repository.getTrains()

                // Firebase 열차 정보 확인
                //줄이 안 맞는건 죄송합니다.
                for (train in trains) {
                    Log.d(
                        "TrainTest",
                        "열차번호: ${train.trainNo}, " +
                                "현재역: ${train.statnNm}, " +
                                "종착역: ${train.statnTnm}, " +
                                "방향: ${train.formatDirection()}, " +
                                "상태: ${train.getTrainStatus()}"
                    )
                }

                // Firebase 도착 정보 확인
                Log.d("ArrivalTest", "도착 정보 조회 시작")

                val arrivalDao = FirebaseArrivalDao()
                val arrivalRepository = ArrivalRepository(arrivalDao)
                val arrivals = arrivalRepository.getArrivals("신도림")

                Log.d("ArrivalTest", "도착 정보 개수: ${arrivals.size}")

                for (arrival in arrivals) {

                    val minutes = arrival.barvlDt / 60
                    val seconds = arrival.barvlDt % 60

                    val arrivalTimeText = "${minutes}분 ${seconds}초"

                    Log.d(
                        "ArrivalTest",
                        "역 이름: ${arrival.statnNm}, " +
                                "열차 번호: ${arrival.btrainNo}, " +
                                "도착 메시지: ${arrival.arvlMsg2}, " +
                                "남은 시간: $arrivalTimeText"
                    )
                }

            } catch (e: Exception) {
                Log.e("TrainTest", "오류 발생: ${e.message}", e)
            }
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
