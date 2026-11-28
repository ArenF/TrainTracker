package com.choochoo.traintracker.ui.sheet

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.fragment.app.activityViewModels
import com.choochoo.traintracker.R
import com.choochoo.traintracker.ui.search.StationSelectViewModel
import com.choochoo.traintracker.ui.LineBadgeRenderer
import com.choochoo.traintracker.ui.tracking.TrackingViewModel
import com.choochoo.traintracker.databinding.SheetStationDetailBinding
import com.choochoo.traintracker.ui.settings.SettingsViewModel
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * 역 상세 하단 시트. 위로 끌어올리면 펼쳐지고, 아래로 내리면 접히고, 더 내리면 닫힌다.
 *
 * 사용:   StationDetailSheet.show(childFragmentManager, "신도림")
 * 추적:   추적 버튼을 누르면 FragmentResult로 열차번호를 전달한다. (show에 쓴 FragmentManager에서 받는다)
 *   childFragmentManager.setFragmentResultListener(
 *       StationDetailSheet.RESULT_TRACK, viewLifecycleOwner
 *   ) { _, bundle -> val trainNo = bundle.getString(StationDetailSheet.KEY_TRAIN_NO) ... }
 */
class StationDetailSheet : BottomSheetDialogFragment() {

    private var _binding: SheetStationDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: StationSheetViewModel by viewModels()
    private val tracking: TrackingViewModel by activityViewModels()
    private val selection: StationSelectViewModel by activityViewModels()
    private val prevAdapter = SheetArrivalAdapter { viewModel.toggleTrain(it.trainNo) }
    private val nextAdapter = SheetArrivalAdapter { viewModel.toggleTrain(it.trainNo) }
    private val favorites: SettingsViewModel by activityViewModels()


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = SheetStationDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.prevList.adapter = prevAdapter
        binding.nextList.adapter = nextAdapter

        binding.prevButton.setOnClickListener {
            viewModel.uiState.value.prevStation?.let(::moveTo)
        }
        binding.nextButton.setOnClickListener {
            viewModel.uiState.value.nextStation?.let(::moveTo)
        }
        binding.trackButton.setOnClickListener {
            val trainNo = viewModel.uiState.value.selectedTrainNo ?: return@setOnClickListener
            Toast.makeText(requireContext(), "추적모드 : 열차 $trainNo", Toast.LENGTH_SHORT).show()
            tracking.track(trainNo, viewModel.uiState.value.stationName)
            dismiss()
        }
        binding.favoriteStationButton.setOnClickListener {
            favorites.favoriteSave(viewModel.uiState.value.stationName)
        }
        binding.clockText.setOnClickListener {
            viewModel.refresh()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(
                    favorites.favoriteStations,
                    viewModel.uiState
                ) { stations, state ->
                    state.stationName in stations
                }.collect{isFavorite ->
                    binding.favoriteStationButton.setImageResource(
                        if (isFavorite) {
                            R.drawable.ic_star_filled
                        } else {
                            R.drawable.ic_star_outline
                        }
                    )
                }
            }
        }

    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setDimAmount(0f)   // 뒤의 지도가 어두워지지 않게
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

    /** 시트의 역을 바꾸고, 지도도 같은 역으로 따라가게 한다 */
    private fun moveTo(station: String) {
        viewModel.changeStation(station)
        selection.focusOn(station)
    }

    private fun render(state: SheetUiState) = with(binding) {
        val stationLineColor = LineBadgeRenderer.colorForLineName(
            requireContext(),
            state.lineNames.firstOrNull()
        )
        titleText.text = state.stationName
        LineBadgeRenderer.render(lineBadges, state.lineNames)
        currentStationText.text = state.stationName
        prevButton.text = state.prevStation?.let { "‹ $it" }.orEmpty()
        nextButton.text = state.nextStation?.let { "$it ›" }.orEmpty()
        prevHeader.text = state.prevStation?.let { "$it 방면" }.orEmpty()
        nextHeader.text = state.nextStation?.let { "$it 방면" }.orEmpty()
        clockText.text = if (state.isLoading) "불러오는 중…" else "실시간  ·  ${state.updatedAt}  ⟳"

        prevAdapter.setStationLineColor(stationLineColor)
        nextAdapter.setStationLineColor(stationLineColor)
        prevAdapter.submitList(state.towardPrev)
        nextAdapter.submitList(state.towardNext)
        prevEmpty.isVisible = !state.isLoading && state.towardPrev.isEmpty()
        nextEmpty.isVisible = !state.isLoading && state.towardNext.isEmpty()

        trackButton.isEnabled = state.selectedTrainNo != null
        trackButton.backgroundTintList = ColorStateList(
            arrayOf(
                intArrayOf(-android.R.attr.state_enabled),
                intArrayOf(android.R.attr.state_enabled)
            ),
            intArrayOf(
                ContextCompat.getColor(requireContext(), R.color.button_disabled),
                stationLineColor
            )
        )
        trackButton.text = state.selectedTrainNo?.let { "$it 열차 추적하기" } ?: "열차를 선택하세요"
    }

    override fun onDestroyView() {
        binding.prevList.adapter = null
        binding.nextList.adapter = null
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
