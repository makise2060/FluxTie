package com.huanchengfly.tieba.post.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.huanchengfly.tieba.post.MainActivityV2
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.BlockRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HotWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        HotWidgetContent.render(context, appWidgetManager, appWidgetIds, BlockManager.rules.value)
    }
}

internal object HotWidgetContent {
    private const val SNAPSHOT = "public_rank_v1"

    suspend fun capture(context: Context, topics: List<HotWidgetEntry>?, threads: List<HotWidgetEntry>?) {
        if (topics == null && threads == null) return
        withContext(Dispatchers.IO) {
            val preferences = preferences(context)
            val before = HotWidgetSnapshot.decode(preferences.getString(SNAPSHOT, null))
            val after = before.replacing(topics, threads)
            if (before != after) preferences.edit().putString(SNAPSHOT, after.encode()).apply()
        }
        refresh(context, BlockManager.rules.value)
    }

    fun refresh(context: Context, rules: BlockRules?) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, HotWidgetProvider::class.java))
        if (ids.isNotEmpty()) render(context, manager, ids, rules)
    }

    fun render(context: Context, manager: AppWidgetManager, ids: IntArray, rules: BlockRules?) {
        if (ids.isEmpty()) return
        val snapshot = HotWidgetSnapshot.decode(preferences(context).getString(SNAPSHOT, null)).filtered(rules)
        val openApp = appIntent(context, null)
        val views = RemoteViews(context.packageName, R.layout.widget_hot)
        views.setOnClickPendingIntent(R.id.hot_widget_title, openApp)
        views.removeAllViews(R.id.hot_widget_entries)

        fun append(label: Int, items: List<HotWidgetEntry>, topic: Boolean) {
            if (items.isEmpty()) return
            views.addView(R.id.hot_widget_entries, row(context, context.getString(label), emphasized = true, intent = openApp))
            items.forEach { entry ->
                val link = if (topic) Uri.Builder().scheme("tblite").authority("widget-topic").appendPath(entry.id.toString())
                    .appendQueryParameter("title", entry.title).build()
                else Uri.parse("tblite://thread/${entry.id}")
                val caption = context.getString(R.string.hot_widget_ranked_title, entry.rank, entry.title)
                views.addView(R.id.hot_widget_entries, row(context, caption, emphasized = false, intent = appIntent(context, link)))
            }
        }

        append(R.string.hot_topic_rank, snapshot.topics, topic = true)
        append(R.string.hot_rank_threads, snapshot.threads, topic = false)
        if (snapshot.topics.isEmpty() && snapshot.threads.isEmpty()) {
            views.addView(R.id.hot_widget_entries, row(context, context.getString(R.string.hot_widget_empty), emphasized = false, intent = openApp))
        }
        manager.updateAppWidget(ids, views)
    }

    private fun preferences(context: Context) = context.getSharedPreferences("hot_widget", Context.MODE_PRIVATE)

    private fun appIntent(context: Context, uri: Uri?): PendingIntent {
        val intent = Intent(context, MainActivityV2::class.java)
            .setAction(if (uri == null) Intent.ACTION_MAIN else Intent.ACTION_VIEW)
            .setData(uri)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun row(context: Context, text: String, emphasized: Boolean, intent: PendingIntent): RemoteViews {
        return RemoteViews(context.packageName, if (emphasized) R.layout.widget_hot_section else R.layout.widget_hot_row).apply {
            setTextViewText(R.id.hot_widget_row, text)
            setOnClickPendingIntent(R.id.hot_widget_row, intent)
        }
    }
}
