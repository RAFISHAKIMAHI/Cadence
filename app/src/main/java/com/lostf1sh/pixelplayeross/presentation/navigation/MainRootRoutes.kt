package com.lostf1sh.pixelplayeross.presentation.navigation

import com.lostf1sh.pixelplayeross.data.model.AppTabId

internal fun isMainRootRoute(route: String?): Boolean =
    AppTabId.fromRoute(route) != null || route == Screen.Library.route

internal fun mainRootRouteIndex(route: String?): Int? {
    val tab = AppTabId.fromRoute(route)
    if (tab != null) return tab.ordinal
    return if (route == Screen.Library.route) AppTabId.entries.size else null
}
