package com.choochoo.traintracker.ui.tracking

import com.choochoo.traintracker.data.model.TrainStatus
import java.time.LocalDateTime

data class TrackingCardData(
    val trainNo: String,
    val destination: String,
    val targetStation: String,
    val currentStation: String?,
    val trainStatus: TrainStatus?,
    val remainingStationCount: Int?,
    val leftSeconds: Long?,
    val receivedAt: LocalDateTime?,
    val isStale: Boolean,
) {
    val isLost get() = currentStation == null
    val isArrived get() = currentStation == targetStation
}