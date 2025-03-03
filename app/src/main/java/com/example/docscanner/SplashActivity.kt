package com.example.docscanner.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.docscanner.MainActivity
import com.example.docscanner.R
import com.example.docscanner.databinding.ActivitySplashBinding

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySplashBinding
    private val SPLASH_DISPLAY_TIME: Long = 1500 // 1.5 seconds

    override fun onCreate(savedInstanceState: Bundle?) {
        // Use the new SplashScreen API for Android 12+
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val splashScreen = installSplashScreen()
            splashScreen.setKeepOnScreenCondition { true }
        }

        super.onCreate(savedInstanceState)

        // Make the splash screen fullscreen
        makeFullScreen()

        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Add a small animation to the logo
        binding.appLogo.alpha = 0f
        binding.appLogo.animate().alpha(1f).duration = 500

        binding.appName.alpha = 0f
        binding.appName.animate().alpha(1f).duration = 800

        // Navigate to MainActivity after delay
        Handler(Looper.getMainLooper()).postDelayed({
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()

            // Add a nice transition animation
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out)
        }, SPLASH_DISPLAY_TIME)
    }

    private fun makeFullScreen() {
        // Make the activity fullscreen
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Hide the status bar
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.statusBars())

        // Keep screen on during splash
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}