package com.example.androidapp

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.androidapp.dashboard.DashboardFragment
import com.example.androidapp.databinding.ActivityMainBinding

// Authors: bbcares1 and Ryan
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // BottomNavigationView handles the bottom system inset itself.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(left = bars.left, top = bars.top, right = bars.right)
            insets
        }

        val host = supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment
        binding.navigation.setupWithNavController(host.navController)
        binding.navigation.setOnItemReselectedListener { item ->
            if (item.itemId == R.id.home) {
                val home = host.childFragmentManager.primaryNavigationFragment as? DashboardFragment
                home?.scrollToTop()
            }
        }
    }
}
