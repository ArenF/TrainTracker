package com.choochoo.traintracker.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.choochoo.traintracker.R

/** 호선 이름 목록을 같은 스타일의 배지로 컨테이너에 표시한다. */
object LineBadgeRenderer {

    fun colorForLineName(context: android.content.Context, lineName: String?): Int {
        val colorResource = lineName?.let(::badgeColor) ?: android.R.color.darker_gray
        return ContextCompat.getColor(context, colorResource)
    }

    fun render(container: LinearLayout, lineNames: List<String>) {
        if (container.tag == lineNames) return
        container.tag = lineNames.toList()
        container.removeAllViews()
        val density = container.resources.displayMetrics.density

        lineNames.forEach { lineName ->
            val badge = TextView(container.context).apply {
                text = lineName
                textSize = 12f
                setTextColor(Color.WHITE)
                setPadding(
                    (8 * density).toInt(),
                    (4 * density).toInt(),
                    (8 * density).toInt(),
                    (4 * density).toInt()
                )
                setBackgroundResource(R.drawable.bg_line_badge)
                val color = colorForLineName(context, lineName)
                backgroundTintList = ColorStateList.valueOf(color)
            }

            container.addView(
                badge,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginStart = (4 * density).toInt()
                }
            )
        }
    }

    private fun badgeColor(lineName: String): Int = when (lineName) {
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
        else -> android.R.color.darker_gray
    }
}
