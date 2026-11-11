package com.choochoo.traintracker.data.ui.source

import com.choochoo.traintracker.data.ui.source.StationSource
import com.choochoo.traintracker.data.model.StationInfo
/** 2호선 순환 본선 43개 역 (시청 기준 외선 방향 순서) */
class DummyStationSource : StationSource {
    override fun stations(): List<StationInfo> = STATIONS

    private companion object {
        val STATIONS = listOf(
            StationInfo("시청", listOf("1", "2")),
            StationInfo("을지로입구", listOf("2")),
            StationInfo("을지로3가", listOf("2", "3")),
            StationInfo("을지로4가", listOf("2", "5")),
            StationInfo("동대문역사문화공원", listOf("2", "4", "5")),
            StationInfo("신당", listOf("2", "6")),
            StationInfo("상왕십리", listOf("2")),
            StationInfo("왕십리", listOf("2", "5", "경의중앙", "수인분당")),
            StationInfo("한양대", listOf("2")),
            StationInfo("뚝섬", listOf("2")),
            StationInfo("성수", listOf("2")),
            StationInfo("건대입구", listOf("2", "7")),
            StationInfo("구의", listOf("2")),
            StationInfo("강변", listOf("2")),
            StationInfo("잠실나루", listOf("2")),
            StationInfo("잠실", listOf("2", "8")),
            StationInfo("잠실새내", listOf("2")),
            StationInfo("종합운동장", listOf("2", "9")),
            StationInfo("삼성", listOf("2")),
            StationInfo("선릉", listOf("2", "수인분당")),
            StationInfo("역삼", listOf("2")),
            StationInfo("강남", listOf("2", "신분당")),
            StationInfo("교대", listOf("2", "3")),
            StationInfo("서초", listOf("2")),
            StationInfo("방배", listOf("2")),
            StationInfo("사당", listOf("2", "4")),
            StationInfo("낙성대", listOf("2")),
            StationInfo("서울대입구", listOf("2")),
            StationInfo("봉천", listOf("2")),
            StationInfo("신림", listOf("2")),
            StationInfo("신대방", listOf("2")),
            StationInfo("구로디지털단지", listOf("2")),
            StationInfo("대림", listOf("2", "7")),
            StationInfo("신도림", listOf("1", "2")),
            StationInfo("문래", listOf("2")),
            StationInfo("영등포구청", listOf("2", "5")),
            StationInfo("당산", listOf("2", "9")),
            StationInfo("합정", listOf("2", "6")),
            StationInfo("홍대입구", listOf("2", "경의중앙", "공항철도")),
            StationInfo("신촌", listOf("2")),
            StationInfo("이대", listOf("2")),
            StationInfo("아현", listOf("2")),
            StationInfo("충정로", listOf("2", "5"))
        )
    }
}
