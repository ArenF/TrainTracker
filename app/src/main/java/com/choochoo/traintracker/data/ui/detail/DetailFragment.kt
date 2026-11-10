package com.choochoo.traintracker.data.ui.detail

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.choochoo.traintracker.data.ui.detail.ArrivalAdapter
import com.choochoo.traintracker.data.ui.detail.DetailUiState
import com.choochoo.traintracker.data.ui.detail.DetailViewModel
import com.choochoo.traintracker.R
import com.choochoo.traintracker.databinding.FragmentDetailBinding
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch

/** S02 상세 뷰: 선택한 역의 도착 열차 목록 → 열차 선택 → 추적 버튼 */
class DetailFragment : Fragment(R.layout.fragment_detail) {

    private var _binding: FragmentDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: DetailViewModel by viewModels()
    private val adapter = ArrivalAdapter { viewModel.toggleTrain(it.trainNo) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDetailBinding.bind(view)

        binding.toolbar.title = viewModel.stationName
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }

        binding.arrivalList.adapter = adapter

        // 탭: 0 = 내선(상행), 1 = 외선(하행). 탭을 먼저 추가한 뒤 리스너를 단다.
        listOf("내선", "외선").forEach {
            binding.lineTabs.addTab(binding.lineTabs.newTab().setText(it))
        }
        binding.lineTabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                tab?.let { viewModel.selectLine(it.position) }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        binding.trackButton.setOnClickListener {
            val trainNo = viewModel.uiState.value.selectedTrainNo ?: return@setOnClickListener
            // TODO(경로 B, T10): 추적 모드로 이동 — 열차번호 하나만 넘긴다 (역할 4와 합의)
            Toast.makeText(requireContext(), "추적 모드 연결 예정: $trainNo", Toast.LENGTH_SHORT).show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun render(state: DetailUiState) {
        adapter.submitList(state.arrivals)
        binding.progress.isVisible = state.isLoading
        binding.emptyText.isVisible = !state.isLoading && state.arrivals.isEmpty()
        binding.trackButton.isEnabled = state.selectedTrainNo != null
        binding.trackButton.text = state.selectedTrainNo?.let { "$it 열차 추적하기" } ?: "열차를 선택하세요"
        if (binding.lineTabs.selectedTabPosition != state.selectedLine) {
            binding.lineTabs.getTabAt(state.selectedLine)?.select()
        }
    }

    override fun onDestroyView() {
        binding.arrivalList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
