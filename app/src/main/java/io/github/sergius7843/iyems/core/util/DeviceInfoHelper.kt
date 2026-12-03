package io.github.sergius7843.iyems.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import io.github.sergius7843.iyems.BuildConfig
import io.github.sergius7843.iyems.core.config.AppLinks
import java.util.Locale

object DeviceInfoHelper {

    fun getAppVersion(): String = BuildConfig.VERSION_NAME

    fun getAndroidVersion(): String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

    fun getDeviceModel(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return if (model.lowercase(Locale.US).startsWith(manufacturer.lowercase(Locale.US))) {
            model
        } else {
            "${manufacturer.replaceFirstChar { it.uppercase(Locale.US) }} $model".trim()
        }
    }

    /**
     * Detects whether the app is exempt from Doze/App Standby battery optimizations.
     * Requires zero special manifest permissions.
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return runCatching {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        }.getOrDefault(false)
    }

    /**
     * Opens system battery optimization settings with safe fallback to App Details on OEM ROMs.
     */
    fun createBatteryOptimizationSettingsIntent(context: Context): Intent {
        val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (batteryIntent.resolveActivity(context.packageManager) != null) {
            batteryIntent
        } else {
            PermissionHelper.createAppSettingsIntent(context)
        }
    }

    /**
     * Builds GitHub bug_report.yml issue URL pre-filled with non-personal technical info.
     */
    fun buildBugReportUrl(): String {
        return Uri.parse(AppLinks.GITHUB_ISSUES_URL)
            .buildUpon()
            .appendQueryParameter("template", "bug_report.yml")
            .appendQueryParameter("app_version", getAppVersion())
            .appendQueryParameter("android_version", getAndroidVersion())
            .appendQueryParameter("device", getDeviceModel())
            .build()
            .toString()
    }

    fun buildFeatureRequestUrl(): String {
        return Uri.parse(AppLinks.GITHUB_ISSUES_URL)
            .buildUpon()
            .appendQueryParameter("template", "feature_request.yml")
            .build()
            .toString()
    }

    fun buildDiagnosticFooter(): String {
        return buildString {
            appendLine()
            appendLine("---")
            appendLine("App: iYems v${getAppVersion()}")
            appendLine("OS: ${getAndroidVersion()}")
            appendLine("Device: ${getDeviceModel()}")
        }
    }

    fun createSupportEmailIntent(subject: String): Intent? {
        if (!AppLinks.hasContactEmail) return null
        return Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${AppLinks.CONTACT_EMAIL}")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, buildDiagnosticFooter())
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openExternalUrl(context: Context, url: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
