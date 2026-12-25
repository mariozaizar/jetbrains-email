package io.github.mariozaizar.email.preview

import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.Base64

data class EmailPreviewAttachment(
    val filename: String,
    val contentType: String,
)

data class EmailPreviewResult(
    val subject: String,
    val from: String,
    val to: String,
    val cc: String,
    val date: String,
    val isHtml: Boolean,
    val blockedRemoteImageCount: Int,
    val attachments: List<EmailPreviewAttachment>,
    val html: String,
)

/**
 * Zero-dependency, linear-time RFC 5322 / MIME email preview renderer and HTML sanitizer.
 *
 * Security invariants:
 * - Strips `<script>`, `<iframe>`, `<object>`, `<applet>` along with their content.
 * - Strips `<embed>`, `<base>`, `<form>`, `<input>`, `<button>`, `<meta>` tags.
 * - Strips all `on*` event handler attributes and `javascript:` / `vbscript:` URLs.
 * - Blocks remote `http:` / `https:` / protocol-relative images by default (`allowRemoteImages = false`).
 * - Resolves `cid:` inline images strictly to safe raster MIME types (PNG, JPEG, GIF, WebP).
 */
object EmailPreviewRenderer {
    private const val MAX_MIME_DEPTH = 8
    private val DROP_WITH_CONTENT_TAGS = setOf("script", "iframe", "object", "applet", "title")
    private val DROP_TAG_ONLY = setOf("embed", "base", "form", "input", "button", "meta", "html", "head", "body")
    private val URL_ATTRS = setOf("href", "src", "action", "formaction", "xlink:href")
    private val SAFE_RASTER_IMAGE_MIMES = setOf("image/png", "image/jpeg", "image/gif", "image/webp")

    private data class ParsedPart(
        val headers: Map<String, String>,
        val body: String,
        val children: List<ParsedPart>,
    )

    fun render(
        rawEmail: String,
        fallbackTitle: String = "Email",
        allowRemoteImages: Boolean = false,
    ): EmailPreviewResult {
        val normalized = rawEmail.replace("\r\n", "\n").replace('\r', '\n')
        val root = parsePart(normalized, depth = 0)

        val subject = decodeEncodedWords(root.headers["subject"].orEmpty()).ifBlank { fallbackTitle }
        val from = decodeEncodedWords(root.headers["from"].orEmpty())
        val to = decodeEncodedWords(root.headers["to"].orEmpty())
        val cc = decodeEncodedWords(root.headers["cc"].orEmpty())
        val date = decodeEncodedWords(root.headers["date"].orEmpty())

        val allParts = mutableListOf<ParsedPart>()
        collectLeafParts(root, allParts)

        val cidMap = mutableMapOf<String, String>()
        val attachments = mutableListOf<EmailPreviewAttachment>()
        var htmlBody: String? = null
        var plainBody: String? = null

        for (part in allParts) {
            val contentTypeHeader = part.headers["content-type"].orEmpty().ifBlank { "text/plain; charset=UTF-8" }
            val mimeType = contentTypeHeader.substringBefore(';').trim().lowercase()
            val dispositionHeader = part.headers["content-disposition"].orEmpty()
            val disposition = dispositionHeader.substringBefore(';').trim().lowercase()
            val contentId = part.headers["content-id"].orEmpty().trim().removePrefix("<").removeSuffix(">")
            val filename = extractParameter(dispositionHeader, "filename")
                ?: extractParameter(contentTypeHeader, "name")

            val cte = part.headers["content-transfer-encoding"].orEmpty().trim().lowercase()
            val rawBytes = decodeTransferEncodingToBytes(part.body, cte)

            if (contentId.isNotEmpty() && mimeType.startsWith("image/")) {
                val safeMime = detectSafeRasterImageMime(rawBytes, mimeType)
                if (safeMime != null) {
                    val b64 = Base64.getEncoder().encodeToString(rawBytes)
                    cidMap[contentId.lowercase()] = "data:$safeMime;base64,$b64"
                }
            }

            if (disposition == "attachment" || (filename != null && mimeType !in setOf("text/plain", "text/html") && contentId.isEmpty())) {
                attachments.add(
                    EmailPreviewAttachment(
                        filename = decodeEncodedWords(filename ?: "attachment"),
                        contentType = mimeType.ifBlank { "application/octet-stream" },
                    ),
                )
                continue
            }

            if (mimeType == "text/html" && htmlBody == null) {
                htmlBody = decodeBytesWithCharset(rawBytes, extractCharset(contentTypeHeader))
            } else if (mimeType == "text/plain" && plainBody == null) {
                plainBody = decodeBytesWithCharset(rawBytes, extractCharset(contentTypeHeader))
            }
        }

        val isHtml = htmlBody != null
        var blockedRemoteImages = 0
        val renderedBody = if (htmlBody != null) {
            val withCid = resolveCidReferences(htmlBody, cidMap)
            val sanitized = sanitizeHtml(withCid, allowRemoteImages)
            blockedRemoteImages = sanitized.blockedRemoteImageCount
            sanitized.html
        } else {
            val text = plainBody ?: root.body
            "<pre class=\"plain-body\">${escapeHtml(text)}</pre>"
        }

        val cspImgSrc = if (allowRemoteImages) "data: https: http:" else "data:"
        val fullHtml = buildDocumentHtml(
            title = subject,
            subject = subject,
            from = from,
            to = to,
            cc = cc,
            date = date,
            attachments = attachments,
            blockedRemoteImages = blockedRemoteImages,
            isHtml = isHtml,
            bodyHtml = renderedBody,
            cspImgSrc = cspImgSrc,
        )

        return EmailPreviewResult(
            subject = subject,
            from = from,
            to = to,
            cc = cc,
            date = date,
            isHtml = isHtml,
            blockedRemoteImageCount = blockedRemoteImages,
            attachments = attachments,
            html = fullHtml,
        )
    }

