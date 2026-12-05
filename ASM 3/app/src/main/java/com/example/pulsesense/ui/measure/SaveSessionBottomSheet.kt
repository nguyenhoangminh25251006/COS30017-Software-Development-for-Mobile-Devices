package com.example.pulsesense.ui.measure

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.navigation.fragment.findNavController
import com.example.pulsesense.R
import com.example.pulsesense.data.sensor.Transport
import com.example.pulsesense.databinding.SheetSaveSessionBinding
import com.example.pulsesense.domain.ActivityTag
import com.example.pulsesense.domain.AqiLevel
import com.example.pulsesense.ui.common.container
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.chip.Chip

/**
 * Bước **Create** của CRUD (Figma 12_measure_save_sheet).
 * Dùng chung ViewModel với [MeasureFragment] (owner = parent fragment) nên
 * kết quả đo không bị mất khi sheet được tạo lại sau xoay màn hình.
 */
class SaveSessionBottomSheet : BottomSheetDialogFragment() {

    private var _binding: SheetSaveSessionBinding? = null
    private val binding get() = _binding!!
    private val viewModel get() = (requireParentFragment() as MeasureFragment).viewModel

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = SheetSaveSessionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        isCancelable = false
        val result = viewModel.state.value?.result ?: return dismiss()

        binding.txtSubtitle.text = getString(R.string.sheet_subtitle, result.durationSec, result.samples.size)
        binding.valAvg.text = result.stats.avg.toString()
        binding.valMin.text = result.stats.min.toString()
        binding.valMax.text = result.stats.max.toString()
        binding.valSpo2.text = result.spo2?.let { "$it%" } ?: "—"

        val savedTag = savedInstanceState?.getString(KEY_TAG)
            ?.let { name -> ActivityTag.entries.firstOrNull { it.name == name } }
            ?: ActivityTag.RESTING

        ActivityTag.entries.forEach { tag ->
            val chip = layoutInflater.inflate(R.layout.item_choice_chip, binding.chipsActivity, false) as Chip
            chip.id = View.generateViewId()
            chip.setText(tag.labelRes)
            chip.tag = tag
            chip.isChecked = tag == savedTag
            binding.chipsActivity.addView(chip)
        }

        val env = container.environmentRepository.latest.value
        binding.txtEnv.text = env?.let {
            val aqi = it.aqi?.let { a -> " · AQI $a (${getString(AqiLevel.of(a).labelRes)})" } ?: ""
            getString(R.string.sheet_env, it.temperatureC.toInt(), it.humidity ?: 0, aqi)
        } ?: getString(R.string.sheet_env_missing)

        // Số liệu đường truyền cho Investigation (ẩn với cảm biến demo – không có mạng thật)
        val link = result.link
        val transport = viewModel.state.value?.transport
        binding.txtLink.isVisible = link != null && transport != Transport.DEMO
        if (link != null && transport != null) {
            binding.txtLink.text = getString(
                R.string.sheet_link, getString(transport.labelRes), link.messages, link.payloadBytes / 1024f, link.p95GapMs, link.lossPercent,
            )
        }

        binding.btnSave.setOnClickListener {
            val checked = binding.chipsActivity.findViewById<Chip>(binding.chipsActivity.checkedChipId)
            viewModel.save(checked?.tag as? ActivityTag ?: ActivityTag.RESTING, binding.inputNote.text?.toString().orEmpty())
            dismiss()
        }
        binding.btnDiscard.setOnClickListener {
            dismiss()
            requireParentFragment().findNavController().navigateUp()
        }
    }

    override fun onStart() {
        super.onStart()
        // Ở màn hình ngang (landscape), mở rộng toàn bộ sheet để không bị che nút Save/Discard.
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val checked = _binding?.let { b ->
            b.chipsActivity.findViewById<Chip>(b.chipsActivity.checkedChipId)?.tag as? ActivityTag
        }
        if (checked != null) outState.putString(KEY_TAG, checked.name)
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val TAG = "save_session"
        private const val KEY_TAG = "selected_tag"
    }
}
