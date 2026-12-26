package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

enum class DeviceTier(val label: String) {
    LOW("Düşük Sistem"),
    MEDIUM("Orta Sistem"),
    HIGH("Yüksek Sistem")
}

data class DevicePerformanceProfile(
    val tier: DeviceTier,
    val totalRamGb: Float,
    val cpuCores: Int,
    val isLowRamFlag: Boolean,
    val sdkInt: Int
) {
    val recommendsLowSpec: Boolean
        get() = tier == DeviceTier.LOW

    val summaryText: String
        get() = String.format(
            Locale.US,
            "RAM: %.1f GB • %d çekirdek • %s",
            totalRamGb,
            cpuCores,
            tier.label
        )
}

object DevicePerformanceDetector {
    fun detect(context: Context): DevicePerformanceProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { am?.getMemoryInfo(memInfo) }
        val totalRamBytes = memInfo.totalMem.coerceAtLeast(0L)
        val totalRamGb = totalRamBytes / (1024f * 1024f * 1024f)
        val isLowRam = runCatching { am?.isLowRamDevice == true }.getOrDefault(false)
        val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val sdk = Build.VERSION.SDK_INT

        val tier = when {
            isLowRam || (totalRamGb > 0f && totalRamGb <= 4.2f) || cpuCores <= 4 || sdk < Build.VERSION_CODES.P ->
                DeviceTier.LOW
            totalRamGb <= 6.5f || cpuCores <= 6 ->
                DeviceTier.MEDIUM
            else ->
                DeviceTier.HIGH
        }

        return DevicePerformanceProfile(
            tier = tier,
            totalRamGb = if (totalRamGb > 0f) totalRamGb else 4.0f,
            cpuCores = cpuCores,
            isLowRamFlag = isLowRam,
            sdkInt = sdk
        )
    }
}

fun resolveEffectiveLowSpec(
    autoPerformanceMode: Boolean,
    lowSpecOverride: Boolean,
    profile: DevicePerformanceProfile
): Boolean = if (autoPerformanceMode) profile.recommendsLowSpec else lowSpecOverride

/**
 * Exposes whether Low-Spec / Battery-Saver optimizations are currently active
 * across composables without triggering extra recompositions or heavy state drilling.
 */
val LocalWatchNestLowSpec = staticCompositionLocalOf { false }