    private fun parsePart(raw: String, depth: Int): ParsedPart {
        val (headerBlock, body) = splitHeadersAndBody(raw)
        val headers = parseHeaders(headerBlock)
        val contentType = headers["content-type"].orEmpty()
        val mimeType = contentType.substringBefore(';').trim().lowercase()

        if (depth < MAX_MIME_DEPTH && mimeType.startsWith("multipart/")) {
            val boundary = extractParameter(contentType, "boundary")
            if (!boundary.isNullOrBlank()) {
                val sections = splitMultipartBody(body, boundary)
                val children = sections.map { parsePart(it, depth + 1) }
                return ParsedPart(headers, body, children)
            }
        }

        return ParsedPart(headers, body, emptyList())
    }

    private fun collectLeafParts(part: ParsedPart, out: MutableList<ParsedPart>) {
        if (part.children.isEmpty()) {
            out.add(part)
        } else {
            for (child in part.children) {
                collectLeafParts(child, out)
            }
        }
    }

    private fun splitHeadersAndBody(raw: String): Pair<String, String> {
        val text = if (raw.startsWith("From ")) {
            val firstNewline = raw.indexOf('\n')
            if (firstNewline >= 0) raw.substring(firstNewline + 1) else ""
        } else {
            raw
        }

        val blankLine = text.indexOf("\n\n")
        return if (blankLine >= 0) {
            text.substring(0, blankLine) to text.substring(blankLine + 2)
        } else {
            text to ""
        }
    }

    private fun parseHeaders(headerBlock: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        var currentKey: String? = null
        val currentValue = StringBuilder()

        fun flush() {
            val key = currentKey ?: return
            if (!result.containsKey(key)) {
                result[key] = currentValue.toString().trim()
            }
            currentKey = null
            currentValue.setLength(0)
        }

        for (line in headerBlock.split('\n')) {
            if (line.isEmpty()) continue
            if (line[0] == ' ' || line[0] == '\t') {
                if (currentKey != null) {
                    currentValue.append(' ').append(line.trim())
                }
            } else {
                val colon = line.indexOf(':')
                if (colon > 0) {
                    flush()
                    currentKey = line.substring(0, colon).trim().lowercase()
                    currentValue.append(line.substring(colon + 1).trim())
                }
            }
        }
        flush()
        return result
    }

