package com.example.androidapp                                       // Ryan | XML version of Owen's starter.

import android.app.Activity                                          // Standard Android activity.
import android.content.Intent                                        // Start the workshop screen.
import android.view.View                                             // Only show the shortcut in debug builds.
import android.os.Bundle                                             // Saved screen state.
import com.example.androidapp.databinding.ActivityMainBinding        // Generated from activity_main.xml.

class MainActivity : Activity() {                                    // Keep the team's existing launcher.
    override fun onCreate(savedInstanceState: Bundle?) {             // Display the starter layout.
        super.onCreate(savedInstanceState)                           // Restore Android state.
        val binding = ActivityMainBinding.inflate(layoutInflater)    // Inflate the XML once.
        setContentView(binding.root)                                 // Show the bound view.
        if (BuildConfig.DEBUG) {                                     // Remove this block once the group login is ready.
            binding.jwtDemoButton.visibility = View.VISIBLE          // The release launcher keeps its original greeting.
            binding.jwtDemoButton.setOnClickListener {               // No credentials travel in the intent.
                val screen = "$packageName.jwt.JwtLoginActivity"     // This activity exists only in src/debug.
                startActivity(Intent().setClassName(this, screen))   // Open the XML test login.
            }                                                        // End of click listener.
        }                                                            // End of debug shortcut.
    }                                                                // End of onCreate.
}                                                                    // End of MainActivity.
