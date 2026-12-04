package com.example.pulsesense.ui.settings

import androidx.core.os.LocaleListCompat
import androidx.core.content.ContextCompat
import androidx.appcompat.app.AppCompatDelegate
import androidx.activity.result.contract.ActivityResultContracts
import android.content.pm.PackageManager
import android.Manifest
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
        appViewModelFactory { SettingsViewModel(
                it.settingsRepository, it.deviceRepository, it.sessionRepository,
                it.locationRepository, it.environmentRepository,
            )
        }
    }

    /** Chỉ xin quyền COARSE; người dùng từ chối thì vẫn chọn tay được thành phố. */
    private val locationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.useDeviceLocation(getString(R.string.my_location))
        else Snackbar.make(binding.root, R.string.msg_location_denied, Snackbar.LENGTH_LONG).show()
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
        binding.inputCity.setOnItemClickListener { _, _, pos, _ -> viewModel.setCity(City.PRESETS[pos]) }
        binding.btnMyLocation.setOnClickListener {
            val granted = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) viewModel.useDeviceLocation(getString(R.string.my_location))
            else locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        viewModel.locating.observe(viewLifecycleOwner) { busy ->
            binding.progressLocation.isVisible = busy
            binding.btnMyLocation.isEnabled = !busy
        }

        // Ngôn ngữ riêng cho app (per-app language, AndroidX AppCompat): đổi là áp dụng ngay.
        val tags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        binding.toggleLanguage.check(
            when {
                tags.startsWith("vi") -> R.id.btn_lang_vi
                tags.startsWith("en") -> R.id.btn_lang_en
                else -> R.id.btn_lang_system
            },
        )
        binding.toggleLanguage.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            val locales = when (id) {
                R.id.btn_lang_vi -> LocaleListCompat.forLanguageTags("vi")
                R.id.btn_lang_en -> LocaleListCompat.forLanguageTags("en")
                else -> LocaleListCompat.getEmptyLocaleList()
            }
            if (locales.toLanguageTags() != AppCompatDelegate.getApplicationLocales().toLanguageTags()) {
                AppCompatDelegate.setApplicationLocales(locales)
            }
        }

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
            binding.inputCity.setText(
                if (s.city.fromDevice) getString(R.string.city_from_device, s.city.name) else s.city.name, false,
            )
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
