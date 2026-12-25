package io.github.mariozaizar.email.preview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class EmailPreviewRendererTest {
    @Test
    fun `renders plain-text email with decoded RFC 2047 subject`() {
        val raw = """
            From: Alice <alice@example.com>
            To: Bob <bob@example.com>
            Subject: =?UTF-8?B?SGVsbG8gV29ybGQh?=
            Date: Fri, 25 Dec 2026 12:00:00 +0000
            Content-Type: text/plain; charset="UTF-8"

            Hello <bob> & team!
        """.trimIndent()

        val result = EmailPreviewRenderer.render(raw, fallbackTitle = "sample.eml")
        assertEquals("Hello World!", result.subject)
        assertEquals("Alice <alice@example.com>", result.from)
        assertFalse(result.isHtml)
        assertEquals(0, result.blockedRemoteImageCount)
        assertTrue(result.html.contains("Hello &lt;bob&gt; &amp; team!"))
    }

    @Test
    fun `sanitizes dangerous HTML tags, event handlers, and blocks remote images by default`() {
        val raw = """
            From: Sender <sender@example.com>
            Subject: Security Test
            Content-Type: text/html; charset="UTF-8"

            <p onclick="alert(1)">Safe text</p>
            <script>alert('xss')</script>
            <iframe src="https://evil.example/frame"></iframe>
            <a href="javascript:alert(2)">Click</a>
            <img src="https://tracker.example/pixel.png" onerror="alert(3)" alt="pixel">
        """.trimIndent()

        val blocked = EmailPreviewRenderer.render(raw, allowRemoteImages = false)
        assertTrue(blocked.isHtml)
        assertEquals(1, blocked.blockedRemoteImageCount)
        assertFalse(blocked.html.contains("<script"))
        assertFalse(blocked.html.contains("alert('xss')"))
        assertFalse(blocked.html.contains("<iframe"))
        assertFalse(blocked.html.contains("onclick"))
        assertFalse(blocked.html.contains("onerror"))
        assertFalse(blocked.html.contains("javascript:"))
        assertFalse(blocked.html.contains("https://tracker.example/pixel.png"))
        assertTrue(blocked.html.contains("img-src data:;"))
        assertTrue(blocked.html.contains("1 remote image was blocked"))

        val allowed = EmailPreviewRenderer.render(raw, allowRemoteImages = true)
        assertEquals(0, allowed.blockedRemoteImageCount)
        assertTrue(allowed.html.contains("https://tracker.example/pixel.png"))
        assertTrue(allowed.html.contains("img-src data: https: http:;"))
    }

    @Test
    fun `preserves html-encoded query params and rewrites protocol-relative image URLs`() {
        val raw = """
            From: Sender <sender@example.com>
            Subject: Remote Images
            Content-Type: text/html; charset="UTF-8"

            <!DOCTYPE html>
            <html><body>
              <img src="https://cdn.example.com/photo.png?a=1&amp;b=2" alt="signed">
              <img src="//cdn.example.com/logo.png" alt="proto-rel">
            </body></html>
        """.trimIndent()

        val result = EmailPreviewRenderer.render(raw, allowRemoteImages = true)
        assertEquals(0, result.blockedRemoteImageCount)
        assertTrue(result.html.contains("src=\"https://cdn.example.com/photo.png?a=1&amp;b=2\""))
        assertFalse(result.html.contains("&amp;amp;"))
        assertTrue(result.html.contains("src=\"https://cdn.example.com/logo.png\""))
    }

    @Test
    fun `resolves cid inline images and lists multipart attachments`() {
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val pngBase64 = Base64.getEncoder().encodeToString(pngHeader)
        val raw = """
            From: Sender <sender@example.com>
            Subject: Multipart
            MIME-Version: 1.0
            Content-Type: multipart/mixed; boundary="mix"

            --mix
            Content-Type: multipart/related; boundary="rel"

            --rel
            Content-Type: text/html; charset="UTF-8"

            <p>Logo: <img src="cid:logo1@example.com"></p>
            --rel
            Content-Type: image/png; name="logo.png"
            Content-ID: <logo1@example.com>
            Content-Transfer-Encoding: base64

            $pngBase64
            --rel--
            --mix
            Content-Type: text/plain; charset="UTF-8"; name="note.txt"
            Content-Disposition: attachment; filename="note.txt"
            Content-Transfer-Encoding: base64

            SGVsbG8=
            --mix--
        """.trimIndent()

        val result = EmailPreviewRenderer.render(raw, allowRemoteImages = false)
        assertTrue(result.isHtml)
        assertTrue(result.html.contains("data:image/png;base64,$pngBase64"))
        assertEquals(1, result.attachments.size)
        assertEquals("note.txt", result.attachments.first().filename)
    }
}
