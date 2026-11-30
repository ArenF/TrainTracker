package com.choochoo.traintracker.ui.source

import com.choochoo.traintracker.ui.detail.ArrivalUiModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * 시트가 쓰는 도착 정보.
 * 구현: RealtimeArrivalSource (ArrivalRepository를 감싸 주기적으로 갱신)
 * 인터페이스로 둔 이유: 테스트에서 가짜 구현으로 갈아 끼울 수 있게 하려는 것.
 */
interface ArrivalSource {
    fun observeArrivals(
        stationName: String,
        lineNames: List<String>,
        refreshes: Flow<Unit> = emptyFlow()
    ): Flow<List<ArrivalUiModel>>
}
