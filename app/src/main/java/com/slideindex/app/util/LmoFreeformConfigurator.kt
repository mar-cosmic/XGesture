package com.slideindex.app.util

import android.util.Base64
import android.util.Log
import com.slideindex.app.privilege.PrivilegeGateway

/**
 * Ajusta tamanho/DPI da janela do LMOFreeform (Lineage/LMODroid/Halcyon) e reinicia o
 * processo persistente dele para que as preferências sejam recarregadas.
 *
 * O receptor `StartFreeformReceiver` lê `SharedPreferences("config")` do pacote
 * `com.libremobileos.freeform`: `freeform_width`, `freeform_height` e `freeform_dpi`.
 */
object LmoFreeformConfigurator {
    private const val TAG = "LmoFreeformConfig"
    private const val PREFS_PATH =
        "/data/data/com.libremobileos.freeform/shared_prefs/config.xml"

    data class SizePreset(val width: Int, val height: Int, val dpi: Int = 420)

    val presets: List<SizePreset> = listOf(
        SizePreset(300, 450),
        SizePreset(450, 600),
        SizePreset(600, 600),
        SizePreset(600, 450),
    )

    @Volatile
    var lastFreeformPackage: String? = null

    fun applyPreset(index: Int): Boolean {
        val preset = presets.getOrNull(index) ?: return false
        return applySize(preset.width, preset.height, preset.dpi)
    }

    fun applySize(width: Int, height: Int, dpi: Int): Boolean {
        if (!TaskManagerUtil.hasPrivilegedAccess()) return false
        val w = width.coerceIn(150, 600)
        val h = height.coerceIn(150, 600)
        val d = dpi.coerceIn(160, 640)
        val xml = "<?xml version='1.0' encoding='utf-8' standalone='yes' ?>" +
            "<map>" +
            "<int name=\"freeform_width\" value=\"$w\" />" +
            "<int name=\"freeform_height\" value=\"$h\" />" +
            "<int name=\"freeform_dpi\" value=\"$d\" />" +
            "</map>"
        val b64 = Base64.encodeToString(xml.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val command =
            "mkdir -p /data/data/com.libremobileos.freeform/shared_prefs && " +
                "echo '$b64' | base64 -d > $PREFS_PATH && " +
                "chown system:system $PREFS_PATH && chmod 660 $PREFS_PATH && " +
                "(kill \$(pidof com.libremobileos.freeform) 2>/dev/null || true)"
        val result = runCatching {
            TaskManagerUtil.runShellCommandLine(
                command = command,
                useRoot = PrivilegeGateway.isRootMode(),
            )
        }.getOrElse { error ->
            Log.e(TAG, "applySize shell failed", error)
            return false
        }
        Log.i(TAG, "applySize ${w}x$h@$d exit=${result.exitCode} out=${result.output.take(120)}")
        return result.exitCode == 0
    }
}
