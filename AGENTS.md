# AGENTS.md

This document provides operational context, technical constraints, testing protocols, and contribution rules for AI coding agents working in `jetbrains-email`.

## Project Overview

`jetbrains-email` is a thin [JetBrains IntelliJ Platform](https://plugins.jetbrains.com/) plugin providing RFC 5322, MIME, and MBOX email support across RubyMine, IntelliJ IDEA, WebStorm, PyCharm, GoLand, Rider, and other JetBrains IDEs.

The grammar and LSP server live in their own standalone repositories:
- **[`mariozaizar/vscode-email`](https://github.com/mariozaizar/vscode-email)**: Source of the bundled TextMate grammar (`syntaxes/email.tmLanguage.json`) and `language-configuration.json`.
- **[`mariozaizar/email-language-server`](https://github.com/mariozaizar/email-language-server)**: Zero-runtime-dependency TypeScript/Node.js LSP server (`email-language-server.cjs` downloaded from GitHub Releases and SHA-256 verified).

### Key Components

- `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`: IntelliJ Platform Gradle Plugin 2.x build, JDK 21 toolchain, signing, publishing, and Plugin Verifier configuration.
- `src/main/resources/META-INF/plugin.xml`: Main plugin descriptor (`id: io.github.mariozaizar.email`), depending on `com.intellij.modules.platform`, `org.jetbrains.plugins.textmate`, and optionally `com.intellij.modules.lsp` (`email-lsp.xml`).
- `src/main/resources/META-INF/pluginIcon.svg` & `pluginIcon_dark.svg`: 40×40 SVG JetBrains Marketplace icons.
- `src/main/resources/textmate/email/`: Bundled VS Code-format TextMate grammar (`package.json`, `language-configuration.json`, `syntaxes/email.tmLanguage.json`).
- `src/main/kotlin/io/github/mariozaizar/email/`:
  - `EmailConstants.kt`: Plugin ID, supported file extensions (`eml`, `mbox`, `mbx`, `mboxz`, `msg`), and release constants.
  - `EmailTextMateBundleProvider.kt`: `TextMateBundleProvider` that extracts the bundled grammar into IntelliJ's system cache.
  - `lsp/EmailLanguageServerResolver.kt`: Zero-dependency resolver (`EMAIL_LANGUAGE_SERVER_PATH` → `PATH` → SHA-256-verified GitHub Release cache).
  - `lsp/EmailLspServerSupportProvider.kt` & `lsp/EmailLspServerDescriptor.kt`: Native IntelliJ Platform LSP API integration.
- `docs/`: Zero-dependency GitHub Pages promotional landing page (`https://mariozaizar.github.io/jetbrains-email/`).
- `.github/`: Issue forms, PR template, `CODEOWNERS`, `FUNDING.yml`, Dependabot, CodeQL (`java-kotlin` & `actions`), CI, and automated release workflow.

### Technical Constraints & Verification

- Keep the plugin thin and zero-extra-runtime-dependency (JDK 21 + IntelliJ Platform APIs only).
- Do not register a custom `SyntaxHighlighter` or `Lexer` alongside `TextMateBundleProvider` (let TextMate own lexical highlighting and attach LSP by `VirtualFile.extension`).
- Always verify SHA-256 checksums before accepting downloaded `email-language-server.cjs` release assets.
- Verify changes with:
  ```bash
  ./gradlew check buildPlugin verifyPlugin
  ```

## Pull Request & Contribution Rules

- **AI Contribution Policy**: All AI-assisted contributions must follow [AI_POLICY.md](AI_POLICY.md) (human accountability, local verification, human communication, and no unattended bot submissions).
- **Branch Protection & Direct Pushes**: AI agents must **never** push commits directly to the default branch (`main`). All work must be developed on a dedicated feature or topic branch and submitted via a Pull Request.
- **No Self-Merging**: AI agents must **never** merge Pull Requests into `main`. Merging is reserved for human maintainers, as merging to `main` automatically triggers `.github/workflows/release.yml`.
- **Focused Scope**: Keep changes focused on a single feature, fix, or enhancement.
- **Changelog & Full Release Preparation**:
  - Propose the appropriate [Semantic Versioning](https://semver.org/) bump in `gradle.properties` and `CHANGELOG.md` (with today's date in `YYYY-MM-DD` and updated comparison links).
- **Security**: Never file public issues or PRs for security vulnerabilities. Refer to `SECURITY.md` for private disclosure via GitHub Security Advisories.
