package com.choochoo.traintracker.ui.mapper

import com.choochoo.traintracker.data.model.Arrival
import com.choochoo.traintracker.ui.detail.ArrivalUiModel
import com.choochoo.traintracker.ui.detail.formatEta

/**
 * Firebase의 Arrival을 화면용 ArrivalUiModel로 바꾼다. (순수 함수라 테스트가 가능하다)
 *
 * trainLineNm 형식을 "성수행 - 문래방면" 으로 가정한다.
 *   종착역 = "행" 앞 글자, 방면 = "-" 뒤 "방면" 앞 글자
 * 형식이 달라도 깨지지 않고, 이때 방면은 빈 문자열이 된다.
 */
object ArrivalMapper {

    private val DEST = Regex("""^\s*(.+?)행""")
    private val HEAD = Regex("""[-–]\s*(.+?)방면""")

    fun toUiModels(arrivals: List<Arrival>): List<ArrivalUiModel> =
        arrivals
            .filter { it.btrainNo.isNotBlank() }
            .sortedBy(::sortKey)
            .map(::toUiModel)

    fun toUiModel(a: Arrival): ArrivalUiModel {
        val line = a.trainLineNm
        val destination = DEST.find(line)?.let { "${it.groupValues[1].trim()}행" }
            ?: line.substringBefore("-").trim()
        val heading = HEAD.find(line)?.groupValues?.get(1)?.trim().orEmpty()
        return ArrivalUiModel(
            trainNo = a.btrainNo,
            destination = destination,
            headingTo = heading,
            etaText = formatEta(a.barvlDt, a.arvlMsg2),
            updnLine = a.updnLine
        )
    }

    /**
     * 가까운 열차가 먼저 오게 정렬한다.
     * 남은 시간이 있으면 그 값, 없으면 진입/도착/출발(arvlCd 0~2)은 맨 앞, 나머지는 맨 뒤.
     */
    private fun sortKey(a: Arrival): Long = when {
        a.barvlDt > 0 -> a.barvlDt
        a.arvlCd in 0..2 -> 0L
        else -> Long.MAX_VALUE
    }
}
