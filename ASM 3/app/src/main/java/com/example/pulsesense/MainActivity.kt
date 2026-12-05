package com.example.pulsesense

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.pulsesense.databinding.ActivityMainBinding

/**
 * Single-activity host. Mọi màn hình là Fragment trong nav_graph; Activity chỉ
 * lo thanh điều hướng dưới và nút Measure ở giữa.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController

    /** Màn hình cấp cao nhất hiển thị bottom nav; các màn chi tiết/đo thì ẩn để có thêm chỗ. */
    private val topLevel = setOf(R.id.homeFragment, R.id.historyFragment, R.id.airFragment, R.id.settingsFragment)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App chỉ có theme tối → ép icon status/nav bar màu sáng.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val host = supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment
        navController = host.navController
        binding.bottomNav.setupWithNavController(navController)

        binding.fabMeasure.setOnClickListener {
            navController.navigate(R.id.measureFragment)
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val showNav = destination.id in topLevel
            binding.bottomNav.isVisible = showNav
            binding.fabMeasure.isVisible = showNav
            ViewCompat.requestApplyInsets(binding.navHost)
        }

        // Edge-to-edge: đẩy nội dung tránh status bar, display cutout và nav bar ở cả portrait lẫn landscape.
        ViewCompat.setOnApplyWindowInsetsListener(binding.navHost) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.updatePadding(
                left = bars.left,
                top = bars.top,
                right = bars.right,
                bottom = if (binding.bottomNav.isVisible) 0 else bars.bottom,
            )
            insets
        }
    }
}
