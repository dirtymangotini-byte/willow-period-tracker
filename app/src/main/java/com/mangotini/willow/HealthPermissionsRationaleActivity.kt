package com.mangotini.willow

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mangotini.willow.text.AppLanguage
import com.mangotini.willow.ui.HealthPermissionsRationaleScreen
import com.mangotini.willow.ui.theme.WillowTheme

/**
 * Health Connect permissions rationale. Health Connect opens this screen when the user taps
 * the privacy policy link on its permission screen: on Android 14 and newer through
 * android.intent.action.VIEW_PERMISSION_USAGE, and on Android 8 to 13 through
 * androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE. It does not collect or share any data.
 */
class HealthPermissionsRationaleActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            WillowTheme {
                HealthPermissionsRationaleScreen(onClose = { finish() })
            }
        }
    }
}
