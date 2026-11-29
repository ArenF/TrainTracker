package com.choochoo.traintracker.ui.tracking

/*
    분기역의 지선 승강장 이름 규칙.
    서울시 열차 위치 API 는 신도림·성수의 지선 승강장에 있는 열차를 현재 역 "신도림지선"·"성수지선" 처럼
    역 이름 끝에 "지선" 을 붙여 따로 준다. 우리 노선 데이터에는 신도림·성수 역 하나씩만 있으므로
    지도에서는 "지선" 을 뗀 역에 그리고, 방향은 노선 데이터의 지선 쪽 옆 역으로 잡는다 (TrainPlacer).
*/
object BranchPlatform {

    private const val SUFFIX: String = "지선"

//    분기역의 지선 승강장 이름인지 ("신도림지선" → true)
    fun isBranchPlatform(name: String): Boolean = name.endsWith(SUFFIX)

//    지선 승강장이면 "지선" 을 뗀 역 이름, 아니면 그대로 ("신도림지선" → "신도림")
    fun stationOf(name: String): String = name.removeSuffix(SUFFIX)
}