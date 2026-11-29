package com.choochoo.traintracker.ui.detail

data class ArrivalUiModel(
    val trainNo: String,
    val destination: String,
    val headingTo: String,
    val etaText: String,
    val updnLine: Int = 0,
    val isLastTrain: Boolean = false,
    val isSelected: Boolean = false
)
fun formatEta(barvlDt: Long?, arvlMsg2: String?): String = when {
    barvlDt != null && barvlDt > 0 -> if (barvlDt < 60) "곧 도착" else "${barvlDt / 60}분 후"
    !arvlMsg2.isNullOrBlank() -> arvlMsg2
    else -> "정보 없음"
}