    private fun splitMultipartBody(body: String, boundary: String): List<String> {
        val marker = "--$boundary"
        val endMarker = "--$boundary--"
        val sections = mutableListOf<String>()
        var current: StringBuilder? = null

        for (line in body.split('\n')) {
            val trimmed = line.trimEnd()
            if (trimmed == endMarker) {
                current?.let { sections.add(it.toString().trimEnd('\n')) }
                break
            }
            if (trimmed == marker) {
                current?.let { sections.add(it.toString().trimEnd('\n')) }
                current = StringBuilder()
                continue
            }
            current?.let {
                if (it.isNotEmpty()) it.append('\n')
                it.append(line)
            }
        }
        return sections
    }

    private fun extractParameter(headerValue: String, paramName: String): String? {
        val target = paramName.lowercase()
        val parts = headerValue.split(';').drop(1)
        for (rawPart in parts) {
            val eq = rawPart.indexOf('=')
            if (eq <= 0) continue
            val name = rawPart.substring(0, eq).trim().lowercase()
            if (name == target) {
                var value = rawPart.substring(eq + 1).trim()
                if (value.length >= 2 && value.startsWith('"') && value.endsWith('"')) {
                    value = value.substring(1, value.length - 1)
                }
                return value
            }
        }
        return null
    }

    private fun extractCharset(contentType: String): Charset {
        val charsetName = extractParameter(contentType, "charset")?.trim().orEmpty()
        if (charsetName.isEmpty()) return StandardCharsets.UTF_8
        return try {
            Charset.forName(charsetName)
        } catch (_: Exception) {
            StandardCharsets.UTF_8
        }
    }

    private fun decodeTransferEncodingToBytes(body: String, cte: String): ByteArray {
        return when (cte) {
            "base64" -> {
                val cleaned = buildString(body.length) {
                    for (ch in body) {
                        if (!ch.isWhitespace()) append(ch)
                    }
                }
                try {
                    Base64.getDecoder().decode(cleaned)
                } catch (_: IllegalArgumentException) {
                    body.toByteArray(StandardCharsets.UTF_8)
                }
            }
            "quoted-printable" -> decodeQuotedPrintable(body)
            else -> body.toByteArray(StandardCharsets.UTF_8)
        }
    }

