package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.data.local.CityPreferencesDataStore
import com.example.model.WeatherCategory
import com.example.model.WidgetWeatherSnapshot

class AshitaTenkiWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = CityPreferencesDataStore(context)
        val snapshot = prefs.getWidgetSnapshotOnce()

        provideContent {
            GlanceTheme {
                WidgetContent(context = context, snapshot = snapshot)
            }
        }
    }

    @Composable
    private fun WidgetContent(context: Context, snapshot: WidgetWeatherSnapshot?) {
        val openAppIntentAction = actionStartActivity(
            Intent(context, MainActivity::class.java).apply {
                putExtra(PARAM_OPEN_TOMORROW.name, true)
            }
        )

        val (bgColor, titleColor, subColor, pillBg) = when (snapshot?.weatherCategoryName) {
            WeatherCategory.RAIN.name,
            WeatherCategory.HEAVY_RAIN.name,
            WeatherCategory.THUNDER.name -> QuadColor(
                Color(0xFFE0F2FE),
                Color(0xFF0C4A6E),
                Color(0xFF0369A1),
                Color(0xFFFFFFFF)
            )
            WeatherCategory.CLOUDY.name,
            WeatherCategory.FOG.name -> QuadColor(
                Color(0xFFF1F5F9),
                Color(0xFF0F172A),
                Color(0xFF475569),
                Color(0xFFFFFFFF)
            )
            else -> QuadColor(
                Color(0xFFE0F2FE),
                Color(0xFF0F172A),
                Color(0xFF0369A1),
                Color(0xFFFFFFFF)
            )
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .cornerRadius(24.dp)
                .background(ColorProvider(bgColor))
                .clickable(openAppIntentAction)
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (snapshot == null) {
                Text(
                    text = "☀️ 何着る天気",
                    style = TextStyle(
                        color = ColorProvider(titleColor),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "タップして明日の天気と服装を読み込む",
                    style = TextStyle(
                        color = ColorProvider(subColor),
                        fontSize = 13.sp
                    )
                )
            } else {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val cityPrefix = if (snapshot.isCurrentLocation) "📍 " else ""
                    Text(
                        text = "$cityPrefix${snapshot.cityName}",
                        style = TextStyle(
                            color = ColorProvider(titleColor),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Text(
                        text = snapshot.tomorrowDateLabel,
                        style = TextStyle(
                            color = ColorProvider(subColor),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .cornerRadius(12.dp)
                            .background(ColorProvider(Color(0xFFFFFFFF)))
                            .clickable(actionRunCallback<RefreshWeatherWidgetAction>())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "更新",
                            style = TextStyle(
                                color = ColorProvider(Color(0xFF0284C7)),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(6.dp))

                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${weatherEmoji(snapshot.weatherCategoryName)} ${snapshot.weatherLabel}",
                        style = TextStyle(
                            color = ColorProvider(titleColor),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = "${snapshot.tempMax}° / ${snapshot.tempMin}°",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFFD97706)),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Text(
                        text = "☔ ${snapshot.precipProbMax}%",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF0284C7)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.height(6.dp))

                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .cornerRadius(10.dp)
                            .background(ColorProvider(Color(0xFFFEF3C7)))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = snapshot.comparisonSummary,
                            style = TextStyle(
                                color = ColorProvider(Color(0xFF92400E)),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(
                        text = snapshot.updatedTimeLabel,
                        style = TextStyle(
                            color = ColorProvider(subColor),
                            fontSize = 10.sp
                        ),
                        maxLines = 1
                    )
                }

                Spacer(modifier = GlanceModifier.height(6.dp))

                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(12.dp)
                        .background(ColorProvider(pillBg))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "🧥 ${snapshot.outerwearLabel}（${snapshot.styleLabel}）",
                        style = TextStyle(
                            color = ColorProvider(titleColor),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }

    private data class QuadColor(
        val bg: Color,
        val title: Color,
        val sub: Color,
        val pill: Color
    )

    private fun weatherEmoji(categoryName: String): String = when (categoryName) {
        WeatherCategory.CLEAR.name -> "☀️"
        WeatherCategory.PARTLY_CLOUDY.name -> "⛅"
        WeatherCategory.CLOUDY.name -> "☁️"
        WeatherCategory.FOG.name -> "🌫️"
        WeatherCategory.RAIN.name, WeatherCategory.HEAVY_RAIN.name -> "🌧️"
        WeatherCategory.SNOW.name -> "❄️"
        WeatherCategory.THUNDER.name -> "⛈️"
        else -> "🌤️"
    }

    companion object {
        val PARAM_OPEN_TOMORROW = ActionParameters.Key<Boolean>("open_tomorrow")
    }
}

class RefreshWeatherWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WeatherWidgetSyncWorker.triggerImmediateSync(context)
    }
}
