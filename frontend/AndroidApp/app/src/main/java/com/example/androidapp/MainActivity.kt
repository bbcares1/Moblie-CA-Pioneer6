package com.example.androidapp

import android.graphics.Color
import android.view.View
import androidx.core.view.isVisible
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import com.example.androidapp.dashboard.DashboardFragment
import com.example.androidapp.databinding.ActivityMainBinding

// Authors: bbcares1 and Imran
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        fitAppWindow(binding.root)

        val host = supportFragmentManager.findFragmentById(R.id.navHost) as NavHostFragment
        val nav = host.navController
        nav.addOnDestinationChangedListener { _, destination, _ ->
            val id = when (destination.id) {
                R.id.goalReview, R.id.savedRecommendations -> R.id.chat
                else -> destination.id
            }
            binding.navigation.menu.findItem(id)?.isChecked = true
        }
        binding.navigation.setOnItemSelectedListener { item ->
            when {
                item.itemId == R.id.home -> {
                    nav.popBackStack(R.id.home, false)
                    val home = host.childFragmentManager.primaryNavigationFragment as? DashboardFragment
                    home?.scrollToTop()
                }
                nav.currentDestination?.id != item.itemId -> {
                    nav.navigate(item.itemId, null, navOptions { popUpTo(R.id.home) })
                }
            }
            true
        }
    }
}

// Authors: bbcares1 and Imran
internal fun AppCompatActivity.fitAppWindow(root: View) {
    val lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)
    val navigation = root.findViewById<View>(R.id.navigation)
    ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        val typing = keyboard > bars.bottom
        navigation?.isVisible = !typing
        // The navigation bar handles its own insets when the keyboard is closed.
        view.updatePadding(left = bars.left, top = bars.top, right = bars.right,
            bottom = if (typing) keyboard else 0)
        insets
    }
}
