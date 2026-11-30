package com.choochoo.traintracker.ui.compose.etc

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import com.choochoo.traintracker.data.model.Train
import com.choochoo.traintracker.data.model.TrainStatus
import com.choochoo.traintracker.data.route.Line
import com.choochoo.traintracker.ui.compose.feature.TrainBadgeData
import com.choochoo.traintracker.ui.compose.settings.MapDrawingSettings
import com.choochoo.traintracker.ui.tracking.BranchPlatform
import com.choochoo.traintracker.ui.tracking.offsetFromStation

/*
    열차를 지도 어디에, 어느 방향으로 놓을지 계산한다. (그리기는 AnimatorCanvas.drawTrainBadge)
    DisplayCalc 처럼 계산만 하고, 결과(TrainBadgeData)를 그리는 쪽에 넘긴다.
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

//    본선 (edge 가 가장 많은 노선 = 2호선 순환선)
    private val mainRoute: Line = settings.route.lines.maxBy { line -> line.edges.size }

//    본선 역 (방향 기준을 updnLine 으로 잡는 역)
    private val mainLine: Set<String> = mainRoute.edges
        .flatMap { edge -> listOf(edge.first, edge.second) }
        .toSet()

//    분기역의 지선 쪽 옆 역. 본선이 아닌 노선(지선)에서 본선 역으로 시작하는 edge 를 찾는다.
//    (노선 데이터 기준: 신도림 → 도림천, 성수 → 용답)
    private val branchNeighborOfJunction: Map<String, String> = settings.route.lines
        .filter { line -> line != mainRoute }
        .flatMap { line -> line.edges }
        .filter { (fromId, _) -> fromId in mainLine }
        .associate { (fromId, toId) -> fromId to toId }

//    한 배지로 묶는 기준: 같은 역 · 같은 상태 · 같은 다음 역 (이전 역은 위치 보간용)
    private data class BadgeKey(
        val stationId: String?,
        val status: TrainStatus,
        val nextStationId: String?,
        val previousStationId: String?,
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
            val nextStationId: String? = stationId?.let { id -> nextStationId(train, id) }
            BadgeKey(
                stationId = stationId,
                status = train.getTrainStatus(),
                nextStationId = nextStationId,
                previousStationId = stationId?.let { id -> previousStationId(train, id, nextStationId) },
            )
        }

        return groups.mapNotNull { (key, group) ->
            val stationId: String = key.stationId ?: return@mapNotNull null
            val station = settings.route.nodes[stationId] ?: return@mapNotNull null

            val (position, heading) = locate(
                stationId = stationId,
                status = key.status,
                nextStationId = key.nextStationId,
                previousStationId = key.previousStationId,
            )
            val isTracked: Boolean = trackedTrainNo != null && group.any { train -> train.trainNo == trackedTrainNo }

            return@mapNotNull TrainBadgeData(
                id = group.minOf { train -> train.trainNo },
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
        열차가 다음에 갈 역 ID를 출력, 다음 역이 없으면 null
        - 본선 역은 updnLine 으로, 지선 역은 종착역으로 방향을 정함.
        - 분기역(신도림 · 성수)의 지선 승강장에 있는 열차는 branchNeighborId 로
          바깥쪽으로 나가면 그 역으로, 안쪽으로 들어온 열차는 null로 처리한다.
    */
    private fun nextStationId(train: Train, stationId: String): String? {
        val branchNeighborId: String? = branchNeighborId(train, stationId)
        if (branchNeighborId != null) {
            return if (isGoingOutward(train)) branchNeighborId else null
        }

        val goingNext: Boolean = if (stationId in mainLine) {
            train.updnLine == 0
        } else {
            isGoingOutward(train)
        }
        return if (goingNext) nextId[stationId] else prevId[stationId]
    }

//    지선 열차가 바깥쪽(신설동·까치산)으로 가는지. 종착역(statnTnm)으로 판단한다
    private fun isGoingOutward(train: Train): Boolean {
        val terminal: String = train.statnTnm.removeSuffix("종착").trim()
        return terminal in BRANCH_OUTWARD_TERMINALS
    }

//    분기역의 지선 승강장에 있는 열차면 지선 쪽 이웃 역 ID (아니면 null)
    private fun branchNeighborId(train: Train, stationId: String): String? {
        val branchNeighborId: String = branchNeighborOfJunction[stationId] ?: return null
//        바깥쪽으로 나가는 열차(까치산 · 신설동행) 또는 지선 승강장으로 들어오는 열차(신도림지선 · 성수지선행)
        val terminal: String = train.statnTnm.removeSuffix("종착").trim()
        val isBranchTrain: Boolean = terminal in BRANCH_OUTWARD_TERMINALS || BranchPlatform.isBranchPlatform(terminal)
        return if (isBranchTrain) branchNeighborId else null
    }

//    이전 역 ID: 다음 역의 반대쪽 이웃. 다음 역이 없으면(끝역) 이어진 이웃이 곧 이전 역이다.
//    지선 승강장은 지선 쪽으로만 이어지므로, 안쪽으로 들어온 열차의 이전 역은 지선 쪽 이웃이고 바깥쪽으로 나가는 열차는 이전 역이 없다
    private fun previousStationId(train: Train, stationId: String, nextStationId: String?): String? {
        val branchNeighborId: String? = branchNeighborId(train, stationId)
        if (branchNeighborId != null) {
            return if (nextStationId == null) branchNeighborId else null
        }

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
