package dev.midnit.centa.xposed

import android.content.Context
import android.os.Handler
import android.os.Looper
import de.robv.android.xposed.XposedBridge
import java.io.File

object CrashGuard {
    private const val GUARD_FILE = "centa_crash_guard.state"
    private const val MAX_ALLOWED_CRASHES = 2
    private const val STABILITY_WINDOW_MS = 12_000L

    @Volatile
    var safeModeTripped: Boolean = false
        private set

    @Volatile
    var crashCount: Int = 0
        private set

    private var guardFile: File? = null

    fun evaluateAndArm(context: Context): Boolean {
        val deContext = context.createDeviceProtectedStorageContext()
        val file = File(deContext.filesDir, GUARD_FILE)
        guardFile = file

        val previousCrashes = try {
            if (file.exists()) file.readText().trim().toIntOrNull() ?: 0 else 0
        } catch (_: Throwable) {
            0
        }

        crashCount = previousCrashes
        if (previousCrashes >= MAX_ALLOWED_CRASHES) {
            safeModeTripped = true
            XposedBridge.log("[Centa][CrashGuard] SAFE MODE TRIPPED after $previousCrashes crashes. Keeping stock panel.")
            return false
        }

        writeCount(previousCrashes + 1)
        installExceptionHook()

        Handler(Looper.getMainLooper()).postDelayed({
            writeCount(0)
            crashCount = 0
            XposedBridge.log("[Centa][CrashGuard] SystemUI stable for 12s; crash counter reset.")
        }, STABILITY_WINDOW_MS)

        return true
    }

    fun resetManually() {
        safeModeTripped = false
        crashCount = 0
        writeCount(0)
    }

    private fun writeCount(count: Int) {
        try {
            guardFile?.parentFile?.mkdirs()
            guardFile?.writeText(count.toString())
        } catch (t: Throwable) {
            XposedBridge.log("[Centa][CrashGuard] Failed writing guard state: ${t.message}")
        }
    }

    private fun installExceptionHook() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val stack = throwable.stackTraceToString()
            if (stack.contains("dev.midnit.centa")) {
                writeCount(MAX_ALLOWED_CRASHES)
                XposedBridge.log("[Centa][CrashGuard] Caught Centa exception; tripping Safe Mode immediately.")
                XposedBridge.log(throwable)
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}