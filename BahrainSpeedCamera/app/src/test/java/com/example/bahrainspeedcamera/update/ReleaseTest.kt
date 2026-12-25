package com.example.bahrainspeedcamera.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseTest {
    @Test fun versionsCompareAsNumbers() {
        assertTrue(Release.isNewer("1.2.0", "1.1.9"))
        assertTrue(Release.isNewer("1.10.0", "1.9.0"))
        assertTrue(Release.isNewer("v2", "1.9.9"))
        assertFalse(Release.isNewer("1.2.0", "1.2.0"))
        assertFalse(Release.isNewer("1.2", "1.2.0"))
        assertFalse(Release.isNewer("1.1.1", "1.2.0"))
    }

    @Test fun readsTheApkFromARelease() {
        val r = Release.parse(
            """{"tag_name":"v1.3.0","body":"## New\n- **Faster** GPS","assets":[
            {"name":"notes.txt","browser_download_url":"x","size":1},
            {"name":"BahrainSpeedCamera.apk","browser_download_url":"https://e/a.apk","size":42,"digest":"sha256:ABCD","state":"uploaded"}]}"""
        )!!
        assertEquals(Release("1.3.0", "New\n• Faster GPS", "https://e/a.apk", 42, "abcd"), r)
    }

    @Test fun readsTheVersionFromTheWebsite() {
        val r = Release.fromPageAddress("https://github.com/a/b/releases/tag/v1.3.0", "https://github.com/a/b")!!
        assertEquals("1.3.0", r.version)
        assertEquals("https://github.com/a/b/releases/download/v1.3.0/BahrainSpeedCamera.apk", r.apkUrl)
        assertNull(Release.fromPageAddress("https://github.com/a/b/releases", "https://github.com/a/b"))
    }

    @Test fun releaseWithoutApkIsIgnored() {
        assertNull(Release.parse("""{"tag_name":"v1.3.0","body":null,"assets":[]}"""))
    }
}
