package app.clipit

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import app.clipit.engine.CookieStore
import app.clipit.engine.Engine
import app.clipit.engine.Sites
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SitesAndCookiesTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "cookies").deleteRecursively()
        Sites.setCredentials(context, "bluesky", null, null)
    }

    @Test
    fun `site host matching resolves subdomains and shortlinks`() {
        assertTrue(Sites.isKnownMedia(context, "https://youtu.be/dQw4w9WgXcQ"))
        assertTrue(Sites.isKnownMedia(context, "https://mobile.x.com/user/status/999"))
        assertEquals("twitter", Sites.forUrl(context, "https://t.co/abcd")?.id)
        assertEquals("instagram", Sites.forUrl(context, "https://instagr.am/p/xyz")?.id)
        assertFalse(Sites.isKnownMedia(context, "https://not-a-media-site.example/page"))
    }

    @Test
    fun `credentials round trip stores and removes site logins`() {
        Sites.setCredentials(context, "bluesky", "alice.bsky.social", "secret-pass")
        val creds = Sites.credentials(context)
        assertEquals("alice.bsky.social", creds.getJSONObject("bluesky").getString("username"))
        assertEquals("secret-pass", creds.getJSONObject("bluesky").getString("password"))

        Sites.setCredentials(context, "bluesky", null, null)
        assertFalse(Sites.credentials(context).has("bluesky"))
    }

    @Test
    fun `cookie import parses Netscape lines and writeScopedFile isolates domains`() {
        val sample = File(context.cacheDir, "sample-cookies.txt").apply {
            writeText(
                """
                # Netscape HTTP Cookie File
                .youtube.com	TRUE	/	TRUE	1999999999	LOGIN_INFO	yt-token
                #HttpOnly_.instagram.com	TRUE	/	TRUE	1999999999	sessionid	ig-token
                not a valid cookie line
                """.trimIndent() + "\n"
            )
        }
        val count = CookieStore.import(context, Uri.fromFile(sample))
        assertEquals(2, count)
        assertTrue(CookieStore.isLoggedIn(context, CookieStore.IMPORTED))

        val ytJar = File(context.cacheDir, "yt-jar.txt")
        val ytResult = CookieStore.writeScopedFile(context, "https://www.youtube.com/watch?v=123", ytJar)
        assertNotNull(ytResult)
        val ytText = ytJar.readText()
        assertTrue(ytText.contains("LOGIN_INFO"))
        assertFalse(ytText.contains("ig-token"))

        val otherJar = File(context.cacheDir, "other-jar.txt")
        assertNull(CookieStore.writeScopedFile(context, "https://vimeo.com/123", otherJar))
    }

    @Test
    fun `python compatibility specifier checks work`() {
        assertTrue(Engine.isPythonCompatible("3.12.7", ">=3.9"))
        assertTrue(Engine.isPythonCompatible("3.11.0", ">=3.10,<3.14"))
        assertFalse(Engine.isPythonCompatible("3.10.2", ">=3.11"))
        assertFalse(Engine.isPythonCompatible("3.12.0", ">=3.9,!=3.12.0"))
    }
}
