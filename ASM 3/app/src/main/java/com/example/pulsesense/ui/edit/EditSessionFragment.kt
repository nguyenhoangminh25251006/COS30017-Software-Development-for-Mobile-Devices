package com.example.pulsesense.ui.edit

import com.example.pulsesense.ui.common.text
import android.os.Bundle
import android.view.View
import android.widget.EditText
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.pulsesense.R
import com.example.pulsesense.databinding.FragmentEditSessionBinding
import com.example.pulsesense.domain.ActivityTag
import com.example.pulsesense.ui.common.Formatters
import com.example.pulsesense.ui.common.appViewModelFactory
import com.google.android.material.chip.Chip
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Calendar
import java.util.TimeZone

/** Figma 16_add_edit_validation. */
class EditSessionFragment : Fragment(R.layout.fragment_edit_session) {

    private var _binding: FragmentEditSessionBinding? = null
    private val binding get() = _binding!!
    private val sessionId by lazy { arguments?.getLong("sessionId", EditSessionViewModel.NEW) ?: EditSessionViewModel.NEW }

    private val viewModel: EditSessionViewModel by viewModels {
        appViewModelFactory { EditSessionViewModel(sessionId, it.sessionRepository, it.environmentRepository) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentEditSessionBinding.bind(view)
        binding.txtTitle.setText(if (viewModel.isEdit) R.string.title_edit_reading else R.string.title_add_reading)
        binding.txtIntro.setText(if (viewModel.isEdit) R.string.edit_intro else R.string.add_intro)
        binding.btnClose.setOnClickListener { findNavController().navigateUp() }

        ActivityTag.entries.forEach { tag ->
            val chip = layoutInflater.inflate(R.layout.item_choice_chip, binding.chipsActivity, false) as Chip
            chip.id = View.generateViewId()
            chip.setText(tag.labelRes)
            chip.tag = tag
            chip.setOnCheckedChangeListener { _, checked -> if (checked && !syncing) viewModel.update { it.copy(tag = tag) } }
            binding.chipsActivity.addView(chip)
        }

        binding.inputBpm.doAfterTextChanged { t -> if (!syncing) viewModel.update { it.copy(bpm = t.toString()) } }
        binding.inputSpo2.doAfterTextChanged { t -> if (!syncing) viewModel.update { it.copy(spo2 = t.toString()) } }
        binding.inputNote.doAfterTextChanged { t -> if (!syncing) viewModel.update { it.copy(note = t.toString()) } }
        binding.inputDate.setOnClickListener { pickDate() }
        binding.inputTime.setOnClickListener { pickTime() }
        binding.btnSave.setOnClickListener { viewModel.save() }

        viewModel.form.observe(viewLifecycleOwner, ::renderForm)
        viewModel.errors.observe(viewLifecycleOwner) { e ->
            val ctx = requireContext()
            binding.layoutBpm.error = e.bpmError?.let(ctx::text)
            binding.layoutSpo2.error = e.spo2Error?.let(ctx::text)
            binding.layoutNote.error = e.noteError?.let(ctx::text)
            binding.layoutDate.error = e.timeError?.let(ctx::text)
        }
        viewModel.canSave.observe(viewLifecycleOwner) { ok ->
            binding.btnSave.isEnabled = ok
            binding.txtSaveHint.visibility = if (ok) View.INVISIBLE else View.VISIBLE
        }
        viewModel.done.observe(viewLifecycleOwner) { e -> e.consume()?.let { findNavController().navigateUp() } }
    }

    private var syncing = false

    /** Đồng bộ ViewModel → View mà không kích hoạt lại TextWatcher (tránh vòng lặp). */
    private fun renderForm(f: EditSessionViewModel.Form) {
        syncing = true
        setIfDifferent(binding.inputBpm, f.bpm)
        setIfDifferent(binding.inputSpo2, f.spo2)
        setIfDifferent(binding.inputNote, f.note)
        binding.inputDate.setText(Formatters.date(f.timestamp))
        binding.inputTime.setText(Formatters.time(f.timestamp))
        for (i in 0 until binding.chipsActivity.childCount) {
            val chip = binding.chipsActivity.getChildAt(i) as Chip
            if (chip.tag == f.tag && !chip.isChecked) chip.isChecked = true
        }
        syncing = false
    }

    private fun setIfDifferent(view: EditText, value: String) {
        if (view.text.toString() != value) view.setText(value)
    }

    private fun pickDate() {
        val current = viewModel.form.value?.timestamp ?: return
        // MaterialDatePicker làm việc theo UTC → chuyển đổi để giữ nguyên giờ phút.
        val local = Calendar.getInstance().apply { timeInMillis = current }
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear(); set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(R.string.label_date)
            .setSelection(utc.timeInMillis)
            .setCalendarConstraints(CalendarConstraints.Builder().setValidator(DateValidatorPointBackward.now()).build())
            .build()
        picker.addOnPositiveButtonClickListener { sel ->
            val picked = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = sel }
            local.set(picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH))
            viewModel.update { it.copy(timestamp = local.timeInMillis) }
        }
        picker.show(childFragmentManager, "date")
    }

    private fun pickTime() {
        val current = viewModel.form.value?.timestamp ?: return
        val cal = Calendar.getInstance().apply { timeInMillis = current }
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(cal.get(Calendar.HOUR_OF_DAY))
            .setMinute(cal.get(Calendar.MINUTE))
            .setTitleText(R.string.label_time)
            .build()
        picker.addOnPositiveButtonClickListener {
            cal.set(Calendar.HOUR_OF_DAY, picker.hour)
            cal.set(Calendar.MINUTE, picker.minute)
            viewModel.update { it.copy(timestamp = cal.timeInMillis) }
        }
        picker.show(childFragmentManager, "time")
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
