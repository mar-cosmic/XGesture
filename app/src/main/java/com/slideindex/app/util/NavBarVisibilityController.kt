package com.slideindex.app.util

import android.util.Log

/**
 * Mostra/oculta a barra de navegação de 3 botões via overlay da SystemUI + Shizuku/root.
 *
 * Neste ROM (Halcyon / Android 17) `policy_control` não remove a barra; o overlay
 * `com.android.internal.systemui.navbar.threebutton` é quem a desenha. Desativá-lo esconde
 * os 3 botões e reativá-lo os traz de volta na hora.
 */
object NavBarVisibilityController {
    private const val TAG = "NavBarVisibility"

    private const val THREE_BUTTON_OVERLAY = "com.android.internal.systemui.navbar.threebutton"

    fun apply(visible: Boolean): Boolean {
        if (!TaskManagerUtil.hasPrivilegedAccess()) return false
        val action = if (visible) "enable" else "disable"
        val ok = runCatching {
            TaskManagerUtil.runShellCommand(
                "cmd",
                "overlay",
                action,
                "--user",
                "0",
                THREE_BUTTON_OVERLAY,
            )
        }.getOrElse { error ->
            Log.e(TAG, "apply failed visible=$visible", error)
            false
        }
        return ok
    }
}
