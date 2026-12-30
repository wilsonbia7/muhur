package io.github.wilsonbia7.muhur.core

/** System packages that need special treatment. */
object SystemApps {
    const val SETTINGS = "com.android.settings"

    /** Screens from which the lock itself could be switched off or removed. They follow the Settings lock. */
    private val settingsGroup = setOf(
        SETTINGS,
        "com.samsung.accessibility",
        "com.samsung.android.lool",
        "com.samsung.android.sm",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.samsung.android.packageinstaller",
    )

    /** Short-lived system windows on top of an app. Seeing one does not mean the app was left. */
    val transient = setOf(
        "android",
        "com.android.systemui",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.samsung.android.permissioncontroller",
        "com.android.intentresolver",
        "com.android.credentialmanager",
        "com.samsung.android.biometrics.app.setting",
    )

    /** The name under which a package is listed, locked and unlocked. */
    fun lockKey(packageName: String) = if (packageName in settingsGroup) SETTINGS else packageName
}
