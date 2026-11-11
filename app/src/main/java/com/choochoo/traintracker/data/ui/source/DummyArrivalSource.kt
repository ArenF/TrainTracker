package com.choochoo.traintracker.data.ui.source

import com.choochoo.traintracker.data.ui.detail.ArrivalUiModel
import com.choochoo.traintracker.data.ui.detail.formatEta
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration.Companion.milliseconds

/** 1분 주기 갱신을 흉내 내는 더미. 어떤 역을 골라도 같은 데이터를 준다. */
class DummyArrivalSource : ArrivalSource {

    override fun observeArrivals(stationName: String): Flow<List<ArrivalUiModel>> = flow {
        while (true) {
            emit(SAMPLE)
            delay(60_000.milliseconds)
        }
    }

    private companion object {
        fun item(no: String, dest: String, sec: Int?, msg: String?, line: Int, last: Boolean = false) =
            ArrivalUiModel(no, dest, formatEta(sec, msg), line, last)

        val SAMPLE = listOf(
            item("2145", "성수행", 120, null, 0),
            item("2147", "성수행", 420, null, 0),
            item("2161", "신도림행", null, "진입", 0, last = true),   // 시간 없음 → 메시지 표시 + 막차 배지
            item("2146", "시청행", 45, null, 1),
            item("2148", "시청행", 300, null, 1)
        )
    }
}
