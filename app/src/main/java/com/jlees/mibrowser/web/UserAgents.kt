package com.jlees.mibrowser.web

import android.content.Context
import android.os.Build
import android.webkit.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import android.webkit.WebSettings

/**
 * mi's identity: Chrome of the same version (what Chrome sends), not an embedded WebView. WebView's own UA ends in
 * "; wv) ... Version/4.0" and its client hints list an "Android WebView" brand; sites like PayPal and Google sign-in
 * refuse embedded WebViews, so neither is sent: the UA is Chrome's, and the client hints (navigator.userAgentData and
 * the Sec-CH-UA headers) list Google Chrome and Chromium, as Chrome does. Pages also get Chrome's window.chrome
 * (assets/js/chrome-object.js), and the X-Requested-With header is off where WebView allows it. Every WebView mi makes
 * that loads sites takes this identity: tabs, home-screen apps, extension pages and sign-ins, price checks.
 */
class UserAgents(private val ctx: Context) {
    private val chromeVersion: String by lazy {
        runCatching { Regex("Chrome/([\\d.]+)").find(WebSettings.getDefaultUserAgent(ctx))?.groupValues?.get(1) }.getOrNull() ?: "140.0.0.0"
    }
    private val chromeMajor get() = chromeVersion.substringBefore('.')
    private val mobileUa by lazy { "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$chromeMajor.0.0.0 Mobile Safari/537.36" }
    private val desktopUa by lazy { "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$chromeMajor.0.0.0 Safari/537.36" }

    /** The mobile identity's UA string (for requests mi makes itself on a page's or extension's behalf). */
    val mobile: String get() = mobileUa

    private fun metadata(desktop: Boolean): UserAgentMetadata {
        fun brand(name: String, major: String, full: String) =
            UserAgentMetadata.BrandVersion.Builder().setBrand(name).setMajorVersion(major).setFullVersion(full).build()
        return UserAgentMetadata.Builder()
            // as Chrome lists them: Google Chrome, Chromium and a made-up brand (so sites don't expect a fixed list)
            .setBrandVersionList(listOf(brand("Google Chrome", chromeMajor, chromeVersion), brand("Chromium", chromeMajor, chromeVersion), brand("Not_A Brand", "24", "24.0.0.0")))
            .setFullVersion(chromeVersion)
            .setPlatform(if (desktop) "Linux" else "Android")
            .setPlatformVersion(if (desktop) "" else Build.VERSION.RELEASE)
            .setModel(if (desktop) "" else Build.MODEL)
            .setMobile(!desktop)
            .build()
    }

    private val chromeObject by lazy { ctx.assets.open("js/chrome-object.js").bufferedReader().use { it.readText() } }

    /**
     * Once, for a new WebView that loads sites: no "X-Requested-With: <app id>" header where WebView allows turning it
     * off (it marks requests as coming from an embedded WebView; WebView 155 doesn't offer this, so there it's still
     * sent; deprecated, but still what removes it), and Chrome's window.chrome in every frame.
     */
    @android.annotation.SuppressLint("RestrictedApi") // the X-Requested-With switch: hidden and deprecated, used on purpose (above)
    fun setUp(wv: WebView) {
        @Suppress("DEPRECATION")
        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) WebSettingsCompat.setRequestedWithHeaderOriginAllowList(wv.settings, emptySet())
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) androidx.webkit.WebViewCompat.addDocumentStartJavaScript(wv, chromeObject, setOf("*"))
    }

    /** Mobile or [desktop] identity for [ws] (UA string and client hints); no-op if it already has it. */
    fun apply(ws: WebSettings, desktop: Boolean) {
        val ua = if (desktop) desktopUa else mobileUa
        if (ws.userAgentString == ua) return
        ws.userAgentString = ua
        if (WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) WebSettingsCompat.setUserAgentMetadata(ws, metadata(desktop))
    }
}
