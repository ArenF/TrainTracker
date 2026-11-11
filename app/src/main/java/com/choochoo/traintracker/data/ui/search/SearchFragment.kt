package com.choochoo.traintracker.data.ui.search

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.choochoo.traintracker.R
import com.choochoo.traintracker.databinding.FragmentSearchBinding
import com.choochoo.traintracker.data.ui.detail.DetailViewModel
import com.choochoo.traintracker.data.ui.search.SearchViewModel

/** S01 검색 뷰: 역 이름 입력 → 자동완성 → 역 선택 시 상세 뷰로 이동 */
class SearchFragment : Fragment(R.layout.fragment_search) {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SearchViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSearchBinding.bind(view)

        val stationAdapter = StationListAdapter{ stationName -> openDetail(stationName) }

        binding.resultList.layoutManager = LinearLayoutManager(requireContext())
        binding.resultList.adapter = stationAdapter

        // 검색어가 바뀔 때마다 처리
        binding.searchInput.doAfterTextChanged { text ->
            val query = text?.toString().orEmpty()
            val results = viewModel.filter(query)

            stationAdapter.updateStations(results)

            binding.resultList.isVisible = results.isNotEmpty()
            binding.emptyText.isVisible = query.isNotBlank() && results.isEmpty()
        }

        // 키보드 검색 버튼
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
        findNavController().navigate(
            R.id.action_search_to_detail,
            bundleOf(DetailViewModel.ARG_STATION to stationName)
        )
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
