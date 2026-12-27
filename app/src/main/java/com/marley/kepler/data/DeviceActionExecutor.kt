package com.marley.kepler.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.marley.kepler.R

class DeviceActionExecutor(private val context: Context) {

    fun execute(action: String, value: String, title: String): Pair<Boolean, String> {
        return when (action.lowercase()) {
            "open_url" -> openUrl(value)
            "clipboard" -> copyClipboard(value)
            "notify" -> showNotification(title.ifBlank { "Kepler Desktop" }, value)
            else -> false to "Ação desconhecida no aparelho: $action"
        }
    }

    private fun openUrl(rawUrl: String): Pair<Boolean, String> {
        val clean = rawUrl.trim()
        if (!clean.startsWith("https://") && !clean.startsWith("http://")) {
            return false to "URL inválida bloqueada: $clean"
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true to "Aberto no celular: $clean"
        }.getOrElse { false to "Falha ao abrir link: ${it.message}" }
    }

    private fun copyClipboard(text: String): Pair<Boolean, String> {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false to "Área de transferência indisponível"
        cb.setPrimaryClip(ClipData.newPlainText("Kepler", text))
        return true to "Texto copiado para o celular (${text.take(40)})"
    }

    private fun showNotification(title: String, body: String): Pair<Boolean, String> {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false to "Serviço de notificações indisponível"
        val channelId = "kepler_remote"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(channelId, "Kepler Remoto", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_kepler_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        nm.notify((System.currentTimeMillis() % 100_000).toInt(), notif)
        return true to "Notificação exibida no celular"
    }
}
