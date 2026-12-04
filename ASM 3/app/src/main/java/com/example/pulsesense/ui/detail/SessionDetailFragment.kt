package com.example.pulsesense.ui.detail

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.pulsesense.R
import com.example.pulsesense.databinding.FragmentSessionDetailBinding
import com.example.pulsesense.domain.AqiLevel
import com.example.pulsesense.domain.SessionSource
import com.example.pulsesense.ui.common.Formatters
import com.example.pulsesense.ui.common.appViewModelFactory
import com.example.pulsesense.ui.common.sessionArgs
import com.example.pulsesense.ui.common.color
import com.example.pulsesense.ui.common.colorRes
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Figma 15_session_detail – **Read** chi tiết + lối vào Update/Delete. */
class SessionDetailFragment : Fragment(R.layout.fragment_session_detail) {

    private var _binding: FragmentSessionDetailBinding? = null
    private val binding get() = _binding!!
    private val sessionId by lazy { requireArguments().getLong("sessionId") }

    private val viewModel: SessionDetailViewModel by viewModels {
        appViewModelFactory { SessionDetailViewModel(sessionId, it.sessionRepository, it.settingsRepository) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentSessionDetailBinding.bind(view)
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnEdit.setOnClickListener {
            findNavController().navigate(R.id.action_detail_to_edit, sessionArgs(sessionId))
        }
        binding.btnDelete.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_title)
                .setMessage(R.string.dialog_delete_body)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete) { _, _ -> viewModel.delete() }
                .show()
        }

        viewModel.session.observe(viewLifecycleOwner) { ui -> if (ui != null) render(ui) }
        viewModel.deleted.observe(viewLifecycleOwner) { e -> e.consume()?.let { findNavController().navigateUp() } }
    }

    private fun render(ui: SessionDetailViewModel.Ui) {
        val s = ui.session
        val ctx = requireContext()
        val zoneColor = ctx.color(ui.zone.colorRes())

        binding.txtDate.text = Formatters.dateTime(s.startedAt)
        binding.txtAvg.text = s.avgBpm.toString()
        binding.chipZone.setText(ui.zone.labelRes)
        binding.chipZone.setTextColor(zoneColor)
        binding.chipZone.chipStrokeColor = ColorStateList.valueOf(zoneColor)

        val hasSamples = s.samples.size >= 2
        binding.chart.isVisible = hasSamples
        binding.txtChartEmpty.isVisible = !hasSamples
        binding.chart.lineColor = zoneColor
        binding.chart.setValues(s.samples)
        binding.txtChartEnd.text = getString(R.string.seconds_short, s.durationSec)

        binding.valMin.text = s.minBpm.toString()
        binding.valMax.text = s.maxBpm.toString()
        binding.valSpo2.text = s.spo2?.let { "$it%" } ?: "—"

        val hasEnv = s.temperatureC != null || s.aqi != null
        binding.cardEnv.isVisible = hasEnv
        if (hasEnv) {
            binding.txtEnvSource.text = getString(R.string.env_source, s.locationName ?: "—")
            binding.valTemp.text = s.temperatureC?.let { "%.0f°C".format(it) } ?: "—"
            binding.valHumidity.text = s.humidity?.let { "$it%" } ?: "—"
            binding.valAqi.text = s.aqi?.toString() ?: "—"
            s.aqi?.let { binding.valAqi.setTextColor(ctx.color(AqiLevel.of(it).colorRes())) }
            binding.valPm25.text = s.pm25?.let { "%.1f".format(it) } ?: "—"
        }

        binding.chipTag.setText(s.activity.labelRes)
        binding.txtNote.text = s.note.ifBlank { getString(R.string.note_empty) }
        binding.txtSource.text = when (s.source) {
            SessionSource.MANUAL -> getString(R.string.source_manual)
            else -> getString(R.string.source_sensor, getString(s.source.labelRes), s.samples.size)
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
