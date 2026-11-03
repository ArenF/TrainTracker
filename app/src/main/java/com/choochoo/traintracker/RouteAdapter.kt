package com.choochoo.traintracker

import androidx.compose.ui.graphics.Color

/*
    stationsRoute.json 에서 JSON 데이터를 추출해서
    Line, Node의 데이터 클래스로 추출.
*/

class RouteAdapter {

}

data class Line(
    val id: String,
    val name: String,
    val color: Color,
    val edges: Pair<Node, Node>
)

data class Node(
    val id: String,
    val name: String,
    val x: Float,
    val y: Float
)