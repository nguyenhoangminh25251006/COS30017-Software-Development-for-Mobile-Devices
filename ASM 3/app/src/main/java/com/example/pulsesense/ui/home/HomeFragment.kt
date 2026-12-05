package com.example.pulsesense.ui.home

import com.example.pulsesense.ui.common.text
import com.example.pulsesense.ui.common.openTab
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.pulsesense.R
import com.example.pulsesense.data.remote.WeatherCode
import com.example.pulsesense.databinding.FragmentHomeBinding
import com.example.pulsesense.domain.HeartZone
import com.example.pulsesense.ui.common.Formatters
import com.example.pulsesense.ui.common.appViewModelFactory
import com.example.pulsesense.ui.common.sessionArgs
import com.example.pulsesense.ui.common.color
import com.example.pulsesense.ui.common.colorRes
import com.example.pulsesense.ui.home.HomeViewModel.DeviceStatus
import java.util.Calendar

/** Figma 10_dashboard. */
class HomeFragment : Fragment(R.layout.fragment_home) {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels {
        appViewModelFactory {
            HomeViewModel(it.sessionRepository, it.environmentRepository, it.deviceRepository, it.settingsRepository)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentHomeBinding.bind(view)

        binding.txtGreeting.setText(
            when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
                in 5..11 -> R.string.greeting_morning
                in 12..17 -> R.string.greeting_afternoon
                else -> R.string.greeting_evening
            }
        )
        binding.swipe.setColorSchemeResources(R.color.ps_teal)
        binding.swipe.setProgressBackgroundColorSchemeResource(R.color.ps_card)
        binding.swipe.setOnRefreshListener { viewModel.refresh(force = true) }
        binding.btnRefreshEnv.setOnClickListener { viewModel.refresh(force = true) }
        binding.btnOpenHistory.setOnClickListener { openTab(R.id.historyFragment) }
        binding.cardEnv.setOnClickListener { openTab(R.id.airFragment) }
        binding.txtZoneInfo.isVisible = savedInstanceState?.getBoolean(KEY_ZONE_INFO) == true
        binding.btnInfo.setOnClickListener { binding.txtZoneInfo.isVisible = !binding.txtZoneInfo.isVisible }

        viewModel.state.observe(viewLifecycleOwner, ::render)
        viewModel.deviceStatus.observe(viewLifecycleOwner, ::renderDevice)
        viewModel.envError.observe(viewLifecycleOwner) { err ->
            binding.swipe.isRefreshing = false
            if (err != null && binding.txtEnvAdvice.text.isNullOrEmpty()) {
                binding.txtEnvAdvice.text = getString(R.string.env_error)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun render(s: HomeViewModel.UiState) {
        val ctx = requireContext()
        binding.swipe.isRefreshing = false

        val latest = s.latest
        if (latest != null && s.zone != null) {
            binding.txtZone.setText(s.zone.labelRes)
            binding.txtZone.setTextColor(ctx.color(s.zone.colorRes()))
            binding.imgZoneCheck.isVisible = s.zone == HeartZone.NORMAL
            binding.txtLatestBpm.text = latest.avgBpm.toString()
            binding.txtLastReading.text = getString(
                R.string.last_reading, Formatters.relative(ctx, latest.startedAt), getString(latest.activity.labelRes),
            )
            binding.gauge.showNeedle = true
            binding.gauge.setValue(latest.avgBpm.toFloat())
            binding.cardCurrent.setOnClickListener {
                findNavController().navigate(R.id.action_home_to_detail, sessionArgs(latest.id))
            }
        } else {
            binding.txtZone.setText(R.string.no_readings)
            binding.txtZone.setTextColor(ctx.color(R.color.ps_text))
            binding.imgZoneCheck.isVisible = false
            binding.txtLatestBpm.text = "—"
            binding.txtLastReading.setText(R.string.tap_measure_hint)
            binding.gauge.showNeedle = false
            binding.gauge.setValue(40f, animate = false)
            binding.cardCurrent.setOnClickListener(null)
        }

        fun tile(v: Int) = if (s.today.count == 0) "—" else v.toString()
        binding.valMin.text = tile(s.today.min)
        binding.valAvg.text = tile(s.today.avg)
        binding.valMax.text = tile(s.today.max)

        binding.chart.setValues(s.recent)

        val env = s.environment
        binding.envGroup.isVisible = env != null
        binding.txtEnvAdvice.text = requireContext().text(s.advice)
        if (env != null) {
            binding.txtEnvLocation.text = getString(R.string.env_location_now, env.locationName)
            binding.valTemp.text = getString(R.string.temp_value, env.temperatureC.toInt())
            binding.lblTemp.setText(env.conditionRes)
            binding.icTemp.setImageResource(if (WeatherCode.isSunny(env.weatherCode)) R.drawable.ic_sun else R.drawable.ic_cloud)
            binding.valHumidity.text = env.humidity?.let { "$it%" } ?: "—"
            binding.valAqi.text = env.aqi?.toString() ?: "—"
            binding.lblAqi.text = env.aqiLevel?.let { getString(R.string.aqi_label, getString(it.labelRes)) } ?: getString(R.string.label_aqi)
            env.aqiLevel?.let { binding.icAqi.imageTintList = ColorStateList.valueOf(ctx.color(it.colorRes())) }
        } else {
            binding.txtEnvLocation.setText(R.string.env_loading)
        }
    }

    private fun renderDevice(status: DeviceStatus) {
        val (text, color) = when (status) {
            DeviceStatus.CHECKING -> R.string.device_checking to R.color.ps_text_mute
            DeviceStatus.ONLINE -> R.string.device_online to R.color.zone_light
            DeviceStatus.OFFLINE -> R.string.device_offline to R.color.zone_peak
            DeviceStatus.DEMO -> R.string.device_demo to R.color.zone_moderate
        }
        binding.txtDevice.setText(text)
        binding.txtDevice.compoundDrawablesRelative[0]?.setTint(requireContext().color(color))
        binding.txtDevice.setOnClickListener { openTab(R.id.settingsFragment) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        _binding?.let { outState.putBoolean(KEY_ZONE_INFO, it.txtZoneInfo.isVisible) }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        private const val KEY_ZONE_INFO = "zone_info_visible"
    }
}
