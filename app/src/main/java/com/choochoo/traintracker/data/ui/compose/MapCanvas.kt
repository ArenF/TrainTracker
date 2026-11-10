package com.choochoo.traintracker.data.ui.compose

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.choochoo.traintracker.data.route.Line
import com.choochoo.traintracker.data.route.Node
import com.choochoo.traintracker.data.route.RouteAdapter
import com.choochoo.traintracker.data.route.RouteMap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.collections.mutableMapOf

class MapCanvas(
    val context: Context,
) {

    val route: RouteMap = RouteAdapter().load(context)
    val lineStroke: Float = 4f;
    val nodeRadius: Float = 6f;

    //        노드 ID별 노선 컬러 매핑
    val colorMap: MutableMap<String, Color> = mutableMapOf()

    @Composable
    fun MainUI(
        modifier:Modifier = Modifier,
        onClick:Unit
    ) {
        Box(
            modifier = modifier.fillMaxSize()
        ) {
            SubwayMap(modifier = modifier.fillMaxSize())
            Button(
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                shape = CircleShape,
                enabled = true,
                onClick = { onClick }
            ) {
                Text("+")
            }
        }
    }

    @Composable
    fun SubwayMap(
        modifier: Modifier = Modifier,

        lines: List<Line> = route.lines,
        nodes: Map<String, Node> = route.nodes
    ) {

        lines.forEach { ln ->
            val edgeSet: Set<String> = ln.edges.flatMap { setOf(it.first, it.second) }.toSet()
            edgeSet.forEach { ed -> colorMap[ed] = ln.color }
        }

//        이동 및 줌 환경 구현을 위한 변수.
//        offset = 이동 Position, scale = 확대 비율.
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }

        val nodesX = nodes.values.map { it.x }
        val nodesY = nodes.values.map { it.y }
        val midX = (nodesX.min() + nodesX.max()) / 2f
        val midY = (nodesY.min() + nodesY.max()) / 2f

        val transformState = rememberTransformableState { zoomChange, panChange, rotationChange ->
            scale *= zoomChange
            offset += panChange
        }

        Canvas(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
                .transformable(transformState)
        ) {
//            좌표·반지름·선 굵기를 dp 단위로 해석 (1 단위 = 1dp)
            scale(density, pivot = Offset.Zero) {
                translate(
                    left = center.x / density - midX,
                    top = center.y / density - midY
                ) {
                    drawEdges(lines, nodes)
                    drawNodes(
                        nodes.map { (_, node) -> node },
                        colorMap = colorMap
                    )
                }
            }
        }
    }

    fun DrawScope.drawNodes(nodes:List<Node>, colorMap:Map<String, Color>) {
        for ((id, name, x, y) in nodes) {

            val color: Color = colorMap[id] ?: Color.Green
//            외원
            drawCircle(
                color = color,
                radius = nodeRadius,
                center = Offset(x, y)
            )
//            내원
            drawCircle(
                color = Color.White,
                radius = lineStroke,
                center = Offset(x, y)
            )
        }
    }

    fun DrawScope.drawEdges(lines:List<Line>, nodes:Map<String, Node>) {
        for ((_, _, color, edges) in lines) {
            for ((first, second) in edges) {
                val a = nodes[first]
                val b = nodes[second]

                if (a != null && b != null) {
                    drawLine(
                        color = color,
                        start = Offset(a.x, a.y),
                        end = Offset(b.x, b.y),
                        strokeWidth = lineStroke,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}