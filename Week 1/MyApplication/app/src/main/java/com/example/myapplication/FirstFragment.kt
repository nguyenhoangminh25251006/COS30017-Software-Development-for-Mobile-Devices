package com.example.myapplication

import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.example.myapplication.databinding.FragmentFirstBinding

/**
 * [FirstFragment] là màn hình Fragment đầu tiên (điểm đến mặc định - Start Destination) trong Navigation Graph.
 * Sử dụng View Binding để tương tác an toàn với các view trong XML.
 */
class FirstFragment : Fragment() {

    // Biến lưu trữ binding có thể null khi View bị hủy
    private var _binding: FragmentFirstBinding? = null

    // Thuộc tính tiện ích chỉ hợp lệ trong khoảng thời gian từ onCreateView đến onDestroyView
    private val binding get() = _binding!!

    /**
     * Nạp (inflate) layout XML của Fragment này thông qua View Binding
     */
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFirstBinding.inflate(inflater, container, false)
        return binding.root
    }

    /**
     * Được gọi ngay sau khi view của Fragment đã được tạo xong:
     * Đăng ký sự kiện click nút bấm để chuyển sang SecondFragment thông qua Navigation Component.
     */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.buttonFirst.setOnClickListener {
            // Thực hiện hành động điều hướng từ FirstFragment sang SecondFragment
            findNavController().navigate(R.id.action_FirstFragment_to_SecondFragment)
        }
    }

    /**
     * Dọn dẹp binding khi View bị hủy để tránh rò rỉ bộ nhớ (Memory Leak)
     */
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
