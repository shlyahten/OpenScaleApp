package com.openscaleapp.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data object HistoryRoute

@Serializable
data class RecordDetailRoute(val recordId: String)

@Serializable
data object SettingsRoute
