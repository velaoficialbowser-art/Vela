package com.example.data

import android.net.Uri
import android.webkit.WebResourceResponse

/**
 * Compatibility facade delegating directly to [AdBlockEngine] (EasyList + EasyPrivacy network blocker).
 */
object TrackerBlocker {

    fun isTracker(requestUri: Uri?, pageHost: String?, isMainFrame: Boolean = false): Boolean =
        AdBlockEngine.shouldBlock(requestUri = requestUri, pageHost = pageHost, isMainFrame = isMainFrame)

    fun emptyBlockedResponse(): WebResourceResponse =
        AdBlockEngine.emptyBlockedResponse()
}
