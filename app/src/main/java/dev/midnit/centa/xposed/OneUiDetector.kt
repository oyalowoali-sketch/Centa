package dev.midnit.centa.xposed

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build

data class OneUiBuildInfo(
    val oneUiCode: Int,
    val oneUiDisplayName: String,
    val androidVersion: String,
    val systemUiVersion: String,
    val deviceModel: String
)

object OneUiDetector {
    @SuppressLint("PrivateApi")
    fun detect(context: Context): OneUiBuildInfo {
        val propCode = getSystemProperty("ro.build.version.oneui")?.toIntOrNull()
        val sepCode = try {
            val field = Build.VERSION::class.java.getDeclaredField("SEM_PLATFORM_INT")
            field.getInt(null)
        } catch (_: Throwable) {
            0
        }

        val resolvedCode = when {
            propCode != null && propCode > 0 -> propCode
            sepCode >= 170000 -> (sepCode - 90000)
            else -> 0
        }

        val displayName = when {
            resolvedCode >= 90000 -> "One UI ${resolvedCode / 10000}.${(resolvedCode % 10000) / 100}"
            resolvedCode >= 80000 -> "One UI ${resolvedCode / 10000}.${(resolvedCode % 10000) / 100}"
            resolvedCode > 0 -> "One UI ${resolvedCode / 10000}.${(resolvedCode % 10000) / 100}"
            else -> "One UI (Unknown SEP=$sepCode)"
        }

        val sysUiVer = try {
            val pInfo = context.packageManager.getPackageInfo("com.android.systemui", 0)
            "${pInfo.versionName} (${pInfo.longVersionCode})"
        } catch (_: Throwable) {
            "Unknown"
        }

        return OneUiBuildInfo(
            oneUiCode = resolvedCode,
            oneUiDisplayName = displayName,
            androidVersion = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            systemUiVersion = sysUiVer,
            deviceModel = Build.MODEL
        )
    }

    @SuppressLint("PrivateApi")
    private fun getSystemProperty(key: String): String? = try {
        val spClass = Class.forName("android.os.SystemProperties")
        val getMethod = spClass.getMethod("get", String::class.java, String::class.java)
        (getMethod.invoke(null, key, "") as? String)?.takeIf { it.isNotBlank() }
    } catch (_: Throwable) {
        null
    }
}