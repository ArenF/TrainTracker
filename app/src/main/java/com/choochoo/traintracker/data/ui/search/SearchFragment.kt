package com.choochoo.traintracker.data.ui.search

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import com.choochoo.traintracker.R
import com.choochoo.traintracker.databinding.FragmentSearchBinding

/** S01 검색 뷰: 역 이름 입력 -> 자동완성 -> 역 선택 시 지도 탭에 선택 사실을 알린다 */
class SearchFragment : Fragment(R.layout.fragment_search) {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SearchViewModel by viewModels()
    private val selection: StationSelectViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSearchBinding.bind(view)

        val adapter = StationSuggestAdapter(requireContext()) { viewModel.filter(it) }
        binding.searchInput.setAdapter(adapter)
        binding.searchInput.threshold = 1

        // 일치하는 역이 없으면 안내 문구
        binding.searchInput.doAfterTextChanged { text ->
            val query = text?.toString().orEmpty()
            binding.emptyText.isVisible = query.isNotBlank() && viewModel.filter(query).isEmpty()
        }

        binding.searchInput.setOnItemClickListener { _, _, position, _ ->
            adapter.getItem(position)?.let(::openDetail)
        }

        binding.searchInput.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                viewModel.findExact(v.text.toString())?.let(::openDetail)
                true
            } else {
                false
            }
        }
    }

    private fun openDetail(stationName: String) {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.searchInput.windowToken, 0)
        selection.select(stationName)   // 지도 화면(MainScreen)이 받아서 이동 + 시트 표시
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
