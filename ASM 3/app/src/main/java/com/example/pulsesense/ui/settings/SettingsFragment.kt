package com.example.pulsesense.ui.settings

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.pulsesense.R
import com.example.pulsesense.data.remote.City
import com.example.pulsesense.data.sensor.Transport
import com.example.pulsesense.databinding.FragmentSettingsBinding
import com.example.pulsesense.ui.common.appViewModelFactory
import com.example.pulsesense.ui.common.color
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

/** Figma 18_settings. */
class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SettingsViewModel by viewModels {
        appViewModelFactory { SettingsViewModel(it.settingsRepository, it.deviceRepository, it.sessionRepository) }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        _binding = FragmentSettingsBinding.bind(view)

        binding.inputAddress.setOnEditorActionListener { v, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) viewModel.setAddress(v.text.toString())
            false
        }
        binding.inputAddress.setOnFocusChangeListener { v, focused ->
            if (!focused) viewModel.setAddress((v as android.widget.EditText).text.toString())
        }
        binding.btnTest.setOnClickListener { viewModel.testConnection(binding.inputAddress.text.toString()) }

        binding.toggleTransport.addOnButtonCheckedListener { _, id, checked ->
            if (checked) viewModel.setTransport(if (id == R.id.btn_ws) Transport.WEBSOCKET else Transport.HTTP_POLLING)
        }
        binding.switchDemo.setOnCheckedChangeListener { b, on -> if (b.isPressed) viewModel.setDemo(on) }
        binding.sliderAge.addOnChangeListener { _, value, fromUser -> if (fromUser) viewModel.setAge(value.toInt()) }

        val cities = City.PRESETS.map { it.name }
        binding.inputCity.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, cities))
        binding.inputCity.setOnItemClickListener { _, _, pos, _ -> viewModel.setCity(pos) }

        binding.btnDeleteAll.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_delete_all_title)
                .setMessage(R.string.dialog_delete_all_body)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete) { _, _ -> viewModel.deleteAll() }
                .show()
        }

        viewModel.state.observe(viewLifecycleOwner) { s ->
            if (!binding.inputAddress.hasFocus() && binding.inputAddress.text.toString() != s.deviceAddress) {
                binding.inputAddress.setText(s.deviceAddress)
            }
            binding.toggleTransport.check(if (s.transport == Transport.WEBSOCKET) R.id.btn_ws else R.id.btn_http)
            binding.switchDemo.isChecked = s.demoMode
            binding.sliderAge.value = s.age.toFloat().coerceIn(binding.sliderAge.valueFrom, binding.sliderAge.valueTo)
            binding.txtAge.text = getString(R.string.age_years, s.age)
            binding.txtMaxHr.text = getString(R.string.max_hr_value, viewModel.maxHr(s.age))
            binding.inputCity.setText(s.city.name, false)
        }

        viewModel.test.observe(viewLifecycleOwner) { r ->
            binding.progressTest.isVisible = r is SettingsViewModel.TestResult.Running
            binding.txtTestResult.isVisible = r != null && r !is SettingsViewModel.TestResult.Running
            when (r) {
                is SettingsViewModel.TestResult.Ok -> {
                    binding.txtTestResult.text = getString(R.string.test_ok, r.text)
                    binding.txtTestResult.setTextColor(requireContext().color(R.color.zone_light))
                }
                is SettingsViewModel.TestResult.Failed -> {
                    binding.txtTestResult.text = getString(R.string.test_failed, r.text)
                    binding.txtTestResult.setTextColor(requireContext().color(R.color.zone_peak))
                }
                else -> Unit
            }
        }
        viewModel.message.observe(viewLifecycleOwner) { e ->
            e.consume()?.let { Snackbar.make(binding.root, it, Snackbar.LENGTH_SHORT).show() }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
