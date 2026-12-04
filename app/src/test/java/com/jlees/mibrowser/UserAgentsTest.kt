package com.jlees.mibrowser

import androidx.test.core.app.ApplicationProvider
import com.jlees.mibrowser.web.UserAgents
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Sites see Chrome, not an embedded WebView (they refuse those: sign-ins, payments, some whole sites). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UserAgentsTest {
    @Test fun theIdentityIsChromes() {
        val ua = UserAgents(ApplicationProvider.getApplicationContext()).mobile
        assertTrue(ua, Regex("""Chrome/\d+\.0\.0\.0 Mobile Safari/537\.36$""").containsMatchIn(ua))
        assertFalse(ua, "; wv" in ua) // WebView's own marker
        assertFalse(ua, "Version/4.0" in ua) // and its old Safari version
    }
}
