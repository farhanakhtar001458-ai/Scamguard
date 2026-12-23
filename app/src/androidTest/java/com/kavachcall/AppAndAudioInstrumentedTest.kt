package com.kavachcall

import android.Manifest
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.ext.junit.rules.GrantPermissionRule
import androidx.test.platform.app.InstrumentationRegistry
import com.kavachcall.core.prefs.UserPreferences
import com.kavachcall.service.audio.AudioCapture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Device-level instrumentation tests (Phase 2 Gate D).
 * These compile in CI (assembleDebugAndroidTest) and run on a physical device
 * or emulator via:
 *   ./gradlew :app:connectedDebugAndroidTest
 * Nothing here is claimed as executed on a device unless a run is recorded.
 */
@RunWith(AndroidJUnit4::class)
class AppAndAudioInstrumentedTest {

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesToWelcomeWithRealStringResource() {
        val expected = context.getString(R.string.action_get_started)
        composeRule.onNodeWithText(expected).assertIsDisplayed()
    }

    @Test
    fun consentDefaultsAreOffOnDevice() {
        val prefs = UserPreferences(context.applicationContext)
        assertFalse("onboarding must start incomplete", prefs.onboardingComplete)
        assertFalse("mic consent default must be OFF", prefs.micConsent)
        assertFalse("local history default must be OFF", prefs.localHistoryConsent)
        assertFalse("transcript retention default must be OFF", prefs.transcriptRetention)
        assertFalse("network recognition default must be OFF", prefs.allowNetworkRecognition)
        assertFalse("guardian must start disabled", prefs.guardian.enabled)
        assertEquals("", prefs.relayApiKey)
    }

    @Test
    fun audioCaptureWithoutPermissionReportsErrorAndDoesNotRun() {
        // No GrantPermissionRule here: RECORD_AUDIO is denied for this test.
        val error = AtomicBoolean(false)
        val latch = CountDownLatch(1)
        val capture = AudioCapture(
            onChunk = { _, _ -> },
            onError = { error.set(true); latch.countDown() },
        )
        capture.start()
        // Either the init error fires, or capture cannot be running without permission.
        latch.await(3, TimeUnit.SECONDS)
        capture.stop()
        assertTrue("capture must report the missing-permission failure", error.get())
        assertFalse("capture must not report running without permission", capture.isRunning)
    }

    @Test
    fun audioCaptureStartStopReleasesMicrophone() {
        val granted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!granted) {
            // Developer must grant first (see docs/DEVICE_QA_CHECKLIST.md):
            //   adb shell pm grant com.kavachcall android.permission.RECORD_AUDIO
            return
        }
        val frames = AtomicInteger(0)
        val capture = AudioCapture(onChunk = { _, len -> frames.addAndGet(len) })
        capture.start()
        assertTrue(capture.isRunning)
        Thread.sleep(700)
        capture.stop()
        assertFalse("stop must release the recorder", capture.isRunning)
        // Frames may legitimately be 0 on a muted emulator mic; the invariant is
        // lifecycle correctness: nothing arrives after stop().
        val atStop = frames.get()
        Thread.sleep(200)
        assertEquals("no frames may arrive after stop", atStop, frames.get())
    }
}
