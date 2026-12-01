package com.choochoo.traintracker.ui.tracking

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.choochoo.traintracker.data.dao.FirebaseArrivalDao
import com.choochoo.traintracker.data.dao.FirebaseTrainDao
import com.choochoo.traintracker.data.model.Arrival
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.repository.ArrivalRepository
import com.choochoo.traintracker.data.repository.TrainRepository
import com.choochoo.traintracker.data.station.StationCatalogLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.collections.emptyList
import kotlin.time.Duration.Companion.milliseconds

data class TrackRequest(val trainNo: String, val stationName: String)

/**
 * 시트의 추적 버튼 -> 지도(MainScreen)로 전달하는 Activity 공유 ViewModel.
 * MainScreen 이 사용하는 request / consume() 과 같은 형태다.
 */
class TrackingViewModel(app: Application) : AndroidViewModel(app) {

    private val trainRepository = TrainRepository(FirebaseTrainDao())
    private val arrivalRepository = ArrivalRepository(FirebaseArrivalDao())
    private val catalog = StationCatalogLoader.get(app)

    private val _trains = MutableStateFlow<List<Train>>(emptyList())
    val trains: StateFlow<List<Train>> = _trains

    private val _arrival = MutableStateFlow<List<Arrival>>(emptyList())
    private val arrivals: StateFlow<List<Arrival>> = _arrival

//    추적 요청
    private val _request = MutableStateFlow<TrackRequest?>(null)
    val request: StateFlow<TrackRequest?> = _request

    private val targetArrivals = MutableStateFlow<List<Arrival>>(emptyList())

//    추적 구간의 역 목록. track() 후 열차를 처음 찾은 갱신에서 한 번 정하고 고정한다
    private val fixedStations = MutableStateFlow<List<String>?>(null)
//    목표 역 도착 정보 저장 서버 시간
    private val arrivalUpdatedAt = MutableStateFlow<Long?>(null)

//    카드에 보여줄 상태. 추적 중이 아니면 null
    val cardData: StateFlow<TrackingCardData?> =
        combine(
            _trains, _request,
            targetArrivals, fixedStations, arrivalUpdatedAt
        ) { trains, request, arrivals, stations, updatedAt ->
            request?.let { buildCardState(it, trains, arrivals, stations, updatedAt) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            while (isActive) {
                refresh()
                delay(REFRESH_MS.milliseconds)
            }
        }
    }

    private suspend fun refresh() {
        try {
            _trains.value = trainRepository.getTrains()
            _request.value?.let {
                targetArrivals.value = arrivalRepository.getArrivals(it.stationName)
                arrivalUpdatedAt.value = arrivalRepository.getArrivalUpdatedAt()
            }
            fixPathIfNeeded()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("TrackingViewModel", "추적 데이터 갱신 실패 : $e")
        }
    }

//    추적 중인데 아직 구간이 없으면, 지금 열차 위치에서 목표 역까지 경로를 만들어 고정한다.
//    열차를 못 찾거나 경로가 안 나오면 다음 갱신에서 다시 시도한다.
    private fun fixPathIfNeeded() {
        val req = _request.value ?: return
        if (fixedStations.value != null) return
        val train = _trains.value.find { it.trainNo == req.trainNo } ?: return
        val current = stationName(train) ?: return
        fixedStations.value = pathTo(current, req.stationName, train.updnLine, terminalOf(train))
            .takeIf { it.isNotEmpty() }
    }

    fun track(trainNo: String, stationName: String) {
        _request.value = TrackRequest(trainNo, stationName)
        targetArrivals.value = emptyList()
        fixedStations.value = null
        arrivalUpdatedAt.value = null
        viewModelScope.launch { refresh() }
    }
    fun stop() {
        _request.value = null
        targetArrivals.value = emptyList()
        fixedStations.value = null
        arrivalUpdatedAt.value = null
    }

//    역 이름의 괄호 부분 제거 (예: "신촌(지하)" → "신촌")
    private fun stationName(train: Train): String? =
        train.statnNm.substringBefore("(").trim().takeIf { it.isNotEmpty() }

//    종착역 이름 ("성수종착" → "성수"). 없으면 null
    private fun terminalOf(train: Train): String? =
        train.statnTnm.removeSuffix("종착").trim().takeIf { it.isNotEmpty() }

//    열차 진행 방향의 다음 역. updnLine 0 = nextOf 방향, 1 = prevOf 방향 (11/22 실데이터 대조, 본선 기준)
    private fun forward(name: String, updnLine: Int): String? =
        if (updnLine == 0) catalog.nextOf(name) else catalog.prevOf(name)

//    열차 진행 방향으로 현재 역부터 목표 역까지의 역 이름 (양 끝 포함).
//    목표 역보다 종착역을 먼저 만나면 그 열차는 목표 역까지 안 가므로 빈 목록.
//    (순환선에서 노선을 한 바퀴 도는 경로가 만들어지지 않게 막는다)
    private fun pathTo(from: String, to: String, updnLine: Int, terminal: String?): List<String> {
        val path = mutableListOf(from)
        var cur = from
        while (cur != to) {
            if (cur == terminal || path.size > MAX_STOPS) return emptyList()
            cur = forward(cur, updnLine) ?: return emptyList()
            path += cur
        }
        return path
    }

    private fun parseTime(recptnDt: String): LocalDateTime? =
        runCatching { LocalDateTime.parse(recptnDt, TIME_FORMAT) }.getOrNull()

    private fun isStale(receivedAt: LocalDateTime?): Boolean =
        receivedAt != null && Duration.between(receivedAt, LocalDateTime.now(SEOUL)) > STALE

    private fun buildCardState(
        req: TrackRequest,
        trains: List<Train>,
        arrivals: List<Arrival>,
        stations: List<String>?,
        updatedAt: Long?,
    ): TrackingCardData {
        val train = trains.find { it.trainNo == req.trainNo }
        val current: String? = train?.let { stationName(it) }
        val receivedAt = train?.let { parseTime(it.recptnDt) }
//        고정된 구간에서 지금 몇 번째인지. 구간 밖이면 null
        val path: TrackPath? = stations?.let { fixed ->
            val currentIndex: Int? = current?.let { name -> fixed.indexOf(name).takeIf { index -> index >= 0 } }
            TrackPath(
                stations = fixed,
                currentIndex = currentIndex,
            )
        }

        return TrackingCardData(
            trainNo = req.trainNo,
            destination = train?.statnTnm?.removeSuffix("종착")?.let { "${it}행" }.orEmpty(),
            targetStation = req.stationName,
            updnLine = train?.updnLine,
            currentStation = current,
            trainStatus = train?.getTrainStatus(),
            path = path,
            leftSeconds = arrivals.find { it.btrainNo == req.trainNo }?.barvlDt,
            leftSecondsAt = updatedAt,
            receivedAt = receivedAt,
            isStale = isStale(receivedAt),
        )
    }

    companion object {
        private const val REFRESH_MS = 30_000L
        private val TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        private val SEOUL = ZoneId.of("Asia/Seoul")
        private val STALE = Duration.ofMinutes(3)
        private const val STALE_MS = 3 * 60_000L
        private const val MAX_STOPS = 60
    }
}
