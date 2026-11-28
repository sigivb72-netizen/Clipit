package app.clipit

import android.view.accessibility.AccessibilityEvent
import app.clipit.service.ClipAccessibilityService
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ClipAccessibilityServiceTest {
    @Test
    fun `detects long copied url announcements and systemui clipboard overlay`() {
        val longCopied = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_ANNOUNCEMENT).apply {
            packageName = "com.android.systemui"
            text.add("Copied https://www.instagram.com/reel/C1234567890/?igsh=averylongqueryparameterstringexceedingeightycharacters1234567890")
        }
        assertTrue(ClipAccessibilityService.isCopyEvent(longCopied))

        val systemUiOverlay = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED).apply {
            packageName = "com.android.systemui"
            className = "android.widget.FrameLayout"
            contentDescription = "Clipboard preview"
        }
        assertTrue(ClipAccessibilityService.isCopyEvent(systemUiOverlay))

        val copyButton = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_VIEW_CLICKED).apply {
            packageName = "com.twitter.android"
            text.add("Copy link")
        }
        assertTrue(ClipAccessibilityService.isCopyEvent(copyButton))
    }

    @Test
    fun `ignores unrelated clicks and window changes`() {
        val unrelated = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_VIEW_CLICKED).apply {
            packageName = "com.twitter.android"
            text.add("Like")
        }
        assertFalse(ClipAccessibilityService.isCopyEvent(unrelated))
    }
}
