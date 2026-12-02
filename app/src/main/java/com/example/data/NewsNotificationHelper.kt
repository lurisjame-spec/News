package com.example.data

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
import com.example.model.NewsArticle

class NewsNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "burma_news_updates"
        const val EXTRA_ARTICLE_URL = "extra_article_url"
        private const val SUMMARY_NOTIFICATION_ID = 60301
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "သတင်းအသစ် အသိပေးချက်များ",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "ဝက်ဘ်ဆိုဒ်များမှ သတင်းအသစ်တင်တိုင်း ဖုန်းတွင် အသိပေးမည်"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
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

    fun notifyNewArticles(newArticles: List<NewsArticle>) {
        if (newArticles.isEmpty() || !hasNotificationPermission()) return

        val groupedBySite = newArticles.groupBy { it.sourceName }
        val siteNames = groupedBySite.keys.joinToString(" • ")
        val latest = newArticles.first()

        val titleText = if (groupedBySite.size == 1) {
            "${latest.sourceName} မှ သတင်းအသစ် ${newArticles.size} ပုဒ်"
        } else {
            "သတင်းအသစ် ${newArticles.size} ပုဒ် • $siteNames"
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ARTICLE_URL, latest.articleUrl)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            SUMMARY_NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(titleText)
        newArticles.take(5).forEach { article ->
            inboxStyle.addLine("${article.sourceName}: ${article.title}")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titleText)
            .setContentText("${latest.sourceName}: ${latest.title}")
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(SUMMARY_NOTIFICATION_ID, notification)
        }
    }
}
