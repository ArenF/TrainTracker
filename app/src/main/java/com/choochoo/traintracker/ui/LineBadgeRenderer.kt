package com.choochoo.traintracker.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.choochoo.traintracker.R

/** 호선 이름 목록을 같은 스타일의 배지로 컨테이너에 표시한다. */
object LineBadgeRenderer {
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

}
