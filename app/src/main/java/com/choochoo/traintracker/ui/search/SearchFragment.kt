package com.choochoo.traintracker.ui.search

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.choochoo.traintracker.R
import com.choochoo.traintracker.databinding.FragmentSearchBinding
import com.choochoo.traintracker.ui.colorForLineName
import com.choochoo.traintracker.ui.settings.SettingsViewModel
import kotlinx.coroutines.launch

/** S01 검색 뷰: 역 이름 입력 -> 호선 배지가 있는 결과 목록 -> 역 선택 시 지도에 전달 */
class SearchFragment : Fragment(R.layout.fragment_search) {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!
    private val viewModel: SearchViewModel by viewModels()
    private val selection: StationSelectViewModel by activityViewModels()
    private var selectedLineName: String? = null
    private val favorites: SettingsViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSearchBinding.bind(view)

        updateBackgroundColor()
        updateSelectedLineBadge()

        val stationListAdapter = StationListAdapter(
            ::openDetail,
            onFavoriteClick = { stationName ->
                favorites.favoriteSave(stationName)
            }
        )

        val favoriteListAdapter = FavoriteStationAdapter(::openDetail)

        binding.favoriteList.layoutManager = LinearLayoutManager(
            requireContext(),
            LinearLayoutManager.HORIZONTAL,
            false
        )
        binding.favoriteList.adapter = favoriteListAdapter

        binding.resultList.layoutManager = LinearLayoutManager(requireContext())
        binding.resultList.adapter = stationListAdapter


        val updateResults: (String) -> Unit = { query ->
            val results = viewModel.filter(query, selectedLineName)
            stationListAdapter.updateStations(results)
            binding.resultList.isVisible = results.isNotEmpty()
            binding.emptyText.isVisible = (query.isNotBlank() || selectedLineName != null) && results.isEmpty()
        }

        binding.lineFilterButton.contentDescription = lineFilterLabel(null)
        binding.lineFilterButton.setOnClickListener {
            val options: List<String?> = listOf(null) + viewModel.lineNames
            val labels = options.map(::lineFilterLabel).toTypedArray()
            val selectedIndex = options.indexOf(selectedLineName)

            MaterialAlertDialogBuilder(requireContext())
                .setBackground(ColorDrawable(Color.WHITE))
                .setTitle("호선 선택")
                .setSingleChoiceItems(labels, selectedIndex) { dialog, which ->
                    selectedLineName = options[which]
                    binding.lineFilterButton.contentDescription = lineFilterLabel(selectedLineName)
                    updateBackgroundColor()
                    updateSelectedLineBadge()
                    updateResults(binding.searchInput.text?.toString().orEmpty())
                    dialog.dismiss()
                }
                .setNegativeButton("닫기", null)
                .show()
        }

        binding.searchInput.doAfterTextChanged { text ->
            updateResults(text?.toString().orEmpty())
        }
        updateResults(binding.searchInput.text?.toString().orEmpty())

        binding.searchInput.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                viewModel.findExact(v.text.toString(), selectedLineName)?.let(::openDetail)
                true
            } else {
                false
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                favorites.favoriteStations.collect { favoriteStations ->
                    stationListAdapter.updateFavorites(favoriteStations)

                    favoriteListAdapter.updateFavoriteStations(favoriteStations)
                }
            }
        }
    }

    private fun openDetail(stationName: String) {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.searchInput.windowToken, 0)
        selection.select(stationName)   // 지도 화면(MainScreen)이 받아서 이동 + 시트 표시
    }

    private fun lineFilterLabel(lineName: String?): String = when (lineName) {
        null -> "전체 호선"
        else -> when {
            lineName.toIntOrNull() != null -> "${lineName}호선"
            lineName == "경의중앙" -> "경의중앙선"
            lineName == "수인분당" -> "수인분당선"
            lineName == "신분당" -> "신분당선"
            else -> lineName
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun updateBackgroundColor() {
        val lineName = selectedLineName
        if (lineName == null) {
            binding.root.setBackgroundColor(Color.WHITE)
            return
        }

        val color = colorForLineName(requireContext(), lineName)
        val tint = Color.argb(26, Color.red(color), Color.green(color), Color.blue(color))
        binding.root.background = LayerDrawable(
            arrayOf(ColorDrawable(Color.WHITE), ColorDrawable(tint))
        )
    }

    private fun updateSelectedLineBadge() {
        val lineName = selectedLineName
        if (lineName == null) {
            binding.selectedLineFilter.isVisible = false;
            return
        }
        binding.selectedLineFilter.isVisible = true;
        val color = colorForLineName(requireContext(), lineName)
        binding.selectedLineBadge.text = lineName;
        binding.selectedLineBadge.backgroundTintList = ColorStateList.valueOf(color)
    }
}
