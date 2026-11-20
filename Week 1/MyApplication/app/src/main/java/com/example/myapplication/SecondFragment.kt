package com.example.myapplication

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.example.myapplication.databinding.FragmentSecondBinding

/**
 * [SecondFragment] là màn hình Fragment thứ hai trong Navigation Graph.
 * Cung cấp nút bấm để quay trở lại FirstFragment.
 */
class SecondFragment : Fragment() {

    // Biến lưu trữ binding có thể null khi View bị hủy
    private var _binding: FragmentSecondBinding? = null

    // Thuộc tính tiện ích truy cập non-null an toàn giữa onCreateView và onDestroyView
    private val binding get() = _binding!!

    /**
     * Nạp (inflate) layout XML fragment_second.xml
     */
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSecondBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Gán sự kiện click nút bấm để quay trở về FirstFragment
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.buttonSecond.setOnClickListener {
            // Thực hiện hành động điều hướng từ SecondFragment quay về FirstFragment
            findNavController().navigate(R.id.action_SecondFragment_to_FirstFragment)
        }
    }

    /**
     * Hủy liên kết binding khi view bị destroy để chống memory leak
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
