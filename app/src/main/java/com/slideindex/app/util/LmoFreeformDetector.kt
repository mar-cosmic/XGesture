package com.slideindex.app.util

import android.util.Log

/**
 * Detecta janelas livres do LMO/SystemUI consultando o estado real do sistema.
 *
 * No Halcyon/LMODroid cada janela livre é uma task rodando em um display virtual
 * (`Display: mDisplayId=N`, N != 0). Assim não dependemos de memória do app nem de quem
 * abriu a janela.
 */
object LmoFreeformDetector {
    private const val TAG = "LmoFreeformDetector"

    private val displayHeader = Regex("""Display:\s*mDisplayId=(\d+)""")
    private val packagePattern = Regex("""(?:A=\d+:|ActivityRecord\{[^}]*\bu\d+\s+)([a-zA-Z0-9_.]+)""")

    /** Pacotes com uma janela livre aberta agora. */
    fun packagesInFreeWindows(): Set<String> {
        if (!TaskManagerUtil.hasPrivilegedAccess()) return emptySet()
        val result = runCatching {
            TaskManagerUtil.runShellCommandOutput("dumpsys", "window", "displays")
        }.getOrElse { error ->
            Log.w(TAG, "dumpsys failed", error)
            return emptySet()
        }
        if (result.exitCode != 0 && result.output.isBlank()) return emptySet()
        return parse(result.output)
    }

    fun isPackageInFreeWindow(packageName: String): Boolean =
        packageName in packagesInFreeWindows()

    internal fun parse(output: String): Set<String> {
        val packages = linkedSetOf<String>()
        var displayId = 0
        for (line in output.lineSequence()) {
            displayHeader.find(line)?.let { match ->
                displayId = match.groupValues[1].toIntOrNull() ?: 0
                return@let
            }
            if (displayId == 0) continue
            // Só consideramos linhas de tarefa/atividade do display virtual.
            val trimmed = line.trimStart()
            if (!trimmed.startsWith("* Task") && !trimmed.startsWith("* ActivityRecord") &&
                !trimmed.contains(" ActivityRecord{") && !trimmed.startsWith("mFocusedApp=")
            ) {
                continue
            }
            packagePattern.findAll(line).forEach { match ->
                val pkg = match.groupValues[1]
                if (pkg.isNotBlank() && !pkg.startsWith("android.") && pkg != "android") {
                    packages.add(pkg)
                }
            }
        }
        return packages
    }
}
