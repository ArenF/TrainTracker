package com.choochoo.traintracker.ui.compose.feature

import android.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.choochoo.traintracker.data.model.TrainStatus
import com.choochoo.traintracker.ui.tracking.TrackPath
import com.choochoo.traintracker.ui.tracking.TrackingCardData
import com.choochoo.traintracker.ui.tracking.offsetFromStation
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

// 디자인 기준서 색
private object TrackColors {
    val Line2 = Color(0xFF00A84D)
    val Navy = Color(0xFF173A52)
    val Red = Color(0xFFE5484D)
    val Disabled = Color(0xFFC9D4CF)
    val SubText = Color(0xFF6E847C)
    val Text = Color(0xFF17302A)
}

private val CLOCK_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/*
    추적 모드 플로팅 카드. 지도 오른쪽 아래에 올린다.
    펼침: 상태 · 열차 · 현재 위치 · 경로 · [남은 초 / 남은 역] · 지연 경고 · 버튼
    접힘: 한 줄 요약 (누르면 다시 펼침)
*/
@Composable
fun TrackingCard(
    cardData: TrackingCardData,
    isFollowing: Boolean,
    onFollow: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(true) }

    Card(
        modifier = modifier.width(if (expanded) 220.dp else 200.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        if (expanded) {
            Column(
                modifier = Modifier.padding(
                    horizontal = 12.dp,
                    vertical = 10.dp
                )
            ) {
                Header(cardData, isFollowing, onToggle = { expanded = false })
                TrainDisplay(cardData)
                StatusDisplay(cardData)
                PathLine(cardData)
                InfoText(cardData)
                if (cardData.isStale) StaleNote(cardData)
                Buttons(cardData, isFollowing, onFollow, onStop)
            }
        } else {
            CollapsedDisplay(cardData, isFollowing, onToggle = { expanded = true })
        }
    }
}

// 상태 점 색: 문제 있음(못 찾음·지연) = 빨강, 따라가기 멈춤 = 회색, 정상 = 초록
private fun dotColor(cardData: TrackingCardData, isFollowing: Boolean): Color = when {
    cardData.isLost || cardData.isStale -> TrackColors.Red
    !isFollowing -> TrackColors.Disabled
    else -> TrackColors.Line2
}

@Composable
private fun StatusDot(color: Color) {
    Box(
        modifier = Modifier
            .size(7.dp)
            .background(color, CircleShape)
    )
}

@Composable
private fun Header(
    cardData: TrackingCardData,
    isFollowing: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StatusDot(dotColor(cardData, isFollowing))
        Text(
            text = if (isFollowing) "추적 중" else "따라가기 멈춤",
            fontSize = 11.sp,
            color = TrackColors.SubText
        )
        Spacer(Modifier.weight(1f))
        Icon(
            imageVector = Icons.Filled.KeyboardArrowDown,
            contentDescription = "카드 접기",
            tint = TrackColors.SubText,
            modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onToggle)
        )
    }
}

@Composable
private fun TrainDisplay(
    cardData: TrackingCardData,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(top = 2.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "${cardData.trainNo} 열차",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = TrackColors.Text
        )
        Text(
            text = trainSubText(cardData),
            fontSize = 11.sp,
            color = TrackColors.SubText
        )
    }
}

// "성수행 · 상행" (Train.formatDirection 과 같은 기준: 0 = 상행)
private fun trainSubText(cardData: TrackingCardData): String {
    val direction = when (cardData.updnLine) {
        0 -> "상행"
        1 -> "하행"
        else -> null
    }
    return listOfNotNull(cardData.destination.ifEmpty { null }, direction).joinToString(" · ")
}

@Composable
private fun StatusDisplay(
    cardData: TrackingCardData,
    modifier: Modifier = Modifier
) {
    Text(
        text = statusText(cardData),
        modifier = modifier.padding(top = 6.dp),
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = TrackColors.Text
    )
}

// 큰 글씨: 현재 위치 또는 도착·지나감·못 찾음 안내
private fun statusText(cardData: TrackingCardData): String = when {
    cardData.isLost -> "위치를 찾을 수 없어요"
    cardData.isArrived -> "${cardData.targetStation}에 도착했어요"
    cardData.isPassed -> "${cardData.targetStation}을 지나갔어요"
    else -> listOfNotNull(cardData.currentStation, cardData.trainStatus.label()).joinToString(" ")
}

private fun TrainStatus?.label(): String? = when (this) {
    TrainStatus.ENTERING -> "진입"
    TrainStatus.ARRIVED -> "도착"
    TrainStatus.DEPARTED -> "출발"
    TrainStatus.PREVIOUS_STATION_DEPARTED -> "전역 출발"
    else -> null
}

