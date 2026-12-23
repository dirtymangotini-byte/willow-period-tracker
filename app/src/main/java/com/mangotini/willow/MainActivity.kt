package com.mangotini.willow

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.mangotini.willow.text.AppLanguage
import com.mangotini.willow.text.AppStrings
import com.mangotini.willow.ui.WillowRoot
import com.mangotini.willow.ui.theme.WillowTheme

/**
 * FragmentActivity (not plain ComponentActivity) so the optional app lock can show the
 * Android biometric prompt. Everything else is the same single-activity Compose app.
 */
class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels { MainViewModel.factory(application) }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppStrings.useAndroid(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            WillowTheme {
                WillowRoot(
                    viewModel = viewModel,
                    onSecureChange = { secure -> applySecureFlag(secure) }
                )
            }
        }
    }

    /** Adds or clears FLAG_SECURE on the window: blank app-switcher card and no screenshots. */
    private fun applySecureFlag(secure: Boolean) {
        runOnUiThread {
            if (window == null) return@runOnUiThread
            if (secure) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Locks again if the app was in the background for longer than the idle time.
        viewModel.onAppForeground()
    }

    override fun onStop() {
        super.onStop()
        // Keep the app-switcher card blank while Willow is in the background too.
        if (viewModel.state.value.privacy.blockScreenshots) {
            applySecureFlag(true)
        }
        viewModel.onAppBackground()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshToday()
    }
}
