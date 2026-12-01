package com.choochoo.traintracker.ui.source

import android.util.Log
import com.choochoo.traintracker.data.repository.ArrivalRepository
import com.choochoo.traintracker.ui.detail.ArrivalUiModel
import com.choochoo.traintracker.ui.mapper.ArrivalMapper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.merge

/**
 * ArrivalRepository(Firebase)를 일정 간격으로 다시 읽어 흘려보낸다.
 *
 * - 구독하는 동안만 동작한다. 시트가 화면에서 사라지면 ViewModel의 WhileSubscribed 설정으로 조회가 멈춘다.
 * - 역이 바뀌면 호출하는 쪽(flatMapLatest)이 이전 반복을 취소한다.
 * - 조회가 실패하면 직전 정상 값을 유지한다. 처음부터 실패하면 빈 목록을 한 번 내보내 로딩에서 빠져나오게 한다.
 */
class RealtimeArrivalSource(
    private val repository: ArrivalRepository,
    private val intervalMs: Long = DEFAULT_INTERVAL_MS
) : ArrivalSource {

    override fun observeArrivals(stationName: String, lineNames: List<String>, refreshes: Flow<Unit>): Flow<List<ArrivalUiModel>> = flow {
        var hasData = false
        val ticks = flow {
            emit(Unit)
            while (true) {
                delay(intervalMs)
                emit(Unit)
            }
        }
        merge(ticks, refreshes).collect {
            val result = try {
                ArrivalMapper.toUiModels(repository.getArrivals(stationName, lineNames))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "도착 정보 조회 실패: $stationName", e)
                null
            }
            if (result != null) {
                emit(result)
                hasData = true
            } else if (!hasData) {
                emit(emptyList())
                hasData = true
            }
        }
    }.flowOn(Dispatchers.IO)

    private companion object {
        const val TAG = "ArrivalSource"
        const val DEFAULT_INTERVAL_MS = 30_000L
    }
}
