package com.choochoo.traintracker.data.ui.detail

/** 상세 뷰 목록 한 줄. updnLine: 0 = 상행/내선, 1 = 하행/외선 (API 규격과 동일) */
data class ArrivalUiModel(
    val trainNo: String,
    val destination: String,
    val etaText: String,
    val updnLine: Int,
    val isLastTrain: Boolean = false,
    val isSelected: Boolean = false
)

data class DetailUiState(
    val stationName: String,
    val selectedLine: Int = 0,
    val arrivals: List<ArrivalUiModel> = emptyList(),
    val selectedTrainNo: String? = null,
    val isLoading: Boolean = true
)

/**
 * 규칙: 잔여 시간(barvlDt)이 없으면 도착 메시지(arvlMsg2)로 대신 표시한다.
 */
fun formatEta(barvlDt: Int?, arvlMsg2: String?): String = when {
    barvlDt != null && barvlDt > 0 -> if (barvlDt < 60) "곧 도착" else "${barvlDt / 60}분 후"
    !arvlMsg2.isNullOrBlank() -> arvlMsg2
    else -> "정보 없음"
}
