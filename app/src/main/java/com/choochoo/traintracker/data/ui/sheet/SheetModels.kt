package com.choochoo.traintracker.data.ui.sheet

import com.choochoo.traintracker.data.ui.detail.ArrivalUiModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 하단 시트가 그려야 할 모든 값. 시트는 이 객체 하나만 보고 그린다. */
data class SheetUiState(
    val stationName: String,
    val lineNames: List<String>,
    val prevStation: String? = null,
    val nextStation: String? = null,
    /** 이전 역 방면으로 가는 열차 (왼쪽 카드) */
    val towardPrev: List<ArrivalUiModel> = emptyList(),
    /** 다음 역 방면으로 가는 열차 (오른쪽 카드) */
    val towardNext: List<ArrivalUiModel> = emptyList(),
    val selectedTrainNo: String? = null,
    val updatedAt: String = "",
    val isLoading: Boolean = true
)

/** "오후 5:30" 형태 */
fun formatClock(millis: Long): String =
    SimpleDateFormat("a h:mm", Locale.KOREA).format(Date(millis))
