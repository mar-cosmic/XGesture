package com.slideindex.app.util

import android.util.Log
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Mostra/oculta a barra de navegação de 3 botões via overlay da SystemUI + Shizuku/root.
 *
 * Neste ROM (Halcyon / Android 17) `policy_control` não remove a barra; o overlay
 * `com.android.internal.systemui.navbar.threebutton` é quem a desenha. Desativá-lo esconde
 * os 3 botões e reativá-lo os traz de volta na hora.
 *
 * Toques rápidos e repetidos no interruptor são agrupados (debounce) para aplicar apenas o
 * estado final: cada mudança de overlay gera uma mudança de configuração no sistema, e várias
 * seguidas fazem o launcher recarregar os widgets repetidamente (e cair se algum widget tiver
 * ícone inválido).
 */
object NavBarVisibilityController {
    private const val TAG = "NavBarVisibility"

    private const val THREE_BUTTON_OVERLAY = "com.android.internal.systemui.navbar.threebutton"

    /** Tempo de silêncio antes de aplicar o estado desejado. */
    private const val DEBOUNCE_MS = 450L

    private val scheduler = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "NavBarVisibility").apply { isDaemon = true }
    }

    private val lock = Any()
    private var pendingTask: ScheduledFuture<*>? = null
    private var lastApplied: Boolean? = null

    /**
     * Agenda a aplicação de [visible]. Retorna `true` se há acesso privilegiado e a
     * solicitação foi aceita; a aplicação real ocorre em segundo plano, com debounce.
     */
    fun apply(visible: Boolean): Boolean {
        if (!TaskManagerUtil.hasPrivilegedAccess()) return false
        synchronized(lock) {
            pendingTask?.cancel(false)
            pendingTask = scheduler.schedule(
                {
                    applyNow(visible)
                },
                DEBOUNCE_MS,
                TimeUnit.MILLISECONDS,
            )
        }
        return true
    }

    private fun applyNow(visible: Boolean) {
        synchronized(lock) {
            pendingTask = null
            if (lastApplied == visible) return
        }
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
        if (ok) {
            synchronized(lock) {
                lastApplied = visible
            }
        }
    }
}
