package com.lostf1sh.pixelplayeross.data.preferences

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** Launcher icon color variants selectable from Settings -> Appearance. */
enum class AppIconVariant(val storageKey: String, val aliasClassName: String) {
    GREEN("green", "com.lostf1sh.pixelplayeross.LauncherDefault"),
    SOFT_MINT("soft_mint", "com.lostf1sh.pixelplayeross.LauncherMint");

    companion object {
        val DEFAULT = GREEN

        fun fromStorageKey(key: String?): AppIconVariant =
            entries.firstOrNull { it.storageKey == key } ?: DEFAULT

        /**
         * Enables the selected launcher activity-alias and disables the others without killing
         * the running process.
         */
        fun apply(context: Context, variant: AppIconVariant) {
            val pm = context.packageManager
            val pkg = context.packageName
            entries.forEach { entry ->
                val component = ComponentName(pkg, entry.aliasClassName)
                val desiredState = if (entry == variant) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                if (pm.getComponentEnabledSetting(component) != desiredState) {
                    pm.setComponentEnabledSetting(
                        component,
                        desiredState,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
    }
}
