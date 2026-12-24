package dev.midnit.centa.xposed

import de.robv.android.xposed.XposedHelpers

class HookVerifier(private val classLoader: ClassLoader) {
    private val logs = mutableListOf<String>()

    val notes: List<String> get() = logs.toList()

    fun findFirstMatchingClass(candidates: List<String>, label: String): Class<*>? {
        for (name in candidates) {
            val cls = XposedHelpers.findClassIfExists(name, classLoader)
            if (cls != null) {
                logs.add("MATCH [$label]: $name")
                return cls
            }
        }
        logs.add("MISS [$label]: none of ${candidates.joinToString()}")
        return null
    }

    fun hasMethod(clazz: Class<*>, methodName: String, vararg paramTypes: Class<*>): Boolean {
        val found = try {
            clazz.getDeclaredMethod(methodName, *paramTypes)
            true
        } catch (_: NoSuchMethodException) {
            clazz.methods.any { it.name == methodName }
        }
        logs.add(if (found) "METHOD OK: ${clazz.simpleName}.$methodName" else "METHOD MISS: ${clazz.simpleName}.$methodName")
        return found
    }

    fun record(message: String) {
        logs.add(message)
    }
}