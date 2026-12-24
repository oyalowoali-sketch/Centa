package de.robv.android.xposed

import java.lang.reflect.Member

interface IXposedMod

interface IXposedHookLoadPackage : IXposedMod {
    @Throws(Throwable::class)
    fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam)
}

object XC_LoadPackage {
    class LoadPackageParam {
        @JvmField var packageName: String = ""
        @JvmField var processName: String = ""
        @JvmField var classLoader: ClassLoader = ClassLoader.getSystemClassLoader()
        @JvmField var isFirstApplication: Boolean = true
    }
}

abstract class XC_MethodHook {
    class MethodHookParam {
        @JvmField var method: Member? = null
        @JvmField var thisObject: Any? = null
        @JvmField var args: Array<Any?> = emptyArray()
        private var result: Any? = null
        private var throwable: Throwable? = null
        @JvmField var returnEarly: Boolean = false

        fun getResult(): Any? = result
        fun setResult(result: Any?) {
            this.result = result
            this.throwable = null
            this.returnEarly = true
        }
        fun getThrowable(): Throwable? = throwable
        fun setThrowable(throwable: Throwable?) {
            this.throwable = throwable
            this.result = null
            this.returnEarly = true
        }
    }

    interface Unhook {
        fun unhook()
    }

    @Throws(Throwable::class)
    protected open fun beforeHookedMethod(param: MethodHookParam) {}

    @Throws(Throwable::class)
    protected open fun afterHookedMethod(param: MethodHookParam) {}
}

object XposedBridge {
    @JvmStatic fun log(text: String) {}
    @JvmStatic fun log(t: Throwable) {}
    @JvmStatic fun hookAllMethods(hookClass: Class<*>, methodName: String, callback: XC_MethodHook): Set<XC_MethodHook.Unhook> = emptySet()
    @JvmStatic fun hookAllConstructors(hookClass: Class<*>, callback: XC_MethodHook): Set<XC_MethodHook.Unhook> = emptySet()
}

object XposedHelpers {
    @JvmStatic fun findClass(className: String, classLoader: ClassLoader): Class<*> = Class.forName(className, false, classLoader)
    @JvmStatic fun findClassIfExists(className: String, classLoader: ClassLoader): Class<*>? = try { Class.forName(className, false, classLoader) } catch (_: Throwable) { null }
    @JvmStatic fun findAndHookMethod(clazz: Class<*>, methodName: String, vararg parameterTypesAndCallback: Any): XC_MethodHook.Unhook? = null
    @JvmStatic fun findAndHookMethod(className: String, classLoader: ClassLoader, methodName: String, vararg parameterTypesAndCallback: Any): XC_MethodHook.Unhook? = null
    @JvmStatic fun getObjectField(obj: Any, fieldName: String): Any? = null
    @JvmStatic fun getBooleanField(obj: Any, fieldName: String): Boolean = false
    @JvmStatic fun getIntField(obj: Any, fieldName: String): Int = 0
    @JvmStatic fun callMethod(obj: Any, methodName: String, vararg args: Any?): Any? = null
}

class XSharedPreferences(packageName: String, prefFileName: String) {
    fun makeWorldReadable(): Boolean = true
    fun reload() {}
    fun getString(key: String, defValue: String?): String? = defValue
    fun getBoolean(key: String, defValue: Boolean): Boolean = defValue
    fun getInt(key: String, defValue: Int): Int = defValue
    fun getFloat(key: String, defValue: Float): Float = defValue
}