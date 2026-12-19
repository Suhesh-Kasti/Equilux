package com.equilux.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.edit
import com.equilux.app.MainActivity
import com.equilux.app.R
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.StepDayRepository
import com.equilux.core.domain.preferences.ThemeMode
import com.equilux.core.domain.preferences.ThemeSettingsRepository
import com.equilux.core.domain.wellness.WellnessRepository
import com.equilux.core.domain.wellness.sleepMinutes
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun wellnessRepository(): WellnessRepository

    fun stepDayRepository(): StepDayRepository

    fun profileRepository(): ProfileRepository

    fun themeSettingsRepository(): ThemeSettingsRepository
}

object WidgetUpdater {
    private const val PREFS = "equilux_widget"

    suspend fun refresh(context: Context) {
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        val today = LocalDate.now()
        val key = today.toString()
        val profile = entry.profileRepository().getProfile()
        val day = entry.stepDayRepository().getDay(key)
        val snapshot = entry.wellnessRepository().snapshot.first()
        val meals = snapshot.mealsFor(key)
        val sleep = snapshot.sleep.lastOrNull { it.localDate == key } ?: snapshot.sleep.lastOrNull()
        val sleepMins = sleep?.let { sleepMinutes(it.bedtimeMinutes, it.wakeMinutes) } ?: 0
        val steps = day?.steps ?: 0
        val goal = day?.goalAtTime?.takeIf { it > 0 } ?: profile?.stepGoal ?: 8000
        val kcal = meals.sumOf { it.kcal }
        val kcalGoal = (profile?.kcalTarget ?: 2000.0).toInt().coerceAtLeast(1)
        val settings = entry.themeSettingsRepository().settings.first()
        val dark = when (settings.themeMode) {
            ThemeMode.DARK -> {
                true
            }

            ThemeMode.SYSTEM -> {
                val nightMode = context.resources.configuration.uiMode and
                    android.content.res.Configuration.UI_MODE_NIGHT_MASK
                nightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES
            }

            else -> {
                false
            }
        }
        val accent = when (settings.themePack.name) {
            "PEACH" -> 0xFFE07A5F.toInt()
            "MINT" -> 0xFF3FA796.toInt()
            "BUTTER" -> 0xFFC9972C.toInt()
            "SKY" -> 0xFF3F7CC4.toInt()
            "ROSE" -> 0xFFC85C86.toInt()
            "MIDNIGHT" -> 0xFF6C7BFF.toInt()
            "MONO" -> 0xFF444450.toInt()
            else -> 0xFF2E9E6B.toInt()
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putString("steps", "$steps / $goal")
            putString("calories", "$kcal kcal")
            putString("water", String.format(Locale.US, "%.1f L water", snapshot.waterFor(key) / 1000f))
            putString("sleep", if (sleepMins > 0) "Sleep ${sleepMins / 60}h ${sleepMins % 60}m" else "No sleep")
            putString("workout", snapshot.activeWorkoutName?.let { "Workout: $it" } ?: "No active workout")
            putInt("stepsPct", (steps * 100 / goal.coerceAtLeast(1)).coerceIn(0, 100))
            putInt("caloriesPct", (kcal * 100 / kcalGoal).coerceIn(0, 100))
            putInt("accent", accent)
            putBoolean("dark", dark)
        }
        EquiluxWidgetProvider.updateAll(context)
    }
}

