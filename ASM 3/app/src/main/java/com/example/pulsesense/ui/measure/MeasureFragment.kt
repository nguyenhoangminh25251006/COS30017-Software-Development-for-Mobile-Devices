package com.example.pulsesense.ui.measure

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.pulsesense.R
import com.example.pulsesense.databinding.FragmentMeasureBinding
import com.example.pulsesense.ui.common.appViewModelFactory
import com.example.pulsesense.ui.common.openTab
import com.example.pulsesense.ui.common.sessionArgs
import com.example.pulsesense.ui.common.container
import com.example.pulsesense.ui.measure.MeasureViewModel.Phase
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Màn hình đo trực tiếp (Figma 11 / 14). Fragment chỉ hiển thị state;
 * toàn bộ logic kết nối & tính toán nằm trong [MeasureViewModel].
 */
class MeasureFragment : Fragment(R.layout.fragment_measure) {

    private var _binding: FragmentMeasureBinding? = null
    private val binding get() = _binding!!

    internal val viewModel: MeasureViewModel by viewModels {
        appViewModelFactory {
            MeasureViewModel(it.deviceRepository, it.sessionRepository, it.environmentRepository, it.settingsRepository)
        }
    }

    private var tone: ToneGenerator? = null
    private var currentBpm = 0

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentMeasureBinding.bind(view)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnRetry.setOnClickListener { viewModel.retry() }
        binding.btnDemo.setOnClickListener { viewModel.useDemoSensor() }
        binding.btnOpenSettings.setOnClickListener {
            // Đóng màn đo trước, rồi chuyển tab như bottom nav (tránh nhét Settings vào stack của tab khác).
            findNavController().popBackStack()
            openTab(R.id.settingsFragment)
        }
        binding.btnMute.setOnClickListener {
            container.settingsRepository.update { it.copy(soundOn = !it.soundOn) }
            renderSound()
        }
        renderSound()

        val history = viewModel.waveHistory
        if (history.isNotEmpty()) binding.waveform.setSamples(history)
        var pendingStickyWave = viewModel.waveSamples.value

        viewModel.state.observe(viewLifecycleOwner, ::render)
        viewModel.waveSamples.observe(viewLifecycleOwner) { samples ->
            if (samples === pendingStickyWave) {
                pendingStickyWave = null
                return@observe
            }
            pendingStickyWave = null
            if (samples.isNotEmpty()) binding.waveform.addSamples(samples)
        }
        viewModel.saved.observe(viewLifecycleOwner) { event ->
            event.consume()?.let { id ->
                findNavController().navigate(R.id.action_measure_to_detail, sessionArgs(id))
            }
        }

        // Nhịp đập của vòng + tiếng "tít" theo đúng BPM hiện tại. repeatOnLifecycle
        // tự dừng vòng lặp khi app xuống nền (không phát âm thanh/animation vô ích).
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    val bpm = currentBpm
                    if (bpm in 30..220) {
                        binding.ring.beat()
                        if (container.settingsRepository.current.soundOn) tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 40)
                        delay(60_000L / bpm)
                    } else {
                        delay(250)
                    }
                }
            }
        }
    }

    private fun render(s: MeasureViewModel.UiState) {
        val measuring = s.phase == Phase.MEASURING || s.phase == Phase.COMPLETED
        val offline = s.phase == Phase.OFFLINE
        if (s.phase == Phase.CONNECTING) binding.waveform.clear()
        currentBpm = if (s.phase == Phase.MEASURING && s.finger) s.bpm else 0

        binding.ring.active = measuring && s.finger
        binding.bpmGroup.isVisible = measuring && s.bpm > 0
        binding.txtRingStatus.isVisible = !binding.bpmGroup.isVisible
        binding.txtRingStatus.text = getString(
            when {
                offline -> R.string.status_no_signal
                s.phase == Phase.CONNECTING -> R.string.status_connecting
                !s.finger -> R.string.status_place_finger
                else -> R.string.status_detecting
            }
        )
        binding.txtBpm.text = s.bpm.toString()
        binding.txtTransport.text = if (offline) getString(R.string.status_offline)
        else getString(R.string.status_live_transport, getString(s.transport.labelRes))
        binding.txtTransport.setTextColor(
            ContextCompat.getColor(requireContext(), if (offline) R.color.zone_peak else R.color.ps_teal)
        )

        binding.chipsRow.isVisible = !offline
        binding.txtHint.isVisible = !offline
        binding.waveCard.isVisible = !offline
        binding.progressContainer.isVisible = !offline
        binding.offlineCard.isVisible = offline

        binding.txtSpo2.text = if (s.spo2 in 70..100) getString(R.string.spo2_value, s.spo2) else getString(R.string.spo2_empty)
        binding.txtSignal.text = getString(if (s.finger) R.string.signal_good else R.string.signal_no_finger)
        binding.txtSignal.compoundDrawablesRelative[0]?.setTint(
            ContextCompat.getColor(requireContext(), if (s.finger) R.color.zone_light else R.color.zone_hard)
        )

        val pct = (s.progress * 100).toInt()
        binding.progress.progress = (s.progress * 1000).toInt()
        binding.txtProgress.text = when (s.phase) {
            Phase.CONNECTING -> getString(R.string.status_connecting)
            Phase.COMPLETED -> getString(R.string.measure_done)
            else -> if (s.finger) getString(R.string.measuring_pct, pct) else getString(R.string.paused_pct, pct)
        }
        binding.progress.contentDescription = binding.txtProgress.text

        if (offline) {
            binding.txtOfflineDetail.text = getString(R.string.offline_detail, s.address, s.error ?: "")
        }

        if (s.phase == Phase.COMPLETED && !s.saving && childFragmentManager.findFragmentByTag(SaveSessionBottomSheet.TAG) == null) {
            SaveSessionBottomSheet().show(childFragmentManager, SaveSessionBottomSheet.TAG)
        }
    }

    private fun renderSound() {
        val on = container.settingsRepository.current.soundOn
        binding.btnMute.alpha = if (on) 1f else 0.5f
        binding.btnMute.contentDescription = getString(if (on) R.string.cd_sound_on else R.string.cd_sound_off)
    }

    override fun onResume() {
        super.onResume()
        // Giữ màn hình sáng trong lúc đo – chỉ áp dụng cho cửa sổ này, không cần quyền WAKE_LOCK.
        requireActivity().window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 40) }.getOrNull()
    }

    override fun onPause() {
        requireActivity().window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        tone?.release()
        tone = null
        super.onPause()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