@Composable
private fun PathLine(
    cardData: TrackingCardData,
    modifier: Modifier = Modifier
) {
    val path = cardData.path ?: return
    val cur = path.currentIndex?: return
    val stations = path.stations
    val last = stations.lastIndex

    val prev: String? = stations.getOrNull(cur - 1)
    val current: String = stations[cur]
    val next: String? = stations.getOrNull(cur + 1)?.takeIf { cur + 1 < last }
    val skipped: Int = (last - cur - 2).coerceAtLeast(0)
    val target: String? = stations[last].takeIf { cur < last }
    val arrived = cur == last

//    최대 5칸: 이전 · 현재 · 다음 · (숨긴 역 1개면 이름 / 2개 이상이면 …N역) · 목표
//    이름이 없는 칸은 빼고, 남은 칸만 균등하게 배치한다
    val slots = listOf(
        Slot(prev, SlotKind.Passed),
        Slot(current, if (arrived) SlotKind.Target else SlotKind.Current),
        Slot(next, SlotKind.Upcoming),
        when {
            skipped == 1 -> Slot(stations[last - 1], SlotKind.Upcoming)
            skipped > 1 -> Slot("…${skipped}역", SlotKind.Skipper)
            else -> Slot(null, SlotKind.Empty)
        },
        Slot(target, SlotKind.Target),
    ).map { if (it.label == null) it.copy(kind = SlotKind.Empty) else it }
        .filter { it.kind != SlotKind.Empty }

//    현재 역(열차)이 놓이는 칸: 지나온 역이 있으면 1, 없으면 0
    val curSlot = if (prev != null) 1 else 0

//    상태(진입·도착·출발·전역출발)가 바뀌면 열차 표시가 부드럽게 움직인다
    val trainOffset by animateFloatAsState(
        targetValue = cardData.trainStatus.offsetFromStation(),
        label = "trainOffset"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
        ) {
//            카드 폭을 보이는 칸 수만큼 등분, 각 칸의 가운데가 역 위치. 첫 칸 왼쪽에 반 칸 여백이 생겨 전역출발(-0.5)도 그릴 수 있다
            val step: Float = size.width / slots.size
            fun slotX(slotIndex: Float): Float = step * (slotIndex + 0.5f)
            val lineY: Float = size.height / 2
            val lineWidth: Float = 3.dp.toPx()
            val dotRadius: Float = 4.dp.toPx()
            val lastFilled: Int = slots.indexOfLast { slot -> slot.kind != SlotKind.Empty }

//            지나온 구간: 왼쪽 끝 ~ 현재 칸
            drawLine(
                color = TrackColors.Line2,
                start = Offset(0f, lineY),
                end = Offset(slotX(curSlot.toFloat()), lineY),
                strokeWidth = lineWidth,
                cap = StrokeCap.Round
            )

//            남은 구간: 현재 칸 ~ 마지막 칸
            if (lastFilled > curSlot) {
                drawLine(
                    color = TrackColors.Disabled,
                    start = Offset(slotX(curSlot.toFloat()), lineY),
                    end = Offset(slotX(lastFilled.toFloat()), lineY),
                    strokeWidth = lineWidth,
                    cap = StrokeCap.Round
                )
            }

//            역 점
            slots.forEachIndexed { slotIndex, slot ->
                val center = Offset(slotX(slotIndex.toFloat()), lineY)
                when (slot.kind) {
                    SlotKind.Passed -> drawCircle(
                        color = TrackColors.Line2,
                        radius = dotRadius,
                        center = center
                    )
                    SlotKind.Current, SlotKind.Upcoming -> {
                        drawCircle(
                            color = Color.White,
                            radius = dotRadius,
                            center = center
                        )
                        drawCircle(
                            color = TrackColors.Disabled,
                            radius = dotRadius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                    SlotKind.Target -> {
                        val targetRadius: Float = dotRadius + 1.dp.toPx()
                        drawCircle(
                            color = Color.White,
                            radius = targetRadius,
                            center = center
                        )
                        drawCircle(
                            color = TrackColors.Red,
                            radius = targetRadius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
//                    생략 칸: 흰 바탕 + 회색 점선 원 (선이 원 안을 지나가지 않게 먼저 채움)
                    SlotKind.Skipper -> {
                        val skipperRadius: Float = dotRadius + 2.dp.toPx()
                        drawCircle(
                            color = Color.White,
                            radius = skipperRadius,
                            center = center
                        )
                        drawCircle(
                            color = TrackColors.Disabled,
                            radius = skipperRadius,
                            center = center,
                            style = Stroke(
                                width = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(
                                    intervals = floatArrayOf(3.dp.toPx(), 2.dp.toPx())
                                )
                            )
                        )
                    }
                    SlotKind.Empty -> Unit
                }
            }

//            열차: 현재 칸(curSlot) + 상태 오프셋
            val trainCenter = Offset(slotX(curSlot + trainOffset), lineY)
            drawCircle(
                color = Color.White,
                radius = 7.dp.toPx(),
                center = trainCenter
            )
            drawCircle(
                color = TrackColors.Navy,
                radius = 6.dp.toPx(),
                center = trainCenter
            )
        }

//        이름: Canvas 와 같은 등분(weight 1f)이라 각 칸 가운데에 맞는다
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
        ) {
            slots.forEach { slot ->
                Text(
                    text = slot.label.orEmpty(),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    maxLines = 2,
                    fontWeight = if (slot.kind == SlotKind.Current) FontWeight.Bold else FontWeight.Normal,
                    color = when (slot.kind) {
                        SlotKind.Target -> TrackColors.Red
                        SlotKind.Current -> TrackColors.Text
                        else -> TrackColors.SubText
                    }
                )
            }
        }
    }
}

@Composable
private fun rememberTimerAnimation(cardData: TrackingCardData): Long? {
    val now: Long by produceState(initialValue = System.currentTimeMillis()) {
        while(true) {
            delay(1000)
            value = System.currentTimeMillis()
        }
    }
    val seconds: Long = cardData.leftSeconds ?: return null
    val baseSeconds: Long = cardData.leftSecondsAt ?: return null
    return (seconds - (now - baseSeconds) / 1000).coerceAtLeast(0)
}

// PathLine 의 칸 종류
private enum class SlotKind { Passed, Current, Upcoming, Skipper, Target, Empty }
private data class Slot(val label: String?, val kind: SlotKind)

private const val SLOT_COUNT = 5

// 상태 → 현재 역 기준 열차 위치는 공용 offsetFromStation() (ui/tracking/TrainStatusOffset.kt) 을 쓴다

@Composable
private fun InfoText(
    cardData: TrackingCardData,
    modifier: Modifier = Modifier
) {
    val animatedSecond: Long? = rememberTimerAnimation(cardData)
    // 못 찾음: 남은 초·역 대신 이유 안내
    if (cardData.isLost) {
        Text(
            text = "운행 종료 또는 경로를 벗어났을 수 있어요",
            modifier = modifier.padding(top = 4.dp),
            fontSize = 11.sp,
            color = TrackColors.SubText
        )
        return
    }
    Text(
        text = infoText(cardData, animatedSecond),
        modifier = modifier.padding(top = 4.dp),
        fontSize = 11.sp,
        color = TrackColors.SubText
    )
}

// [320초 / 1역] : 초는 빨간 굵은 글씨
private fun infoText(cardData: TrackingCardData, seconds: Long?) = buildAnnotatedString {
    append("[")
    withStyle(SpanStyle(color = TrackColors.Red, fontWeight = FontWeight.Bold)) {
        append("${seconds ?: "-"}초")
    }
    append(" / ${cardData.remainingStationCount ?: "-"}역]")
}

@Composable
private fun StaleNote(
    cardData: TrackingCardData,
    modifier: Modifier = Modifier
) {
    val clock = cardData.receivedAt?.format(CLOCK_FORMAT)
    Text(
        text = "3분 넘게 갱신되지 않았어요" + (clock?.let { " ($it 기준)" } ?: ""),
        modifier = modifier.padding(top = 4.dp),
        fontSize = 10.sp,
        color = TrackColors.Red
    )
}

@Composable
private fun Buttons(
    cardData: TrackingCardData,
    isFollowing: Boolean,
    onFollow: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when {
            cardData.isArrived || cardData.isPassed ->
                PrimaryButton("추적 종료", onStop, Modifier.weight(1f))
            cardData.isLost ->
                PrimaryButton("해제", onStop, Modifier.weight(1f))
            !isFollowing -> {
                PrimaryButton("열차로", onFollow, Modifier.weight(1f))
                OutlineButton("해제", onStop, Modifier.weight(1f))
            }
            else -> {
                OutlineButton("열차로", onFollow, Modifier.weight(1f))
                OutlineButton("해제", onStop, Modifier.weight(1f))
            }
        }
    }
}

//버튼 전용 상수
private val ButtonShape = RoundedCornerShape(8.dp)
private val ButtonPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.height(32.dp),
        shape = ButtonShape,
        contentPadding = ButtonPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = TrackColors.Line2,
            contentColor = Color.White
        )
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(32.dp),
        shape = ButtonShape,
        contentPadding = ButtonPadding,
        border = BorderStroke(1.dp, TrackColors.Disabled),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TrackColors.Text)
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

