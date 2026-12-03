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
        const val BREAKING_CHANNEL_ID = "burma_news_breaking"
        const val EXTRA_ARTICLE_URL = "extra_article_url"
        private const val SUMMARY_NOTIFICATION_ID = 60301
        private const val BREAKING_NOTIFICATION_ID = 60302
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val regularChannel = NotificationChannel(
                CHANNEL_ID,
                "သတင်းအသစ် အသိပေးချက်များ",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "ဝက်ဘ်ဆိုဒ်များမှ သတင်းအသစ်တင်တိုင်း ဖုန်းတွင် အသိပေးမည်"
            }

            val breakingChannel = NotificationChannel(
                BREAKING_CHANNEL_ID,
                "အရေးကြီးနှင့် ထူးခြားသတင်းများ",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "သတင်းဌာနများစွာမှ တူညီဖော်ပြသော အရေးကြီးသတင်းများ"
            }

            manager.createNotificationChannel(regularChannel)
            manager.createNotificationChannel(breakingChannel)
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

    fun notifyNewArticles(
        newArticles: List<NewsArticle>,
        isBreakingHighlight: Boolean = false
    ) {
        if (newArticles.isEmpty() || !hasNotificationPermission()) return

        val distinctByUrl = newArticles.distinctBy { it.articleUrl }
        val groupedBySite = distinctByUrl.groupBy { it.sourceName }
        val siteNames = groupedBySite.keys.take(3).joinToString(" • ")
        val latest = distinctByUrl.first()

        val titleText = when {
            isBreakingHighlight && groupedBySite.size > 1 ->
                "⚡ အရေးကြီးသတင်း • သတင်းဌာန ${groupedBySite.size} ခု ($siteNames)"
            isBreakingHighlight ->
                "⚡ အရေးကြီးသတင်း • ${latest.sourceName}"
            groupedBySite.size == 1 ->
                "${latest.sourceName} မှ သတင်းအသစ် ${distinctByUrl.size} ပုဒ်"
            else ->
                "သတင်းအသစ် ${distinctByUrl.size} ပုဒ် • $siteNames"
        }

        val notifId = if (isBreakingHighlight) BREAKING_NOTIFICATION_ID else SUMMARY_NOTIFICATION_ID
        val channelId = if (isBreakingHighlight) BREAKING_CHANNEL_ID else CHANNEL_ID

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ARTICLE_URL, latest.articleUrl)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(titleText)
        distinctByUrl.take(5).forEach { article ->
            inboxStyle.addLine("${article.sourceName} (${article.category.burmeseLabel}): ${article.title}")
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titleText)
            .setContentText("${latest.sourceName}: ${latest.title}")
            .setStyle(inboxStyle)
            .setPriority(
                if (isBreakingHighlight) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }
}
