package com.example.pulsesense.ui.history

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import com.example.pulsesense.R
import com.example.pulsesense.databinding.FragmentHistoryBinding
import com.example.pulsesense.ui.common.appViewModelFactory
import com.example.pulsesense.ui.common.sessionArgs
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar

/** Figma 13_history_list / 13b_history_swipe_delete. */
class HistoryFragment : Fragment(R.layout.fragment_history) {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HistoryViewModel by viewModels {
        appViewModelFactory {
            // Application context (không giữ Fragment) để dịch nhãn tag cho ô tìm kiếm
            val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!
            HistoryViewModel(it.sessionRepository, it.settingsRepository) { tag -> app.getString(tag.labelRes) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentHistoryBinding.bind(view)

        val adapter = HistoryAdapter { row ->
            findNavController().navigate(R.id.action_history_to_detail, sessionArgs(row.session.id))
        }
        binding.list.adapter = adapter
        binding.list.setHasFixedSize(true)

        ItemTouchHelper(SwipeToDeleteCallback { pos ->
            (adapter.currentList.getOrNull(pos) as? HistoryItem.Row)?.let { viewModel.delete(it.session) }
        }).attachToRecyclerView(binding.list)

        HistoryFilter.entries.forEach { f ->
            val chip = layoutInflater.inflate(R.layout.item_choice_chip, binding.chipsFilter, false) as Chip
            chip.id = View.generateViewId()
            chip.setText(f.labelRes)
            chip.isChecked = f == viewModel.currentFilter
            chip.setOnCheckedChangeListener { _, checked -> if (checked) viewModel.setFilter(f) }
            binding.chipsFilter.addView(chip)
        }

        binding.inputSearch.doAfterTextChanged { viewModel.setQuery(it?.toString().orEmpty()) }
        binding.fabAdd.setOnClickListener { findNavController().navigate(R.id.action_history_to_edit) }

        viewModel.items.observe(viewLifecycleOwner) { items ->
            adapter.submitList(items)
            val empty = items.isEmpty()
            binding.emptyState.isVisible = empty
            binding.list.isVisible = !empty
        }
        viewModel.summary.observe(viewLifecycleOwner) { (count, avg) ->
            binding.txtSummary.text = getString(if (count == 1) R.string.history_summary_one else R.string.history_summary_other, count, avg)
        }
        viewModel.undo.observe(viewLifecycleOwner) { event ->
            event.consume()?.let { session ->
                Snackbar.make(binding.root, R.string.session_deleted, Snackbar.LENGTH_LONG)
                    .setAction(R.string.action_undo) { viewModel.restore(session) }
                    .setAnchorView(binding.fabAdd)
                    .show()
            }
        }
    }

    override fun onDestroyView() {
        binding.list.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
