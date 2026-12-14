package dev.yasir.reelcap.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SignatureParserTest {

    private fun repoSignaturesFile(): File {
        // Unit tests run with the module dir (android/app) as working directory.
        val candidates = listOf("../../shared/blocked-signatures/app-signatures.json", "shared/blocked-signatures/app-signatures.json")
        return candidates.map(::File).first { it.exists() }
    }

    @Test fun `bundled community file parses and covers the core apps`() {
        val sigs = SignatureParser.parse(repoSignaturesFile().readText())
        val pkgs = sigs.map { it.packageName }.toSet()
        listOf(
            "com.zhiliaoapp.musically", "com.instagram.android", "com.facebook.katana",
            "com.google.android.youtube", "com.snapchat.android",
        ).forEach { assertTrue("missing $it", it in pkgs) }
    }

    @Test fun `file entries keep built-in keyword fallbacks`() {
        val json = """
            {"signatures":[{"packageName":"com.instagram.android","appName":"Instagram","platform":"android",
              "detectionMethod":"VIEW_SCROLLED_REEL_CONTAINER","reelContainerViewIds":["com.instagram.android:id/x"]}]}
        """.trimIndent()
        val ig = SignatureParser.parse(json).first { it.packageName == "com.instagram.android" }
        assertEquals(listOf("com.instagram.android:id/x"), ig.reelViewIds)
        assertTrue("clips" in ig.reelKeywords)
        assertTrue(ig.unknownScrollIsFeed)
    }

    @Test fun `ios-only and malformed entries are skipped, defaults remain`() {
        val json = """
            {"signatures":[
              {"packageName":"com.example.ios","platform":"ios","detectionMethod":"TIME_BASED_ESTIMATION"},
              {"appName":"no package"},
              "not an object"
            ]}
        """.trimIndent()
        val sigs = SignatureParser.parse(json)
        assertFalse(sigs.any { it.packageName == "com.example.ios" })
        assertEquals(DefaultSignatures.ALL.size, sigs.size)
    }

    @Test fun `unknown detection method falls back`() {
        assertEquals(DetectionMethod.VIEW_SCROLLED_REEL_CONTAINER, DetectionMethod.parse("NOPE"))
        assertEquals(DetectionMethod.WINDOW_STATE_SHORTS_TAB, DetectionMethod.parse("WINDOW_STATE_SHORTS_TAB"))
    }
}

class ReelDetectorTest {

    private val detector = ReelDetector(DefaultSignatures.ALL)
    private val yt = "com.google.android.youtube"
    private val ig = "com.instagram.android"
    private val tt = "com.zhiliaoapp.musically"

    private fun scroll(pkg: String, cls: String? = "androidx.recyclerview.widget.RecyclerView", id: String? = null, index: Int = -1) =
        UiEvent(pkg, UiEventType.VIEW_SCROLLED, cls, id, index)

    @Test fun `youtube shorts is a reel surface, the watch page is long-form`() {
        assertEquals(Surface.REEL, detector.onEvent(scroll(yt, id = "$yt:id/reel_recycler")).surface)
        assertEquals(Surface.LONG_FORM, detector.onEvent(scroll(yt, id = "$yt:id/watch_player")).surface)
        assertEquals(Surface.UNKNOWN, detector.onEvent(scroll(yt, id = "$yt:id/results")).surface)
    }

    @Test fun `instagram reels count, feed is feed, DMs are allowed`() {
        assertEquals(Surface.REEL, detector.onEvent(scroll(ig, id = "$ig:id/clips_viewer_view_pager")).surface)
        assertEquals(Surface.FEED, detector.onEvent(scroll(ig, id = "android:id/list")).surface)
        assertEquals(Surface.ALLOWED, detector.onEvent(scroll(ig, id = "$ig:id/direct_thread_list")).surface)
    }

    @Test fun `every tiktok scroll is a reel surface`() {
        assertEquals(Surface.REEL, detector.onEvent(scroll(tt, cls = "androidx.viewpager2.widget.ViewPager2")).surface)
    }

    @Test fun `index changes count once per new item`() {
        val d = ReelDetector(DefaultSignatures.ALL)
        assertFalse(d.onEvent(scroll(tt, index = 0)).countsAsReel)   // first sighting: baseline
        assertFalse(d.onEvent(scroll(tt, index = 0)).countsAsReel)   // same item still settling
        assertTrue(d.onEvent(scroll(tt, index = 1)).countsAsReel)
        assertTrue(d.onEvent(scroll(tt, index = 2)).countsAsReel)
    }

    @Test fun `without indices every reel scroll counts (caller debounces)`() {
        assertTrue(detector.onEvent(scroll(tt, index = -1)).countsAsReel)
    }

    @Test fun `window changes never count`() {
        val e = UiEvent(yt, UiEventType.WINDOW_STATE_CHANGED, "com.google.android.apps.youtube.app.shorts.ShortsActivity", null)
        val result = detector.onEvent(e)
        assertEquals(Surface.REEL, result.surface)
        assertFalse(result.countsAsReel)
    }

    @Test fun `unsupported packages are ignored`() {
        val r = detector.onEvent(scroll("com.example.notes"))
        assertEquals(Surface.UNKNOWN, r.surface)
        assertFalse(r.countsAsReel)
    }

    @Test fun `cooldown blocks reels and feeds, long-form only when disallowed`() {
        assertTrue(CooldownRules.isBlocked(Surface.REEL, allowLongForm = true))
        assertTrue(CooldownRules.isBlocked(Surface.FEED, allowLongForm = true))
        assertFalse(CooldownRules.isBlocked(Surface.LONG_FORM, allowLongForm = true))
        assertTrue(CooldownRules.isBlocked(Surface.LONG_FORM, allowLongForm = false))
        assertFalse(CooldownRules.isBlocked(Surface.ALLOWED, allowLongForm = false))
        assertFalse(CooldownRules.isBlocked(Surface.UNKNOWN, allowLongForm = false))
    }
}
