package com.arkai.aria.health

import android.content.Context
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.arkai.aria.data.db.dao.HealthDao
import com.arkai.aria.data.db.entities.HealthCacheEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Health Connect Client — reads health data from Google Health Connect API.
 *
 * Supported metrics:
 * - Steps (StepsRecord)
 * - Sleep (SleepSessionRecord — total duration + deep/light/REM)
 * - Heart Rate (HeartRateRecord — min/max/avg BPM)
 * - Exercise (ExerciseSessionRecord — type + duration)
 * - Hydration (HydrationRecord — ml)
 *
 * Data is read from Health Connect, cached to Room, and served to the agent.
 * Health Connect must be installed (SDK 28+ via Play Store, built-in SDK 34+).
 */
@Singleton
class HealthConnectManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val healthDao: HealthDao,
) {
    companion object {
        private const val TAG = "HealthConnect"
        private val DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE
    }

    private val client: HealthConnectClient? by lazy {
        try {
            if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
                HealthConnectClient.getOrCreate(context)
            } else {
                Log.w(TAG, "Health Connect SDK not available")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create Health Connect client", e)
            null
        }
    }

    /** Check if Health Connect is available on this device. */
    fun isAvailable(): Boolean = client != null

    // ═══════════════════════════════════════════════════════════
    // READ METHODS
    // ═══════════════════════════════════════════════════════════

    /** Read steps for a date range. */
    suspend fun getSteps(startDate: LocalDate, endDate: LocalDate = startDate): List<HealthCacheEntity> {
        val hc = client ?: return getCachedMetrics("steps", startDate, endDate)

        return try {
            val response = hc.readRecords(
                ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(
                        startDate.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                        endDate.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant(),
                    ),
                )
            )

            val dailySteps = response.records
                .groupBy { it.startTime.atZone(ZoneId.systemDefault()).toLocalDate() }
                .map { (date, records) ->
                    val totalSteps = records.sumOf { it.count }
                    HealthCacheEntity(
                        date = date.format(DATE_FMT),
                        metricType = "steps",
                        value = totalSteps.toDouble(),
                        unit = "count",
                        sourceApp = records.firstOrNull()?.metadata?.dataOrigin?.packageName,
                    )
                }

            // Cache to Room
            healthDao.insertMetrics(dailySteps)
            dailySteps
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read steps", e)
            getCachedMetrics("steps", startDate, endDate)
        }
    }

    /** Read sleep sessions for a date range. */
    suspend fun getSleep(startDate: LocalDate, endDate: LocalDate = startDate): List<HealthCacheEntity> {
        val hc = client ?: return getCachedMetrics("sleep", startDate, endDate)

        return try {
            val response = hc.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(
                        startDate.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                        endDate.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant(),
                    ),
                )
            )

            val sleepData = response.records.map { session ->
                val durationHours = ChronoUnit.MINUTES.between(session.startTime, session.endTime) / 60.0
                val date = session.startTime.atZone(ZoneId.systemDefault()).toLocalDate()

                // Build details JSON with stage breakdown
                val stagesJson = session.stages.joinToString(",") { stage ->
                    val stageDuration = ChronoUnit.MINUTES.between(stage.startTime, stage.endTime)
                    val stageType = when (stage.stage) {
                        SleepSessionRecord.STAGE_TYPE_DEEP -> "deep"
                        SleepSessionRecord.STAGE_TYPE_LIGHT -> "light"
                        SleepSessionRecord.STAGE_TYPE_REM -> "rem"
                        SleepSessionRecord.STAGE_TYPE_AWAKE -> "awake"
                        else -> "unknown"
                    }
                    """{"type":"$stageType","minutes":$stageDuration}"""
                }

                HealthCacheEntity(
                    date = date.format(DATE_FMT),
                    metricType = "sleep",
                    value = durationHours,
                    unit = "hours",
                    sourceApp = session.metadata.dataOrigin.packageName,
                    detailsJson = """{"stages":[$stagesJson]}""",
                )
            }

            healthDao.insertMetrics(sleepData)
            sleepData
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read sleep", e)
            getCachedMetrics("sleep", startDate, endDate)
        }
    }

    /** Read heart rate for a date range. */
    suspend fun getHeartRate(startDate: LocalDate, endDate: LocalDate = startDate): List<HealthCacheEntity> {
        val hc = client ?: return getCachedMetrics("heart_rate", startDate, endDate)

        return try {
            val response = hc.readRecords(
                ReadRecordsRequest(
                    recordType = HeartRateRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(
                        startDate.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                        endDate.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant(),
                    ),
                )
            )

            val dailyHr = response.records
                .groupBy { it.startTime.atZone(ZoneId.systemDefault()).toLocalDate() }
                .map { (date, records) ->
                    val allSamples = records.flatMap { it.samples }
                    val avgBpm = if (allSamples.isNotEmpty()) {
                        allSamples.map { it.beatsPerMinute }.average()
                    } else 0.0

                    val minBpm = allSamples.minOfOrNull { it.beatsPerMinute } ?: 0
                    val maxBpm = allSamples.maxOfOrNull { it.beatsPerMinute } ?: 0

                    HealthCacheEntity(
                        date = date.format(DATE_FMT),
                        metricType = "heart_rate",
                        value = avgBpm,
                        unit = "bpm",
                        detailsJson = """{"min":$minBpm,"max":$maxBpm,"samples":${allSamples.size}}""",
                    )
                }

            healthDao.insertMetrics(dailyHr)
            dailyHr
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read heart rate", e)
            getCachedMetrics("heart_rate", startDate, endDate)
        }
    }

    // ═══════════════════════════════════════════════════════════
    // AGGREGATE SUMMARY
    // ═══════════════════════════════════════════════════════════

    /**
     * Build a human-readable health summary for the agent.
     */
    suspend fun getSummary(period: String): String {
        val today = LocalDate.now()
        val (startDate, endDate) = when (period) {
            "today" -> today to today
            "week" -> today.minusDays(7) to today
            "month" -> today.minusDays(30) to today
            else -> today to today
        }

        val steps = getSteps(startDate, endDate)
        val sleep = getSleep(startDate, endDate)
        val heartRate = getHeartRate(startDate, endDate)

        return buildString {
            appendLine("Health Summary ($period):")
            appendLine("─────────────────────")

            // Steps
            if (steps.isNotEmpty()) {
                val totalSteps = steps.sumOf { it.value.toLong() }
                val avgSteps = totalSteps / steps.size
                appendLine("🚶 Steps: ${totalSteps.formatNumber()} total (${avgSteps.formatNumber()} avg/day)")
            } else {
                appendLine("🚶 Steps: No data available")
            }

            // Sleep
            if (sleep.isNotEmpty()) {
                val avgSleep = sleep.map { it.value }.average()
                val hours = avgSleep.toInt()
                val mins = ((avgSleep - hours) * 60).toInt()
                appendLine("😴 Sleep: ${hours}h ${mins}m avg/night")
            } else {
                appendLine("😴 Sleep: No data available")
            }

            // Heart Rate
            if (heartRate.isNotEmpty()) {
                val avgHr = heartRate.map { it.value }.average().toInt()
                appendLine("❤️ Heart Rate: $avgHr bpm avg")
            } else {
                appendLine("❤️ Heart Rate: No data available")
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // CACHE FALLBACK
    // ═══════════════════════════════════════════════════════════

    private suspend fun getCachedMetrics(
        type: String, startDate: LocalDate, endDate: LocalDate
    ): List<HealthCacheEntity> {
        return healthDao.getRange(
            startDate.format(DATE_FMT),
            endDate.format(DATE_FMT),
            type,
        )
    }

    private fun Long.formatNumber(): String {
        return String.format("%,d", this)
    }

    // ═══════════════════════════════════════════════════════════
    // SNAPSHOT API (for Insights HealthTab)
    // ═══════════════════════════════════════════════════════════

    /** Lightweight snapshot of today's health metrics for the Insights screen */
    data class HealthSnapshot(
        val steps: Long = 0,
        val sleepHours: Float = 0f,
        val heartRateAvg: Int = 0,
        val isLoading: Boolean = false,
    )

    suspend fun getTodaySnapshot(): HealthSnapshot {
        val today = LocalDate.now()
        return try {
            val stepsData = getSteps(today)
            val sleepData = getSleep(today)
            val hrData = getHeartRate(today)

            HealthSnapshot(
                steps = stepsData.sumOf { it.value.toLong() },
                sleepHours = sleepData.map { it.value }.average().toFloat().takeIf { !it.isNaN() } ?: 0f,
                heartRateAvg = hrData.map { it.value }.average().toInt().takeIf { hrData.isNotEmpty() } ?: 0,
                isLoading = false,
            )
        } catch (e: Exception) {
            Log.w(TAG, "getTodaySnapshot failed", e)
            HealthSnapshot(isLoading = false)
        }
    }
}
