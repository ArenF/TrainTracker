package com.choochoo.traintracker.ui.compose.etc

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.model.TrainStatus
import com.choochoo.traintracker.ui.compose.feature.TrainBadgeData
import com.choochoo.traintracker.ui.compose.settings.MapDrawingSettings
import com.choochoo.traintracker.ui.tracking.offsetFromStation

/*
    열차를 지도 어디에, 어느 방향으로 놓을지 계산한다. (그리기는 AnimatorCanvas.drawTrainBadge)
    DisplayCalc 처럼 계산만 하고, 결과(TrainBadgeData)를 그리는 쪽에 넘긴다.

    1) 다음 역: 열차가 다음에 갈 역 (방향 기준은 아래 nextStationId 참고)
    2) 위치: 상태 오프셋만큼 두 역 사이로 보간 (전역출발 -0.5 · 진입 -0.2 · 도착 0 · 출발 +0.2)
    3) 방향: 현재 역 → 다음 역 (끝역이라 다음 역이 없으면 이전 역 → 끝역)
    4) 비켜 그리기 + 묶기: 진행 방향 오른쪽으로 LANE_GAP 만큼 비켜 그리고,
       역 · 상태 · 다음 역이 모두 같은 열차는 한 배지로 묶어 개수를 표시한다 (방향별로 따로 묶인다)
*/
class TrainPlacer(
    private val settings: MapDrawingSettings,
) {

//    역 ID 기준 이웃. edge 의 first → second 가 next, second → first 가 prev.
//    노선 데이터에서 한 번만 만들고, 앞쪽 노선(본선)을 먼저 넣어 분기역(성수·신도림)에서는 본선 이웃이 잡힌다
    private val nextId: HashMap<String, String> = HashMap()
    private val prevId: HashMap<String, String> = HashMap()

    init {
        settings.route.lines.forEach { line ->
            line.edges.forEach { (fromId, toId) ->
                nextId.putIfAbsent(fromId, toId)
                prevId.putIfAbsent(toId, fromId)
            }
        }
    }

//    본선 역 (방향 기준을 updnLine 으로 잡는 역)
    private val mainLine: Set<String> = settings.route.lines
        .maxBy { line -> line.edges.size }
        .edges
        .flatMap { edge -> listOf(edge.first, edge.second) }
        .toSet()

//    한 배지로 묶는 기준: 같은 역 · 같은 상태 · 같은 다음 역
    private data class BadgeKey(
        val stationId: String?,
        val status: TrainStatus,
        val nextStationId: String?,
    )

    /*
        열차 목록 → 배지 목록.
        trackedTrainNo : 추적 중인 열차 번호 (없으면 null)
        targetStation  : 추적 목표 역 이름 (없으면 null)
    */
    fun place(
        trains: List<Train>,
        trackedTrainNo: String? = null,
        targetStation: String? = null,
    ): List<TrainBadgeData> {
//        같은 역 · 같은 상태 · 같은 다음 역끼리 한 자리 (상행 2대, 하행 3대처럼 방향별로 따로 묶인다)
        val groups: Map<BadgeKey, List<Train>> = trains.groupBy { train ->
            val stationId: String? = settings.trainStationId(train)
            BadgeKey(
                stationId = stationId,
                status = train.getTrainStatus(),
                nextStationId = stationId?.let { id -> nextStationId(train, id) },
            )
        }

        return groups.mapNotNull { (key, group) ->
            val stationId: String = key.stationId ?: return@mapNotNull null
            val station = settings.route.nodes[stationId] ?: return@mapNotNull null
            val previousStationId: String? = previousStationId(stationId, key.nextStationId)

            val (position, heading) = locate(
                stationId = stationId,
                status = key.status,
                nextStationId = key.nextStationId,
                previousStationId = previousStationId,
            )
            val isTracked: Boolean = trackedTrainNo != null && group.any { train -> train.trainNo == trackedTrainNo }

            return@mapNotNull TrainBadgeData(
                position = position,
                heading = heading,
                status = key.status,
                count = group.size,
                isTracked = isTracked,
                isAtTarget = isTracked && station.name == targetStation,
            )
        }
    }

    /*
        열차가 다음에 갈 역 ID. 끝역이라 다음 역이 없으면 null.
        - 본선: updnLine 0 이면 next(first → second), 1 이면 prev(second → first)
        - 지선: 서울시 상행 방향이 노선마다 edge 순서와 달라서(성수지선은 반대) updnLine 대신 종착역(statnTnm)으로 정한다.
                종착이 신설동·까치산이면 바깥쪽(next), 성수지선·신도림지선이면 안쪽(prev)
        (11/22 데이터 35대를 도착 정보와 대조해 전부 일치. 본선은 종착이 대부분 "성수종착"이라 종착역만으로는 방향을 못 정한다)
    */
    private fun nextStationId(train: Train, stationId: String): String? {
        val goingNext: Boolean = if (stationId in mainLine) {
            train.updnLine == 0
        } else {
            val terminal: String = train.statnTnm.removeSuffix("종착").trim()
            terminal in BRANCH_OUTWARD_TERMINALS
        }
        return if (goingNext) nextId[stationId] else prevId[stationId]
    }

//    이전 역 ID: 다음 역의 반대쪽 이웃. 다음 역이 없으면(끝역) 이어진 이웃이 곧 이전 역이다
    private fun previousStationId(stationId: String, nextStationId: String?): String? {
        val nextSide: String? = nextId[stationId]
        val prevSide: String? = prevId[stationId]
        return when (nextStationId) {
            null -> prevSide ?: nextSide
            nextSide -> prevSide
            else -> nextSide
        }
    }

//    상태 오프셋으로 위치를 보간하고, 진행 방향 오른쪽으로 비켜 그린다. 결과 = (뱃지 위치, 뱃지가 가리키는 방향)
    private fun locate(
        stationId: String,
        status: TrainStatus,
        nextStationId: String?,
        previousStationId: String?,
    ): Pair<Offset, Offset> {
        val stationPoint: Offset = point(stationId)
        val nextPoint: Offset? = nextStationId?.let { id -> point(id) }
        val previousPoint: Offset? = previousStationId?.let { id -> point(id) }

        val stationOffset: Float = status.offsetFromStation()

//        전역출발·진입: 이전 역 쪽으로 / 출발: 다음 역 쪽으로
        val position: Offset = when {
            stationOffset < 0 && previousPoint != null -> lerp(
                start = stationPoint,
                stop = previousPoint,
                fraction = -stationOffset,
            )
            stationOffset > 0 && nextPoint != null -> lerp(
                start = stationPoint,
                stop = nextPoint,
                fraction = stationOffset,
            )
            else -> stationPoint
        }

//        진행 방향: 역에 들어오는 중이면 이전 역 → 현재 역, 그 외는 현재 역 → 다음 역.
//        끝역이라 다음 역이 없으면 이전 역 → 끝역 (지나온 방향)
        val heading: Offset = when {
            stationOffset < 0 && previousPoint != null -> (stationPoint - previousPoint).unit()
            nextPoint != null -> (nextPoint - stationPoint).unit()
            previousPoint != null -> (stationPoint - previousPoint).unit()
            else -> Offset.Zero
        }

//        진행 방향의 오른쪽으로 비켜 그림 → 반대 방향 열차는 자연히 반대편으로 간다
        val rightSide = Offset(
            x = -heading.y,
            y = heading.x,
        )

        return (position + rightSide * LANE_GAP) to heading
    }

//    역 ID → 지도 좌표 (노선 데이터의 x, y 가 이미 지도 좌표라 변환 없이 그대로 쓴다)
    private fun point(stationId: String): Offset {
        val node = settings.route.nodes.getValue(stationId)
        return Offset(
            x = node.x,
            y = node.y,
        )
    }

//    길이 1 로 맞춘 방향 벡터 (길이가 0 이면 Zero)
    private fun Offset.unit(): Offset {
        val length: Float = getDistance()
        return if (length == 0f) Offset.Zero else this / length
    }

    companion object {
//        선에서 비켜 그리는 거리 (지도 좌표). 배지 반지름(흰 테두리 포함 12)과 같게 해서
//        같은 역 양방향 열차가 선 위·아래로 딱 붙고 겹치지 않게 한다
        private const val LANE_GAP: Float = 12.0f

//        지선에서 바깥쪽(edge 순서 = next)으로 가는 열차의 종착역
        private val BRANCH_OUTWARD_TERMINALS: Set<String> = setOf("신설동", "까치산")
    }
}
