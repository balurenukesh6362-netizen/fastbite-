package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.LoginMethod
import java.net.URLEncoder

object FastBiteNotifier {
    private const val CHANNEL_ID = "fastbite_orders_channel"
    private const val CHANNEL_NAME = "FastBite Order Alerts"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notifications when FastBite canteen orders are placed or ready for pickup."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun showLocalNotification(context: Context, id: Int, title: String, message: String) {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        try {
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (e: SecurityException) {
            Log.w("FastBiteNotifier", "Notification permission unavailable: ${e.message}")
        }
    }

    fun playStaffOrderChime(isMuted: Boolean) {
        if (isMuted) return
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
        } catch (e: Exception) {
            Log.w("FastBiteNotifier", "Unable to play staff audio chime: ${e.message}")
        }
    }

    fun launchExternalAlert(
        context: Context,
        loginMethod: LoginMethod,
        contact: String,
        orderNumber: String,
        tokenCode: String,
        customerName: String
    ): Boolean {
        val message = "Hi $customerName, your FastBite order $orderNumber (Token: $tokenCode) is READY for pickup at the canteen counter!"
        return try {
            val intent = when (loginMethod) {
                LoginMethod.PHONE -> {
                    val digits = contact.filter { it.isDigit() }
                    val encoded = URLEncoder.encode(message, "UTF-8")
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=$encoded"))
                }
                LoginMethod.GOOGLE -> {
                    Intent(Intent.ACTION_SENDTO).apply {
                        data = Uri.parse("mailto:")
                        putExtra(Intent.EXTRA_EMAIL, arrayOf(contact))
                        putExtra(Intent.EXTRA_SUBJECT, "FastBite Order $orderNumber Ready for Pickup")
                        putExtra(Intent.EXTRA_TEXT, message)
                    }
                }
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w("FastBiteNotifier", "External alert intent unavailable: ${e.message}")
            false
        }
    }
}
