package com.example.androidapp                                        // Ryan | XML version of Owen's starter.

import android.app.Activity                                           // Standard Android activity.
import android.os.Bundle                                              // Saved screen state.
import com.example.androidapp.databinding.ActivityMainBinding         // Generated from activity_main.xml.

class MainActivity : Activity() {                                     // Keep the team's existing launcher.
    override fun onCreate(savedInstanceState: Bundle?) {              // Display the starter layout.
        super.onCreate(savedInstanceState)                            // Restore Android state.
        val binding = ActivityMainBinding.inflate(layoutInflater)     // Inflate the XML once.
        setContentView(binding.root)                                  // Show the bound view.
    }                                                                 // End of onCreate.
}                                                                     // End of MainActivity.
