package com.choochoo.traintracker.data.ui.sheet

import com.choochoo.traintracker.data.ui.detail.ArrivalUiModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 하단 시트가 그려야 할 모든 값. 시트는 이 객체 하나만 보고 그린다. */
data class SheetUiState(
    val stationName: String,
    val prevStation: String? = null,
    val nextStation: String? = null,
    /** 내선순환 방면 (updnLine = 0) */
    val inner: List<ArrivalUiModel> = emptyList(),
    /** 외선순환 방면 (updnLine = 1) */
    val outer: List<ArrivalUiModel> = emptyList(),
    val selectedTrainNo: String? = null,
    val updatedAt: String = "",
    val isLoading: Boolean = true
)

/**
 * 순환선이라 첫 역의 이전 역은 마지막 역, 마지막 역의 다음 역은 첫 역이다.
 * 목록에 없는 역이면 null.
 */
fun neighborsOf(all: List<String>, name: String): Pair<String, String>? {
    val i = all.indexOf(name)
    if (i < 0 || all.size < 2) return null
    return all[(i - 1 + all.size) % all.size] to all[(i + 1) % all.size]
}

/** "오후 5:30" 형태 */
fun formatClock(millis: Long): String =
    SimpleDateFormat("a h:mm", Locale.KOREA).format(Date(millis))
