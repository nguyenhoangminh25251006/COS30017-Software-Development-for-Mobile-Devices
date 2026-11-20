package com.example.myapplication

import android.os.Bundle
import com.google.android.material.snackbar.Snackbar
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.findNavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import android.view.Menu
import android.view.MenuItem
import com.example.myapplication.databinding.ActivityMainBinding

/**
 * MainActivity cho dự án bài tập Tuần 1 (Week 1).
 * Sử dụng kiến trúc Single-Activity kết hợp với Navigation Component và View Binding:
 * - Quản lý thanh công cụ AppBar (Toolbar).
 * - Quản lý điều hướng giữa các Fragment (FirstFragment <-> SecondFragment) trong NavHostFragment.
 * - Xử lý Floating Action Button (FAB) và hiển thị thông báo Snackbar.
 */
class MainActivity : AppCompatActivity() {

    // Cấu hình thanh AppBar cho Navigation (quản lý nút mũi tên Up/Back)
    private lateinit var appBarConfiguration: AppBarConfiguration

    // Đối tượng View Binding tự động sinh từ layout activity_main.xml
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Kích hoạt chế độ viền-sát-viền (Edge-to-Edge)
        enableEdgeToEdge()

        // 1. Nạp (inflate) giao diện thông qua View Binding và gắn vào ContentView
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 2. Xử lý khoảng đệm WindowInsets để tránh tai thỏ và thanh điều hướng hệ thống
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 3. Thiết lập Toolbar làm Action Bar chính cho Activity
        setSupportActionBar(binding.toolbar)

        // 4. Lấy NavController từ NavHostFragment được khai báo trong XML
        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment_content_main) as NavHostFragment
        val navController = navHostFragment.navController

        // 5. Kết hợp Action Bar với Navigation Controller để tự động cập nhật tiêu đề và nút Back
        appBarConfiguration = AppBarConfiguration(navController.graph)
        setupActionBarWithNavController(navController, appBarConfiguration)

        // 6. Xử lý sự kiện click vào nút hành động nổi (Floating Action Button - FAB)
        binding.fab.setOnClickListener { view ->
            Snackbar.make(view, "Replace with your own action", Snackbar.LENGTH_LONG)
                .setAction("Action", null)
                .setAnchorView(R.id.fab).show()
        }
    }

    /**
     * Khởi tạo Menu tùy chọn trên thanh công cụ (Action Bar)
     */
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    /**
     * Xử lý sự kiện khi người dùng nhấn vào các mục trong Menu
     */
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> true
            else -> super.onOptionsItemSelected(item)
        }
    }

    /**
     * Xử lý khi người dùng nhấn nút điều hướng mũi tên Up trên Action Bar:
     * Điều hướng ngược lại trong ngăn xếp Navigation hoặc gọi mặc định của Activity.
     */
    override fun onSupportNavigateUp(): Boolean {
        val navController = findNavController(R.id.nav_host_fragment_content_main)
        return navController.navigateUp(appBarConfiguration)
                || super.onSupportNavigateUp()
    }
}
