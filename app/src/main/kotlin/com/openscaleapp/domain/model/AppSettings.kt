package com.openscaleapp.domain.model

import androidx.compose.runtime.Immutable

enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage(val code: String) {
    SYSTEM(""),
    EN("en"),
    RU("ru")
}

@Immutable
data class AppSettings(
    val theme: AppTheme = AppTheme.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val dynamicColor: Boolean = true
)
