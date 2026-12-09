package com.example.widget

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.CityPreferencesDataStore
import com.example.data.local.LocationHelper
import com.example.data.remote.NetworkModule
import com.example.data.repository.WeatherRepository
import com.example.domain.ClothingAdvisor
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class WeatherWidgetSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = CityPreferencesDataStore(applicationContext)
        val repository = WeatherRepository(
            forecastApi = NetworkModule.forecastApi,
            geocodingApi = NetworkModule.geocodingApi,
            rainViewerApi = NetworkModule.rainViewerApi,
            cityPreferences = prefs
        )

        var targetCity = prefs.selectedCityFlow.first()
        if (targetCity.isCurrentLocation) {
            val hasPermission = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                LocationHelper(applicationContext).getCurrentCityLocation().getOrNull()?.let { freshCity ->
                    targetCity = freshCity
                    prefs.selectCity(freshCity)
                }
            }
        }

        val bundle = repository.fetchWeather(targetCity).getOrElse {
            return if (runAttemptCount < 2) Result.retry() else Result.failure()
        }

        val style = prefs.outfitStyleFlow.first()
        val sensitivity = prefs.thermalSensitivityFlow.first()
        val gender = prefs.outfitGenderFlow.first()
        val snapshot = ClothingAdvisor.buildWidgetSnapshot(bundle, style, sensitivity, gender)
            ?: return Result.success()

        prefs.saveWidgetSnapshot(snapshot)
        AshitaTenkiWidget().updateAll(applicationContext)
        return Result.success()
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "ashita_tenki_widget_periodic_sync"
        private const val ONE_TIME_WORK_NAME = "ashita_tenki_widget_immediate_sync"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<WeatherWidgetSyncWorker>(
                3, TimeUnit.HOURS
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun triggerImmediateSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<WeatherWidgetSyncWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                ONE_TIME_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
