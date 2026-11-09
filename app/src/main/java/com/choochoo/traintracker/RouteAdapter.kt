package com.choochoo.traintracker

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONObject
import java.io.File

/*
    stationsRoute.json 에서 JSON 데이터를 추출해서
    Line, Node의 데이터 클래스로 추출.
*/
class RouteAdapter {

    fun load(context: Context): RouteMap {
        val text = context.assets.open("stationsRoute.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val root = JSONObject(text)
        val nodes = parseNodes(root)
        val lines = parseLines(root)

        return RouteMap(nodes, lines)
    }

    private fun parseNodes(root: JSONObject):Map<String, Node> {
        val arr = root.getJSONArray("nodes")
        val result = LinkedHashMap<String, Node>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val node = Node(
                id = obj.getString("id"),
                name = obj.getString("name"),
                x = obj.getDouble("x").toFloat(),
                y = obj.getDouble("y").toFloat()
            )
            require(result.put(node.id, node) == null) {
                "중복된 Node id : ${node.id}"
            }
        }
        return result
    }

    private fun parseLines(root: JSONObject): List<Line> {
        val arr = root.getJSONArray("lines")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)

            val id = obj.getString("id")
            val name = obj.getString("name")
            val color = Color(android.graphics.Color.parseColor(obj.getString("color")))
            val edgeArr = obj.getJSONArray("edges")
            val edgeResult:List<Pair<String, String>> = (0 until edgeArr.length()).map { i ->
                val edgeNode = edgeArr.getJSONArray(i)
                val pair: Pair<String, String> = Pair(edgeNode.getString(0), edgeNode.getString(1))
                pair
            }

            Line(
                id, name, color,
                edges = edgeResult
            )
        }
    }

}

data class RouteMap(
//                ID      NODE 데이터
    val nodes:Map<String, Node>,
    val lines:List<Line>
)

data class Line(
    val id: String,
    val name: String,
    val color: Color,
    val edges: List<Pair<String, String>>
)

data class Node(
    val id: String,
    val name: String,
    val x: Float,
    val y: Float
)