    private fun decodeQuotedPrintable(input: String): ByteArray {
        val out = ByteArrayOutputStream(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch == '=') {
                if (i + 1 < input.length && input[i + 1] == '\n') {
                    i += 2
                    continue
                }
                if (i + 2 < input.length) {
                    val hi = Character.digit(input[i + 1], 16)
                    val lo = Character.digit(input[i + 2], 16)
                    if (hi >= 0 && lo >= 0) {
                        out.write((hi shl 4) or lo)
                        i += 3
                        continue
                    }
                }
            }
            out.write(ch.code and 0xFF)
            i += 1
        }
        return out.toByteArray()
    }

    private fun decodeBytesWithCharset(bytes: ByteArray, charset: Charset): String =
        String(bytes, charset)

    internal fun decodeEncodedWords(input: String): String {
        if (!input.contains("=?")) return input
        val out = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val start = input.indexOf("=?", i)
            if (start < 0) {
                out.append(input, i, input.length)
                break
            }
            out.append(input, i, start)
            val q1 = input.indexOf('?', start + 2)
            val q2 = if (q1 >= 0) input.indexOf('?', q1 + 1) else -1
            val end = if (q2 >= 0) input.indexOf("?=", q2 + 1) else -1
            if (q1 < 0 || q2 < 0 || end < 0) {
                out.append(input, start, input.length)
                break
            }
            val charsetName = input.substring(start + 2, q1)
            val encoding = input.substring(q1 + 1, q2).uppercase()
            val payload = input.substring(q2 + 1, end)
            val decoded = try {
                val charset = Charset.forName(charsetName)
                when (encoding) {
                    "B" -> String(Base64.getDecoder().decode(payload), charset)
                    "Q" -> String(decodeQuotedPrintable(payload.replace('_', ' ')), charset)
                    else -> input.substring(start, end + 2)
                }
            } catch (_: Exception) {
                input.substring(start, end + 2)
            }
            out.append(decoded)
            i = end + 2
        }
        return out.toString()
    }

    private fun detectSafeRasterImageMime(bytes: ByteArray, declaredMime: String): String? {
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        ) {
            return "image/png"
        }
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        ) {
            return "image/jpeg"
        }
        if (bytes.size >= 6 &&
            bytes[0] == 0x47.toByte() &&
            bytes[1] == 0x49.toByte() &&
            bytes[2] == 0x46.toByte() &&
            bytes[3] == 0x38.toByte()
        ) {
            return "image/gif"
        }
        return declaredMime.lowercase().takeIf { it in SAFE_RASTER_IMAGE_MIMES }
    }

    private fun resolveCidReferences(html: String, cidMap: Map<String, String>): String {
        if (cidMap.isEmpty() || !html.contains("cid:", ignoreCase = true)) return html
        var out = html
        for ((cid, dataUri) in cidMap) {
            out = out.replace("cid:$cid", dataUri, ignoreCase = true)
        }
        return out
    }

    internal data class SanitizedHtml(
        val html: String,
        val blockedRemoteImageCount: Int,
    )

    internal fun sanitizeHtml(html: String, allowRemoteImages: Boolean): SanitizedHtml {
        val out = StringBuilder(html.length)
        var i = 0
        var blockedRemoteImages = 0
        var skippingTag: String? = null

        while (i < html.length) {
            val lt = html.indexOf('<', i)
            if (lt < 0) {
                if (skippingTag == null) out.append(html, i, html.length)
                break
            }
            if (skippingTag == null) {
                out.append(html, i, lt)
            }

            if (html.startsWith("<!--", lt)) {
                val commentEnd = html.indexOf("-->", lt + 4)
                i = if (commentEnd >= 0) commentEnd + 3 else html.length
                continue
            }

            val gt = findTagEnd(html, lt + 1)
            if (gt < 0) {
                break
            }

            val rawTag = html.substring(lt + 1, gt).trim()
            if (rawTag.isEmpty() || rawTag.startsWith("!") || rawTag.startsWith("?")) {
                i = gt + 1
                continue
            }

            val isClosing = rawTag.startsWith("/")
            val afterSlash = if (isClosing) rawTag.substring(1).trimStart() else rawTag
            var nameEnd = 0
            while (nameEnd < afterSlash.length && isTagNameChar(afterSlash[nameEnd])) {
                nameEnd += 1
            }
            val tagName = afterSlash.substring(0, nameEnd).lowercase()

            if (skippingTag != null) {
                if (isClosing && tagName == skippingTag) {
                    skippingTag = null
                }
                i = gt + 1
                continue
            }

            if (tagName in DROP_WITH_CONTENT_TAGS) {
                if (!isClosing && !rawTag.endsWith("/")) {
                    skippingTag = tagName
                }
                i = gt + 1
                continue
            }

            if (tagName in DROP_TAG_ONLY) {
                i = gt + 1
                continue
            }

            if (isClosing) {
                out.append("</").append(tagName).append('>')
                i = gt + 1
                continue
            }

            val selfClosing = rawTag.endsWith("/")
            val attrSource = afterSlash.substring(nameEnd).let {
                if (selfClosing && it.endsWith("/")) it.dropLast(1) else it
            }
            val (sanitizedAttrs, blockedCount) = sanitizeAttributes(tagName, attrSource, allowRemoteImages)
            blockedRemoteImages += blockedCount

            out.append('<').append(tagName)
            if (sanitizedAttrs.isNotEmpty()) {
                out.append(' ').append(sanitizedAttrs)
            }
            if (selfClosing) out.append(" /")
            out.append('>')
            i = gt + 1
        }

        return SanitizedHtml(out.toString(), blockedRemoteImages)
    }

    private fun sanitizeAttributes(
        tagName: String,
        attrSource: String,
        allowRemoteImages: Boolean,
    ): Pair<String, Int> {
        val out = StringBuilder()
        var blockedRemoteImages = 0
        var i = 0
        val n = attrSource.length

        while (i < n) {
            while (i < n && attrSource[i].isWhitespace()) i += 1
            if (i >= n) break

            val nameStart = i
            while (i < n && !attrSource[i].isWhitespace() && attrSource[i] != '=' && attrSource[i] != '/') {
                i += 1
            }
            val attrName = attrSource.substring(nameStart, i).lowercase()
            if (attrName.isEmpty()) {
                i += 1
                continue
            }

            while (i < n && attrSource[i].isWhitespace()) i += 1
            var attrValue: String? = null
            if (i < n && attrSource[i] == '=') {
                i += 1
                while (i < n && attrSource[i].isWhitespace()) i += 1
                if (i < n && (attrSource[i] == '"' || attrSource[i] == '\'')) {
                    val quote = attrSource[i]
                    i += 1
                    val valStart = i
                    while (i < n && attrSource[i] != quote) i += 1
                    attrValue = attrSource.substring(valStart, i)
                    if (i < n) i += 1
                } else {
                    val valStart = i
                    while (i < n && !attrSource[i].isWhitespace()) i += 1
                    attrValue = attrSource.substring(valStart, i)
                }
            }

            if (attrName.startsWith("on")) continue

            var normalizedAttrValue = attrValue
            if (attrName in URL_ATTRS && normalizedAttrValue != null) {
                val trimmedUrl = normalizedAttrValue.trim()
                val lowerUrl = trimmedUrl.lowercase()
                if (lowerUrl.startsWith("javascript:") || lowerUrl.startsWith("vbscript:")) {
                    continue
                }
                if (lowerUrl.startsWith("data:") && !isSafeDataImageUrl(lowerUrl)) {
                    continue
                }
                if (attrName == "src" && isRemoteUrl(lowerUrl)) {
                    if (!allowRemoteImages) {
                        if (tagName == "img") {
                            blockedRemoteImages += 1
                        }
                        continue
                    }
                    if (trimmedUrl.startsWith("//")) {
                        normalizedAttrValue = "https:$trimmedUrl"
                    }
                }
            }

            if (out.isNotEmpty()) out.append(' ')
            out.append(attrName)
            if (normalizedAttrValue != null) {
                out.append("=\"").append(escapeAttrValue(normalizedAttrValue)).append('"')
            }
        }

        return out.toString() to blockedRemoteImages
    }

    private fun isSafeDataImageUrl(lowerUrl: String): Boolean =
        SAFE_RASTER_IMAGE_MIMES.any { lowerUrl.startsWith("data:$it;base64,") }

    private fun isRemoteUrl(lowerUrl: String): Boolean =
        lowerUrl.startsWith("http://") || lowerUrl.startsWith("https://") || lowerUrl.startsWith("//")

    private fun findTagEnd(html: String, start: Int): Int {
        var quote: Char? = null
        for (i in start until html.length) {
            val ch = html[i]
            if (quote != null) {
                if (ch == quote) quote = null
            } else if (ch == '"' || ch == '\'') {
                quote = ch
            } else if (ch == '>') {
                return i
            }
        }
        return -1
    }

    private fun isTagNameChar(ch: Char): Boolean =
        ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '-' || ch == ':'

    private fun escapeAttrValue(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                else -> append(ch)
            }
        }
    }

    private fun escapeHtml(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    private fun buildDocumentHtml(
        title: String,
        subject: String,
        from: String,
        to: String,
        cc: String,
        date: String,
        attachments: List<EmailPreviewAttachment>,
        blockedRemoteImages: Int,
        isHtml: Boolean,
        bodyHtml: String,
        cspImgSrc: String,
    ): String {
        val headerRows = buildString {
            if (from.isNotBlank()) append("<tr><th>From</th><td>${escapeHtml(from)}</td></tr>")
            if (to.isNotBlank()) append("<tr><th>To</th><td>${escapeHtml(to)}</td></tr>")
            if (cc.isNotBlank()) append("<tr><th>Cc</th><td>${escapeHtml(cc)}</td></tr>")
            if (date.isNotBlank()) append("<tr><th>Date</th><td>${escapeHtml(date)}</td></tr>")
        }

        val attachmentBar = if (attachments.isNotEmpty()) {
            val pills = attachments.joinToString("") {
                "<span class=\"att-pill\">${escapeHtml(it.filename)} <small>(${escapeHtml(it.contentType)})</small></span>"
            }
            "<div class=\"attachments\"><strong>Attachments:</strong> $pills</div>"
        } else {
            ""
        }

        val blockedNotice = if (blockedRemoteImages > 0) {
            val plural = if (blockedRemoteImages == 1) "image was" else "images were"
            "<div class=\"blocked-banner\">$blockedRemoteImages remote $plural blocked to protect your privacy. Enable <strong>Settings | Tools | Email | Allow remote images in preview</strong> to display external images.</div>"
        } else {
            ""
        }

        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="color-scheme" content="light dark">
              <meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; img-src $cspImgSrc;">
              <title>${escapeHtml(title)}</title>
              <style>
                :root { color-scheme: light dark; }
                body {
                  margin: 0;
                  padding: 20px;
                  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                  line-height: 1.5;
                  background: Canvas;
                  color: CanvasText;
                }
                .email-header {
                  border: 1px solid color-mix(in srgb, CanvasText 15%, transparent);
                  border-radius: 8px;
                  padding: 14px 16px;
                  margin-bottom: 16px;
                  background: color-mix(in srgb, CanvasText 4%, Canvas);
                }
                .email-subject {
                  margin: 0 0 10px 0;
                  font-size: 1.15rem;
                  font-weight: 600;
                }
                .email-meta {
                  border-collapse: collapse;
                  width: 100%;
                  font-size: 0.9rem;
                }
                .email-meta th {
                  text-align: left;
                  padding: 2px 12px 2px 0;
                  opacity: 0.7;
                  width: 64px;
                  vertical-align: top;
                  font-weight: 600;
                }
                .email-meta td {
                  padding: 2px 0;
                  word-break: break-word;
                }
                .attachments {
                  margin-top: 10px;
                  padding-top: 8px;
                  border-top: 1px solid color-mix(in srgb, CanvasText 12%, transparent);
                  font-size: 0.85rem;
                  display: flex;
                  flex-wrap: wrap;
                  gap: 6px;
                  align-items: center;
                }
                .att-pill {
                  padding: 2px 8px;
                  border-radius: 999px;
                  background: color-mix(in srgb, CanvasText 10%, Canvas);
                }
                .blocked-banner {
                  margin-bottom: 14px;
                  padding: 10px 14px;
                  border-radius: 6px;
                  font-size: 0.88rem;
                  border: 1px solid color-mix(in srgb, #d97706 45%, transparent);
                  background: color-mix(in srgb, #d97706 12%, Canvas);
                }
                .email-body {
                  border: 1px solid color-mix(in srgb, CanvasText 15%, transparent);
                  border-radius: 8px;
                  padding: 18px;
                  overflow-x: auto;
                }
                .email-body-html {
                  background: #ffffff;
                  color: #1f2328;
                  color-scheme: light;
                }
                .plain-body {
                  margin: 0;
                  white-space: pre-wrap;
                  word-wrap: break-word;
                  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
                  font-size: 0.92rem;
                }
                img { max-width: 100%; height: auto; }
              </style>
            </head>
            <body>
              <header class="email-header">
                <h1 class="email-subject">${escapeHtml(subject)}</h1>
                <table class="email-meta">$headerRows</table>
                $attachmentBar
              </header>
              $blockedNotice
              <main class="email-body${if (isHtml) " email-body-html" else ""}">$bodyHtml</main>
            </body>
            </html>
        """.trimIndent()
    }
}
