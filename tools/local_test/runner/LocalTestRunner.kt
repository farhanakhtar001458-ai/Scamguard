package kavachcall.tools

import org.junit.Test
import kotlin.system.exitProcess

/** Minimal reflective JUnit-4-style runner for sandbox-local verification runs. */
fun main(args: Array<String>) {
    if (args.isEmpty()) {
        println("usage: LocalTestRunner <fqcn>...")
        exitProcess(2)
    }
    var passed = 0
    var failed = 0
    val failures = mutableListOf<String>()
    for (name in args) {
        val cls = Class.forName(name)
        val instance = cls.getDeclaredConstructor().newInstance()
        val methods = cls.declaredMethods
            .filter { it.isAnnotationPresent(Test::class.java) }
            .sortedBy { it.name }
        for (m in methods) {
            m.isAccessible = true
            try {
                m.invoke(instance)
                passed++
                println("PASS  ${cls.simpleName}.${m.name}")
            } catch (e: Throwable) {
                val cause = (e as? java.lang.reflect.InvocationTargetException)?.targetException ?: e
                failed++
                failures.add("${cls.simpleName}.${m.name}: $cause")
                println("FAIL  ${cls.simpleName}.${m.name}: $cause")
                cause.stackTrace.take(6).forEach { println("        at $it") }
            }
        }
    }
    println()
    println("=== LOCAL DETECTION TEST RUN: $passed passed, $failed failed ===")
    if (failures.isNotEmpty()) {
        println("Failures:")
        failures.forEach { println(" - $it") }
    }
    exitProcess(if (failed == 0) 0 else 1)
}
