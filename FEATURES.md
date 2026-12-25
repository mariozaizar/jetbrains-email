# Features

`jetbrains-email` brings full RFC 5322, MIME, and MBOX email support to **RubyMine**, **IntelliJ IDEA**, **WebStorm**, **PyCharm**, **GoLand**, **Rider**, **PhpStorm**, and other JetBrains IDEs.

## Syntax Highlighting

- Highlights core email headers (`From`, `To`, `Cc`, `Bcc`, `Subject`, `Date`, `Message-ID`) and multi-line folded continuations.
- Recognizes authentication and security headers (`DKIM-Signature`, `ARC-*`, `Authentication-Results`, `Received-SPF`) along with custom `X-*` headers.
- Illuminates `Received:` delivery traces including hostnames, IPv4/IPv6 addresses, TLS details, protocols, queue IDs, and timestamps.
- Highlights internationalized `=?charset?...?=` encoded-words across languages and charsets.
- Tracks MIME multipart and nested boundaries with embedded highlighting for HTML, XML, JSON, and Diff bodies.
- Scopes Base64 blocks, Quoted-Printable sequences, `> ` reply quotes, and MBOX `From ` separators.
- Automatically activates for `.eml`, `.mbox`, `.mbx`, `.mboxz`, and `.msg` files via JetBrains' bundled TextMate engine (`TextMateBundleProvider`).

## Navigation & Editing (via `email-language-server`)

- **Structure View & Breadcrumbs (`Cmd+F12` / `Ctrl+F12`)**: Jump straight to headers, `Message-ID`, single-part bodies, nested MIME parts, attached emails, attachments, and individual MBOX messages.
- **Smart Code Folding**: Collapse long header blocks, MIME sections, Base64 payloads, and individual MBOX messages via `textDocument/foldingRange`.
- **Hover Previews (`F1` / `Ctrl+Q` or mouse hover)**:
  - **Timestamp Hover**: Hover over `Date:`, `Received:`, or MBOX timestamps to see local time and UTC.
  - **Base64 Block Hover**: Preview decoded text or inline images directly in place.
  - **RFC 2047 Encoded-Words Hover**: Inspect decoded internationalized header text.

## Code Actions & Commands (via `email-language-server`)

Invoke via the right-click **Email** menu, **Tools | Email**, or **Show Context Actions** (`Option+Enter` / `Alt+Enter`):

- **Base64 Decode / Encode**: Decode Base64 text in place (with binary safeguards) or encode into 76-character MIME-wrapped Base64.
- **Quoted-Printable Decode / Encode**: Charset-aware in-place decoding (UTF-8, Windows-1251, ISO-8859-1, and more) and soft-wrapped encoding.
- **RFC 2047 Encoded-Words Decode**: Convert `=?UTF-8?...?=` header sequences into readable Unicode in place.
- **Save Attachment**: Extract Base64, Quoted-Printable, or text MIME attachments safely to disk without overwriting existing files.
- **Delivery Report**: Turn `Received:` hop headers into a visual Markdown report with relay delay tables and Mermaid flowcharts.
- **Anonymize Email Addresses**: Consistently replace real email addresses, display names, and body mentions with realistic fake identities while keeping MIME structure intact.

## Preview & Settings

- **Email Preview (`Email -> Preview Contents`)**: Right-click any `.eml`, `.mbox`, `.mbx`, `.mboxz`, or `.msg` file (or open **Tools | Email | Preview Contents**) to view a sanitized in-IDE JCEF preview tab with decoded RFC 2047 headers, `cid:` inline images, attachment badges, and remote tracking pixels blocked by default.
- **Settings UI (`Settings | Tools | Email`)**:
  - **Enable hover previews**: Toggle hover previews for timestamps and Base64 blocks (decoded text and inline images).
  - **Allow remote images in preview**: Opt in to loading external HTTP/HTTPS images in the Email preview tab (disabled by default for privacy).
  - **Language Server configuration**: Enable/disable `email-language-server`, configure custom server or `node` executable paths, and pin the auto-downloaded release version.

## Templates

Insert from **Email -> Templates** (right-click or **Tools | Email**) or type any abbreviation in an email file (`.eml`, `.mbox`, `.mbx`, `.mboxz`, `.msg`) and press `Tab` to expand:

- `eml-plain` (**Email: Insert Plain-Text Email**): Plain-text RFC 5322 email (`text/plain; charset="UTF-8"`) with auto-formatted RFC 5322 `Date:`.
- `eml-html` (**Email: Insert HTML Email**): HTML email (`text/html; charset="UTF-8"`) with a ready-to-edit document body.
- `eml-multipart` (**Email: Insert Multipart Email**): `multipart/mixed` email with `multipart/alternative` (plain-text + HTML) and a sample Base64 attachment.

## Packaging & Security

- Works across all JetBrains IDEs based on IntelliJ Platform **2026.1.4+** from a single plugin package.
- Published automatically to JetBrains Marketplace and GitHub Releases via GitHub Actions.
- Zero extra JVM runtime dependencies; `email-language-server.cjs` downloads are strictly verified against published SHA-256 checksums before execution.
