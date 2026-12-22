package org.junit

/**
 * Local-only mirror of org.junit.Test (annotation) used when running the detection
 * test suite with kotlinc in this sandbox (Maven/JUnit jars are network-blocked here).
 * The Gradle build in CI uses the real JUnit 4.13.2 artifact — call sites are identical.
 */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION)
annotation class Test
