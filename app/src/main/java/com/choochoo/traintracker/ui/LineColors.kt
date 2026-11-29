package com.choochoo.traintracker.ui

import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import com.choochoo.traintracker.R

@ColorRes
fun lineColor(lineName: String): Int = when (lineName) {
    "1" -> R.color.line_1
    "2" -> R.color.line_2
    "3" -> R.color.line_3
    "4" -> R.color.line_4
    "5" -> R.color.line_5
    "6" -> R.color.line_6
    "7" -> R.color.line_7
    "8" -> R.color.line_8
    "9" -> R.color.line_9
    "경의중앙" -> R.color.line_gyeongui_jungang
    "수인분당" -> R.color.line_suin_bundang
    "신분당" -> R.color.line_shinbundang
    "공항철도" -> R.color.line_airport_railroad
    else -> android.R.color.white
}

fun colorForLineName(context: android.content.Context, lineName: String?): Int {
    val colorResource = lineName?.let(::lineColor) ?: android.R.color.white
    return ContextCompat.getColor(context, colorResource)
}