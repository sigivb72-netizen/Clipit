package app.clipit

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.clipit.data.Prefs
import app.clipit.data.Repo
import app.clipit.data.Status
import app.clipit.service.Links
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LinksTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Prefs.init(context)
        Repo.init(context)
        Prefs.allLinks = false
        Prefs.quality = Prefs.DEFAULT_QUALITY
        Repo.items.value.forEach {
            Repo.update(it.id) { put("status", Status.DONE) }
        }
        Repo.clearFinished()
    }

    @Test
    fun `firstUrl trims trailing punctuation and ignores non-links`() {
        assertEquals(
            "https://x.com/user/status/123",
            Links.firstUrl("Check this out: (https://x.com/user/status/123)!"),
        )
        assertNull(Links.firstUrl("just some plain text without a scheme"))
    }

    @Test
    fun `allUrls extracts distinct URLs in order`() {
        val urls = Links.allUrls(
            """
            https://youtube.com/watch?v=abc,
            https://x.com/user/status/123
            https://youtube.com/watch?v=abc
            """.trimIndent()
        )
        assertEquals(
            listOf("https://youtube.com/watch?v=abc", "https://x.com/user/status/123"),
            urls,
        )
    }

    @Test
    fun `auto handle ignores unknown sites unless allLinks is enabled`() {
        val unknown = "https://example.org/video/42"
        assertEquals(Links.Outcome.IGNORED, Links.handle(context, unknown, auto = true))

        Prefs.allLinks = true
        assertEquals(Links.Outcome.QUEUED, Links.handle(context, unknown, auto = true))
        // Repeated auto-copy of same URL is deduplicated.
        assertEquals(Links.Outcome.DUPLICATE, Links.handle(context, unknown, auto = true))
    }

    @Test
    fun `manual handleAll queues multiple URLs and applies quality override`() {
        val (queued, duplicates) = Links.handleAll(
            context,
            "https://youtu.be/one111\nhttps://x.com/a/status/2\nhttps://youtu.be/one111",
            qualityOverride = Prefs.QUALITY_AUDIO,
        )
        assertEquals(2, queued)
        assertEquals(0, duplicates)

        val live = Repo.findLive("https://youtu.be/one111")
        assertEquals(Prefs.QUALITY_AUDIO, live?.quality)
    }
}
