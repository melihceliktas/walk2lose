package com.example.walk2lose

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.core.app.ActivityCompat
import com.example.walk2lose.ui.theme.Walk2LoseTheme
import org.osmdroid.config.Configuration

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure osmdroid user agent and preferences (descriptive User-Agent per OSM tile policy)
        Configuration.getInstance().apply {
            load(applicationContext, getSharedPreferences("osmdroid", MODE_PRIVATE))
            userAgentValue = "Walk2Lose/1.0 (Android; melihceliktas4@gmail.com)"
        }

        val profileViewModel = ProfileViewModel()
        profileViewModel.startDailyResetTimer()

        enableEdgeToEdge()
        requestLocationPermission()
        setContent {
            Walk2LoseTheme {
                AppNavigation()
            }
        }
    }

    private fun requestLocationPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            1001
        )
    }
}
