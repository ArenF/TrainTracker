package com.choochoo.traintracker.data.ui.search

import android.content.Context
import android.widget.ArrayAdapter
import android.widget.Filter

/**
 * AutoCompleteTextView용 어댑터. 기본 ArrayAdapter는 "앞글자 일치"만 지원하므로
 * 부분 일치(contains) 규칙을 쓰도록 필터를 직접 구현한다.
 */
class StationSuggestAdapter(
    context: Context,
    private val filterFn: (String) -> List<String>
) : ArrayAdapter<String>(context, android.R.layout.simple_dropdown_item_1line) {

    private var shown: List<String> = emptyList()

    override fun getCount(): Int = shown.size

    override fun getItem(position: Int): String? = shown.getOrNull(position)

    override fun getFilter(): Filter = object : Filter() {
        override fun performFiltering(constraint: CharSequence?): FilterResults {
            val result = filterFn(constraint?.toString().orEmpty())
            return FilterResults().apply {
                values = result
                count = result.size
            }
        }

        @Suppress("UNCHECKED_CAST")
        override fun publishResults(constraint: CharSequence?, results: FilterResults) {
            shown = (results.values as? List<String>) ?: emptyList()
            if (shown.isEmpty()) notifyDataSetInvalidated() else notifyDataSetChanged()
        }
    }
}
