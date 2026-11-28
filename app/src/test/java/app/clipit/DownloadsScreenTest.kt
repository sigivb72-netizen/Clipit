package app.clipit

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import app.clipit.data.Prefs
import app.clipit.data.Repo
import app.clipit.data.Status
import app.clipit.ui.ClipItTheme
import app.clipit.ui.DownloadsScreen
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DownloadsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        Prefs.init(context)
        Repo.init(context)
        Repo.items.value.forEach {
            Repo.update(it.id) { put("status", Status.DONE) }
        }
        Repo.clearFinished()
    }

    @Test
    fun `empty state shows add link fab and opens add dialog`() {
        composeRule.setContent {
            ClipItTheme {
                val snackbar = remember { SnackbarHostState() }
                DownloadsScreen(snackbar = snackbar, onOpenAccounts = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Nothing downloaded yet").assertIsDisplayed()
        composeRule.onNodeWithTag("add_link_fab").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("add_link_input").assertIsDisplayed()
            .performTextInput("https://youtu.be/test123")
        composeRule.onNodeWithTag("add_link_confirm").performClick()
        composeRule.waitForIdle()

        assertNotNull(Repo.findLive("https://youtu.be/test123"))
    }
}