// 접힘: ● 2260  [320초 / 1역]  ▴  (줄 전체를 누르면 펼침)
@Composable
private fun CollapsedDisplay(
    cardData: TrackingCardData,
    isFollowing: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedSeconds: Long? = rememberTimerAnimation(cardData)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        StatusDot(dotColor(cardData, isFollowing))
        Text(
            text = cardData.trainNo,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = TrackColors.Text
        )
        Text(
            text = when {
                cardData.isLost -> "위치 없음"
                cardData.isArrived -> "도착"
                cardData.isPassed -> "지나감"
                else -> infoText(cardData, animatedSeconds).text
            },
            fontSize = 11.sp,
            color = TrackColors.SubText
        )
        Spacer(Modifier.weight(1f))
        Icon(
            imageVector = Icons.Filled.KeyboardArrowUp,
            contentDescription = "카드 펼치기",
            tint = TrackColors.SubText,
            modifier = Modifier.size(18.dp)
        )
    }
}

// ---------------- 프리뷰 ----------------

private fun sampleCard(
    currentStation: String? = "대림",
    trainStatus: TrainStatus? = TrainStatus.ARRIVED,
    currentIndex: Int? = 1,
    isStale: Boolean = false,
) = TrackingCardData(
    trainNo = "2260",
    destination = "성수행",
    targetStation = "신도림",
    updnLine = 0,
    currentStation = currentStation,
    trainStatus = trainStatus,
    path = TrackPath(listOf("구로디지털단지", "대림", "신도림"), currentIndex),
    leftSeconds = 320,
    leftSecondsAt = null,
    receivedAt = LocalDateTime.of(2026, 11, 22, 16, 21),
    isStale = isStale,
)

