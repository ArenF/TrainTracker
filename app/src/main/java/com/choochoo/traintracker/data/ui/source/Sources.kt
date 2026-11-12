package com.choochoo.traintracker.data.ui.source

import com.choochoo.traintracker.data.model.StationInfo
import com.choochoo.traintracker.data.ui.detail.ArrivalUiModel
import kotlinx.coroutines.flow.Flow

/**
 * 검색 뷰가 쓰는 역 목록.
 * Phase 1: DummyStationSource (하드코딩 43개 역)
 * Phase 2: assets 번들 JSON(T2, 역할 4 소유)을 읽는 구현으로 교체
 */
interface StationSource {
    fun stations(): List<StationInfo>
}

/**
 * 상세 뷰가 쓰는 도착 정보.
 * Phase 1: DummyArrivalSource
 * Phase 2: ArrivalRepository(역할 2)를 감싸 ArrivalUiModel로 바꿔주는 어댑터로 교체
 */
interface ArrivalSource {
    fun observeArrivals(stationName: String): Flow<List<ArrivalUiModel>>
}
