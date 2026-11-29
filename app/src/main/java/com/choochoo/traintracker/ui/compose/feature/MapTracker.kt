package com.choochoo.traintracker.ui.compose.feature

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.choochoo.traintracker.R
import com.choochoo.traintracker.data.model.TrainStatus
import com.choochoo.traintracker.ui.tracking.TrackPath
import com.choochoo.traintracker.ui.tracking.TrackingCardData

class MapTracker {

    @Preview
    @Composable
    fun PreviewTrackingUI() {
        TrackingCard(
            cardData = TrackingCardData(
                trainNo = "2260", destination = "성수행", targetStation = "신도림",
                updnLine = 0, currentStation = "대림", trainStatus = TrainStatus.ARRIVED,
                path = TrackPath(listOf("구로디지털단지", "대림", "신도림"), currentIndex = 1),
                leftSeconds = 320, receivedAt = null, isStale = false,
            ),
            isFollowing = true,
            onFollow = {},
            onStop = {}
        )
    }

    @Composable
    fun TrackingUI(
        modifier: Modifier = Modifier,
        cardData: TrackingCardData,
    ) {
        TrackingCard(
            cardData = cardData,
            isFollowing = true,
            onFollow = {},
            onStop = {},
            modifier = modifier
        )
    }

    @Composable
    fun CancelButton(
        modifier: Modifier = Modifier
    ) {
        Button(
            modifier = modifier,
            onClick = {}
        ) {
            Text("추적 해제.")
        }
    }
}