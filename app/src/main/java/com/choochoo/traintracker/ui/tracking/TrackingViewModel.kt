package com.choochoo.traintracker.ui.tracking

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.choochoo.traintracker.data.dao.FirebaseArrivalDao
import com.choochoo.traintracker.data.dao.FirebaseTrainDao
import com.choochoo.traintracker.data.model.Arrival
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.repository.ArrivalRepository
import com.choochoo.traintracker.data.repository.TrainRepository
import com.choochoo.traintracker.data.station.StationCatalog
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
import java.text.SimpleDateFormat
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone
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

//    카드에 보여줄 상태. 추적 중이 아니면 null
    val cardData: StateFlow<TrackingCardData?> =
        combine(_trains, _request, targetArrivals) { trains, request, arrivals ->
            request?.let { buildCardState(it, trains, arrivals) }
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
            _request.value?.let { targetArrivals.value = arrivalRepository.getArrivals(it.stationName) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("TrackingViewModel", "추적 데이터 갱신 실패 : $e")
        }
    }

    fun track(trainNo: String, stationName: String) {
        _request.value = TrackRequest(trainNo, stationName)
        targetArrivals.value = emptyList()
        viewModelScope.launch { refresh() }
    }
    fun stop() {
        _request.value = null
        targetArrivals.value = emptyList()
    }

    private fun countStops(from: String, to: String, updnLine: Int): Int? {
        var cur = from
        repeat(MAX_STOPS) { i ->
            if (cur == to) return i
            cur = (if (updnLine == 0) catalog.nextOf(cur) else catalog.prevOf(cur)) ?: return null
        }
        return null
    }

    private fun parseTime(recptnDt: String): LocalDateTime? =
        runCatching { LocalDateTime.parse(recptnDt, TIME_FORMAT) }.getOrNull()

    private fun isStale(receivedAt: LocalDateTime?): Boolean =
        receivedAt != null && Duration.between(receivedAt, LocalDateTime.now(SEOUL)) > STALE

    private fun buildCardState(req: TrackRequest, trains: List<Train>, arrivals: List<Arrival>): TrackingCardData {
        val train = trains.find { it.trainNo == req.trainNo }
        val current: String? = train?.statnNm?.substringBefore("(")?.trim()
        val receivedAt = train?.let { parseTime(it.recptnDt) }

        return TrackingCardData(
            trainNo = req.trainNo,
            destination = train?.statnTnm?.removeSuffix("종착")?.let { "${it}행" }.orEmpty(),
            targetStation = req.stationName,
            currentStation = current,
            trainStatus = train?.getTrainStatus(),
            remainingStationCount = if (train != null && current != null) countStops(current, req.stationName, train.updnLine) else null,
            leftSeconds = arrivals.find { it.btrainNo == req.trainNo }?.barvlDt,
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