@Preview(name = "따라가는 중", showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun PreviewFollowing() {
    TrackingCard(sampleCard(), isFollowing = true, onFollow = {}, onStop = {}, modifier = Modifier.padding(8.dp))
}

@Preview(name = "따라가기 멈춤", showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun PreviewPaused() {
    TrackingCard(sampleCard(), isFollowing = false, onFollow = {}, onStop = {}, modifier = Modifier.padding(8.dp))
}

@Preview(name = "목표 역 도착", showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun PreviewArrived() {
    TrackingCard(
        sampleCard(currentStation = "신도림", currentIndex = 2),
        isFollowing = true, onFollow = {}, onStop = {}, modifier = Modifier.padding(8.dp)
    )
}

@Preview(name = "데이터 지연", showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun PreviewStale() {
    TrackingCard(sampleCard(isStale = true), isFollowing = true, onFollow = {}, onStop = {}, modifier = Modifier.padding(8.dp))
}

@Preview(name = "열차를 못 찾음", showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun PreviewLost() {
    TrackingCard(
        sampleCard(currentStation = null, trainStatus = null, currentIndex = null),
        isFollowing = true, onFollow = {}, onStop = {}, modifier = Modifier.padding(8.dp)
    )
}

// ---------------- 프리뷰: 긴 경로(9역)에서 5칸 표시 확인 ----------------

private val LONG_PATH = listOf("대림", "신도림", "문래", "영등포구청", "당산", "합정", "홍대입구", "신촌", "이대")

private fun longCard(cur: Int, status: TrainStatus = TrainStatus.ARRIVED) = sampleCard(
    currentStation = LONG_PATH[cur],
    trainStatus = status,
    currentIndex = cur,
).copy(
    targetStation = LONG_PATH.last(),
    path = TrackPath(LONG_PATH, cur),
)

@Preview(name = "긴 경로 - 시작(0)", showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun PreviewLongStart() {
    TrackingCard(longCard(0, TrainStatus.PREVIOUS_STATION_DEPARTED), isFollowing = true, onFollow = {}, onStop = {}, modifier = Modifier.padding(8.dp))
}

@Preview(name = "긴 경로 - 중간(3, 생략 3역)", showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun PreviewLongMiddle() {
    TrackingCard(longCard(3, TrainStatus.DEPARTED), isFollowing = true, onFollow = {}, onStop = {}, modifier = Modifier.padding(8.dp))
}

@Preview(name = "긴 경로 - 5 (숨긴 역 1개는 이름)", showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun PreviewLongOneHidden() {
    TrackingCard(longCard(5, TrainStatus.ENTERING), isFollowing = true, onFollow = {}, onStop = {}, modifier = Modifier.padding(8.dp))
}

@Preview(name = "긴 경로 - 7 (다음 역이 목표)", showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun PreviewLongBeforeTarget() {
    TrackingCard(longCard(7), isFollowing = true, onFollow = {}, onStop = {}, modifier = Modifier.padding(8.dp))
}

@Preview(name = "긴 경로 - 8 (도착)", showBackground = true, backgroundColor = 0xFFECEEE6)
@Composable
private fun PreviewLongArrived() {
    TrackingCard(longCard(8), isFollowing = true, onFollow = {}, onStop = {}, modifier = Modifier.padding(8.dp))
}
