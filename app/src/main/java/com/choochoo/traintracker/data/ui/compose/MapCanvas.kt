package com.choochoo.traintracker.data.ui.compose

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import com.choochoo.traintracker.data.route.Line
import com.choochoo.traintracker.data.route.Node
import com.choochoo.traintracker.data.route.RouteAdapter
import com.choochoo.traintracker.data.route.RouteMap

class MapCanvas(
    context: Context
) {

    val route: RouteMap = RouteAdapter().load(context)
    val lineStroke: Float = 4f;
    val nodeRadius: Float = 6f;

    @Composable
    fun SubwayMap(
        modifier: Modifier = Modifier,

        lines: List<Line> = route.lines,
        nodes: Map<String, Node> = route.nodes
    ) {
//        노드 ID별 노선 컬러 매핑
        val colorMap: MutableMap<String, Color> = mutableMapOf()
        lines.forEach { it ->
//            edge에서 Set 데이터타입으로 중복값을 삭제.
            val edgeSet:Set<String> = setOf()
            edgeSet.plus(it.edges.map { edge -> edge.first })
            edgeSet.plus(it.edges.map { edge -> edge.second })

//            edgeSet의 모든 값에 해당 노선의 컬러로 매핑
            edgeSet.forEach { ed -> colorMap[ed] = it.color }
        }

        Canvas(modifier = modifier.fillMaxSize()) {
//            좌표·반지름·선 굵기를 dp 단위로 해석 (1 단위 = 1dp)
            scale(density, pivot = Offset.Zero) {
                drawEdges(lines, nodes)
                drawNodes(
                    nodes.map { (_, node) -> node },
                    colorMap = colorMap
                )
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

                drawLine(
                    color = color,
                    start = Offset(a!!.x, a.y),
                    end = Offset(b!!.x, b.y),
                    strokeWidth = lineStroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}