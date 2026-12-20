package com.openscaleapp

import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openscaleapp.domain.model.AppLanguage
import com.openscaleapp.domain.model.AppTheme
import com.openscaleapp.domain.repository.SettingsRepository
import com.openscaleapp.ui.navigation.OpenScaleAppRoot
import com.openscaleapp.ui.theme.OpenScaleAppTheme
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        enableEdgeToEdge()
        setContent {
            val appSettings by settingsRepository.settings.collectAsStateWithLifecycle()

            val isDark = when (appSettings.theme) {
                AppTheme.SYSTEM -> isSystemInDarkTheme()
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
            }

            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            ProvideAppLocale(appSettings.language) {
                OpenScaleAppTheme(
                    darkTheme = isDark,
                    dynamicColor = appSettings.dynamicColor
                ) {
                    OpenScaleAppRoot()
                }
            }
        }
    }
}

@Composable
private fun ProvideAppLocale(
    appLanguage: AppLanguage,
    content: @Composable () -> Unit
) {
    val targetLocale = when (appLanguage) {
        AppLanguage.SYSTEM -> null
        AppLanguage.EN -> Locale.ENGLISH
        AppLanguage.RU -> Locale.forLanguageTag("ru")
    }

    val context = LocalContext.current
    val localizedContext = remember(context, targetLocale) {
        if (targetLocale == null) {
            context
        } else {
            val config = Configuration(context.resources.configuration)
            config.setLocale(targetLocale)
            context.createConfigurationContext(config)
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration,
        content = content
    )
}
