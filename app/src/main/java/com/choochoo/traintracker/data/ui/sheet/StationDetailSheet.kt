package com.choochoo.traintracker.data.ui.sheet

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.choochoo.traintracker.databinding.SheetStationDetailBinding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.launch

/**
 * 역 상세 하단 시트. 위로 끌어올리면 펼쳐지고, 아래로 내리면 역 이름만 보이게 접힌다.
 * (한 번 더 내리면 닫힌다)
 *
 * 사용:   StationDetailSheet.show(childFragmentManager, "신도림")
 * 추적:   추적 버튼을 누르면 FragmentResult로 열차번호를 전달한다.
 *         같은 FragmentManager에서 받는다.
 *   childFragmentManager.setFragmentResultListener(
 *       StationDetailSheet.RESULT_TRACK, viewLifecycleOwner
 *   ) { _, bundle -> val trainNo = bundle.getString(StationDetailSheet.KEY_TRAIN_NO) ... }
 */
class StationDetailSheet : BottomSheetDialogFragment() {

    private var _binding: SheetStationDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: StationSheetViewModel by viewModels()

    private val innerAdapter = SheetArrivalAdapter { viewModel.toggleTrain(it.trainNo) }
    private val outerAdapter = SheetArrivalAdapter { viewModel.toggleTrain(it.trainNo) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = SheetStationDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.innerList.adapter = innerAdapter
        binding.outerList.adapter = outerAdapter

        binding.prevButton.setOnClickListener {
            viewModel.uiState.value.prevStation?.let(viewModel::changeStation)
        }
        binding.nextButton.setOnClickListener {
            viewModel.uiState.value.nextStation?.let(viewModel::changeStation)
        }
        binding.trackButton.setOnClickListener {
            val trainNo = viewModel.uiState.value.selectedTrainNo ?: return@setOnClickListener
            parentFragmentManager.setFragmentResult(RESULT_TRACK, bundleOf(KEY_TRAIN_NO to trainNo))
            dismiss()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
        binding.trackButton.setOnClickListener {
            val trainNo = viewModel.uiState.value.selectedTrainNo ?: return@setOnClickListener
            Toast.makeText(requireContext(), "추적모드 : 열차 $trainNo", Toast.LENGTH_SHORT).show()
            parentFragmentManager.setFragmentResult(RESULT_TRACK, bundleOf(KEY_TRAIN_NO to trainNo))
            dismiss()
        }
    }

    override fun onStart() {
        super.onStart()
        val sheet = (dialog as? BottomSheetDialog)
            ?.findViewById<FrameLayout>(com.google.android.material.R.id.design_bottom_sheet)
            ?: return
        BottomSheetBehavior.from(sheet).apply {
            peekHeight = (PEEK_DP * resources.displayMetrics.density).toInt()
            skipCollapsed = false
            isHideable = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    private fun render(state: SheetUiState) = with(binding) {
        titleText.text = state.stationName
        currentStationText.text = state.stationName
        prevButton.text = state.prevStation?.let { "‹ $it" }.orEmpty()
        nextButton.text = state.nextStation?.let { "$it ›" }.orEmpty()
        clockText.text = "실시간  ·  ${state.updatedAt}  ⟳"

        innerAdapter.submitList(state.inner)
        outerAdapter.submitList(state.outer)
        innerEmpty.isVisible = !state.isLoading && state.inner.isEmpty()
        outerEmpty.isVisible = !state.isLoading && state.outer.isEmpty()

        trackButton.isEnabled = state.selectedTrainNo != null
        trackButton.text = state.selectedTrainNo?.let { "$it 열차 추적하기" } ?: "열차를 선택하세요"
    }

    override fun onDestroyView() {
        binding.innerList.adapter = null
        binding.outerList.adapter = null
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val TAG = "StationDetailSheet"
        const val RESULT_TRACK = "station_sheet_track"
        const val KEY_TRAIN_NO = "trainNo"
        private const val PEEK_DP = 150

        fun show(fm: FragmentManager, stationName: String) {
            if (fm.findFragmentByTag(TAG) != null) return   // 중복 표시 방지
            StationDetailSheet().apply {
                arguments = bundleOf(StationSheetViewModel.ARG_STATION to stationName)
            }.show(fm, TAG)
        }
    }
}
