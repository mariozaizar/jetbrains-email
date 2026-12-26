# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.4.1] - 2026-12-26

### Added
- **Automated `email-language-server` Sync Workflow (`.github/workflows/sync-email-language-server.yml`)**: Checks weekly (and via manual dispatch) for new releases of [`mariozaizar/email-language-server`](https://github.com/mariozaizar/email-language-server), verifies the release bundle SHA-256 checksum, updates `EmailConstants.kt`, and opens or updates a Pull Request.

### Changed
- **Default Language Server (`email-language-server@v0.4.1`)**: Bumped `DEFAULT_SERVER_VERSION` from `v0.1.0` to `v0.4.1` and added a pinned `DEFAULT_SERVER_SHA256` digest in `EmailConstants.kt` so default downloads are verified against a committed checksum without trusting remote `.sha256` files alone.

## [0.4.0] - 2026-12-25

### Added
- Native **Email** right-click and **Tools | Email** submenu matching `vscode-email` (`Preview Contents`, `Save Attachment`, `See Delivery Report`, `Anonymize Email Addresses`, `Base64`, `Quoted-Printable`, `Encoded-Words`, and `Templates`).
- Sanitized in-IDE JCEF email preview (`Email -> Preview Contents` in the editor context menu and **Tools | Email**) with decoded RFC 2047 headers, `cid:` inline images, attachment badges, and remote tracking images blocked by default.
- IDE Settings page under **Settings | Tools | Email** (`EmailSettingsConfigurable` / `EmailSettingsState`) to toggle hover previews, allow/block remote preview images, enable/disable `email-language-server`, and configure custom server path, Node.js path, and release version pinning.
- Unit tests for `EmailPreviewRenderer` (HTML sanitization, remote image blocking, `cid:` resolution, attachments) and settings-based LSP resolution precedence.

## [0.3.0] - 2026-12-25

### Added
- Built-in email Templates (`eml-plain`, `eml-html`, `eml-multipart`) scoped to email files (`.eml`, `.mbox`, `.mbx`, `.mboxz`, `.msg`) via `EmailTemplateContextType` and `liveTemplates/Email.xml`, with auto-formatted RFC 5322 `Date:` values.
- Unit tests validating `EmailConstants.isEmailFileName` and the bundled Templates XML definition.

## [0.2.0] - 2026-12-24

### Changed
- Migrated native LSP integration to the IntelliJ Platform 2026.1.4+ client API (`LspIntegrationProvider`, `LspClientStarter`, `ProjectWideLspClientDescriptor`, and `platform.lsp.integrationProvider`), resolving all 7 deprecated API warnings reported by IntelliJ Plugin Verifier on 2026.1.5+, 2026.2, and 2026.3.
- Updated minimum supported platform build to `261.26222` (IntelliJ Platform 2026.1.4+) and build SDK target to `2026.1.5`.

## [0.1.0] - 2026-12-23

### Added
- Initial JetBrains IntelliJ Platform plugin targeting RubyMine and all IntelliJ Platform 2025.2+ IDEs.
- Bundled TextMate grammar (`EmailTextMateBundleProvider`) synced from `mariozaizar/vscode-email` for `.eml`, `.mbox`, `.mbx`, `.mboxz`, and `.msg` files.
- Native IntelliJ Platform LSP integration (`com.intellij.modules.lsp`) launching `mariozaizar/email-language-server` via `EMAIL_LANGUAGE_SERVER_PATH`, `PATH`, or SHA-256-verified GitHub Release auto-download.
- Light and dark 40×40 SVG JetBrains Marketplace icons (`pluginIcon.svg`, `pluginIcon_dark.svg`).
- Unit tests for language server resolution, SHA-256 verification, and TextMate bundle extraction.
- GitHub Actions CI (`check`, `buildPlugin`, `verifyPlugin`) and automated release/Marketplace publishing workflows.

[Unreleased]: https://github.com/mariozaizar/jetbrains-email/compare/v0.4.1...HEAD
[0.4.1]: https://github.com/mariozaizar/jetbrains-email/compare/v0.4.0...v0.4.1
[0.4.0]: https://github.com/mariozaizar/jetbrains-email/compare/v0.3.0...v0.4.0
[0.3.0]: https://github.com/mariozaizar/jetbrains-email/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/mariozaizar/jetbrains-email/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/mariozaizar/jetbrains-email/releases/tag/v0.1.0
