package com.example.pulsesense.ui.air

import com.example.pulsesense.ui.common.text
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.pulsesense.R
import com.example.pulsesense.databinding.FragmentAirBinding
import com.example.pulsesense.domain.AqiLevel
import com.example.pulsesense.ui.common.Formatters
import com.example.pulsesense.ui.common.appViewModelFactory
import com.example.pulsesense.ui.common.color
import com.example.pulsesense.ui.common.colorRes
import com.google.android.material.snackbar.Snackbar

/** Figma 17_air_quality. */
class AirFragment : Fragment(R.layout.fragment_air) {

    private var _binding: FragmentAirBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AirViewModel by viewModels {
        appViewModelFactory { AirViewModel(it.environmentRepository, it.sessionRepository, it.settingsRepository) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentAirBinding.bind(view)
        val adapter = HourlyAdapter()
        binding.listHourly.adapter = adapter

        binding.gauge.minValue = 0f
        binding.gauge.maxValue = 100f
        binding.gauge.colors = intArrayOf(
            0xFF2DD4BF.toInt(), 0xFF84CC16.toInt(), 0xFFFACC15.toInt(),
            0xFFFB923C.toInt(), 0xFFF43F5E.toInt(), 0xFFA21CAF.toInt(),
        )
        binding.swipe.setColorSchemeResources(R.color.ps_teal)
        binding.swipe.setProgressBackgroundColorSchemeResource(R.color.ps_card)
        binding.swipe.setOnRefreshListener { viewModel.refresh() }

        viewModel.loading.observe(viewLifecycleOwner) { binding.swipe.isRefreshing = it }
        viewModel.error.observe(viewLifecycleOwner) { err ->
            binding.emptyState.isVisible = err != null && viewModel.ui.value == null
            if (err != null && viewModel.ui.value != null) {
                Snackbar.make(binding.root, getString(R.string.env_refresh_failed), Snackbar.LENGTH_SHORT).show()
            }
        }
        viewModel.ui.observe(viewLifecycleOwner) { ui ->
            binding.content.isVisible = ui != null
            if (ui == null) return@observe
            binding.emptyState.isVisible = false
            val env = ui.env
            val ctx = requireContext()
            binding.txtLocation.text = getString(R.string.updated_at, env.locationName, Formatters.relative(ctx, env.fetchedAt))
            val level = env.aqiLevel
            binding.txtAqi.text = env.aqi?.toString() ?: "—"
            binding.txtAqiLevel.text = level?.let { getString(it.labelRes) } ?: "—"
            level?.let { binding.txtAqiLevel.setTextColor(ctx.color(it.colorRes())) }
            binding.gauge.setValue((env.aqi ?: 0).toFloat())
            binding.gauge.contentDescription = getString(R.string.cd_aqi_gauge, env.aqi ?: 0, level?.let { getString(it.labelRes) } ?: "")
            binding.txtWeather.text = getString(
                R.string.weather_line, env.temperatureC.toInt(), getString(env.conditionRes),
                env.feelsLikeC?.toInt() ?: env.temperatureC.toInt(), env.windKmh?.toInt() ?: 0,
            )

            // Ngưỡng tham chiếu: WHO 2021 (PM2.5 15, PM10 45 µg/m³ 24h; NO2 25), EU O3 120.
            bindPollutant(binding.valPm25, binding.barPm25, env.pm25, 15.0)
            bindPollutant(binding.valPm10, binding.barPm10, env.pm10, 45.0)
            bindPollutant(binding.valO3, binding.barO3, env.ozone, 120.0)
            bindPollutant(binding.valNo2, binding.barNo2, env.no2, 25.0)

            adapter.submitList(env.hourly)
            binding.txtTip.text = ctx.text(ui.tip)
        }
    }

    private fun bindPollutant(value: TextView, bar: ProgressBar, v: Double?, guideline: Double) {
        value.text = v?.let { "%.1f".format(it) } ?: "—"
        val ratio = ((v ?: 0.0) / guideline).coerceIn(0.0, 1.0)
        bar.progress = (ratio * 100).toInt()
        val level = when {
            ratio < 0.5 -> AqiLevel.GOOD
            ratio < 0.8 -> AqiLevel.FAIR
            ratio < 1.0 -> AqiLevel.MODERATE
            else -> AqiLevel.POOR
        }
        bar.progressTintList = android.content.res.ColorStateList.valueOf(requireContext().color(level.colorRes()))
    }

    override fun onDestroyView() {
        binding.listHourly.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
