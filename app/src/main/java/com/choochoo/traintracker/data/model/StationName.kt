package com.choochoo.traintracker.data.model

/**
 * API 역 이름을 앱 역 이름에 맞춘다.
 * "신도림지선" -> "신도림", "성수지선" -> "성수", "총신대입구(이수)" -> "총신대입구"
 */
fun normalizeStationName(name: String): String =
    name.substringBefore("(").trim().removeSuffix("지선")