open class EquiluxWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { WidgetUpdater.refresh(context) }
            updateAll(context)
            pending.finish()
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        updateWidget(context, appWidgetId)
    }

    companion object {
        private val providerClasses = listOf(
            EquiluxWidgetSmall::class.java,
            EquiluxWidgetMedium::class.java,
            EquiluxWidgetLarge::class.java,
        )

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            providerClasses.forEach { cls ->
                val ids = manager.getAppWidgetIds(ComponentName(context, cls))
                ids.forEach { id -> updateWidget(context, id) }
            }
        }

        private fun updateWidget(
            context: Context,
            widgetId: Int,
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val options = manager.getAppWidgetOptions(widgetId)
            val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 120)
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120)
            val layout = when {
                width >= 250 && height >= 180 -> R.layout.widget_large
                width >= 220 || height >= 140 -> R.layout.widget_medium
                else -> R.layout.widget_small
            }
            val prefs = context.getSharedPreferences("equilux_widget", Context.MODE_PRIVATE)
            val accent = prefs.getInt("accent", 0xFF2E9E6B.toInt())
            val dark = prefs.getBoolean("dark", false)
            val views = RemoteViews(context.packageName, layout)
            views.setInt(
                R.id.widget_root,
                "setBackgroundResource",
                if (dark) R.drawable.widget_background_dark else R.drawable.widget_background,
            )
            val ink = if (dark) 0xFFF2F4FA.toInt() else 0xFF1B1B2F.toInt()
            val muted = if (dark) 0xFFA8AAB8.toInt() else 0xFF5A5A66.toInt()
            val subtle = if (dark) 0xFFA8AAB8.toInt() else 0xFF72727E.toInt()
            views.setTextColor(R.id.widget_title, muted)
            views.setTextColor(R.id.widget_steps, ink)
            views.setTextColor(R.id.widget_steps_label, subtle)
            views.setTextColor(R.id.widget_calories, ink)
            views.setTextViewText(R.id.widget_steps, prefs.getString("steps", "0 / 8000"))
            views.setTextViewText(R.id.widget_calories, prefs.getString("calories", "0 kcal"))
            runCatching {
                views.setColorStateList(
                    R.id.widget_steps_progress,
                    "setProgressTintList",
                    android.content.res.ColorStateList
                        .valueOf(accent),
                )
            }
            runCatching {
                views.setColorStateList(
                    R.id.widget_calories_progress,
                    "setProgressTintList",
                    android.content.res.ColorStateList
                        .valueOf(accent),
                )
            }
            runCatching { views.setInt(R.id.widget_header_icon, "setColorFilter", accent) }
            runCatching { views.setInt(R.id.widget_water_icon, "setColorFilter", accent) }
            runCatching { views.setInt(R.id.widget_sleep_icon, "setColorFilter", accent) }
            runCatching { views.setInt(R.id.widget_workout_icon, "setColorFilter", accent) }
            runCatching { views.setInt(R.id.widget_calories_icon, "setColorFilter", accent) }
            views.setProgressBar(R.id.widget_steps_progress, 100, prefs.getInt("stepsPct", 0), false)
            runCatching {
                views.setProgressBar(
                    R.id.widget_calories_progress,
                    100,
                    prefs.getInt("caloriesPct", 0),
                    false,
                )
            }
            runCatching {
                if (layout != R.layout.widget_small) {
                    views.setTextColor(R.id.widget_calories_label, subtle)
                    views.setTextViewText(R.id.widget_water, prefs.getString("water", "0.0 L water"))
                    views.setTextViewText(R.id.widget_sleep, prefs.getString("sleep", "No sleep"))
                    views.setTextColor(R.id.widget_water, ink)
                    views.setTextColor(R.id.widget_sleep, ink)
                }
                if (layout == R.layout.widget_large) {
                    views.setTextViewText(R.id.widget_workout, prefs.getString("workout", "No active workout"))
                    views.setTextColor(R.id.widget_workout, ink)
                }
                if (dark && layout != R.layout.widget_small) {
                    views.setInt(R.id.widget_inner_1, "setBackgroundResource", R.drawable.widget_inner_dark)
                    views.setInt(R.id.widget_inner_2, "setBackgroundResource", R.drawable.widget_inner_dark)
                    if (layout == R.layout.widget_large) {
                        views.setInt(R.id.widget_inner_3, "setBackgroundResource", R.drawable.widget_inner_dark)
                    }
                }
                views.setColorStateList(
                    R.id.widget_steps_progress,
                    "setProgressBackgroundTintList",
                    android.content.res.ColorStateList
                        .valueOf(if (dark) 0x33FFFFFF else 0x1F1B1B2F),
                )
                views.setColorStateList(
                    R.id.widget_calories_progress,
                    "setProgressBackgroundTintList",
                    android.content.res.ColorStateList
                        .valueOf(if (dark) 0x33FFFFFF else 0x1F1B1B2F),
                )
            }
            val open = Intent(context, MainActivity::class.java)
            val pending = android.app.PendingIntent.getActivity(
                context,
                20,
                open,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_title, pending)
            manager.updateAppWidget(widgetId, views)
        }
    }
}

class EquiluxWidgetSmall : EquiluxWidgetProvider()

class EquiluxWidgetMedium : EquiluxWidgetProvider()

class EquiluxWidgetLarge : EquiluxWidgetProvider()
