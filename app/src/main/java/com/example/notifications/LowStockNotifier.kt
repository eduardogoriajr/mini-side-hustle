package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.ProductEntity

class LowStockNotifier(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "low_inventory_alerts"
        private const val TEST_NOTIF_ID = 9001
    }

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.notif_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notifyIfLowStock(product: ProductEntity, alertsEnabled: Boolean) {
        if (!alertsEnabled || !product.needsRestockAlert || !hasNotificationPermission()) return
        ensureChannel()

        val title = if (product.isOutOfStock) {
            "Out of Stock: ${product.name}"
        } else {
            "Low Stock Alert: ${product.name}"
        }
        val body = if (product.isOutOfStock) {
            "You have 0 ${product.unitLabel} left. Restock soon so you don't miss sales!"
        } else {
            "Only ${product.stockQuantity} ${product.unitLabel} left (alert set at ${product.lowStockThreshold})."
        }

        postNotification(
            notificationId = (product.id.toInt() and 0x7FFF) + 1000,
            title = title,
            body = body
        )
    }

    fun sendTestNotification(businessName: String): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannel()
        postNotification(
            notificationId = TEST_NOTIF_ID,
            title = "$businessName • Low Stock Alerts Active",
            body = "You'll be notified automatically whenever any product hits its minimum stock threshold."
        )
        return true
    }

    private fun postNotification(notificationId: Int, title: String, body: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
        }
    }
}
