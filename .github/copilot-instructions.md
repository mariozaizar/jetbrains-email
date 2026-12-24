# GitHub Copilot Instructions

These instructions guide GitHub Copilot (Workspace, IDE chat, code completion, and PR reviews) for `jetbrains-email`.

For complete operational details, test commands, and architectural constraints, refer to [AGENTS.md](../AGENTS.md).

## Key Conventions

1. **Thin Plugin Architecture**:
   - Keep `jetbrains-email` thin and zero-extra-runtime-dependency (JDK 21 + IntelliJ Platform APIs only).
   - Let `EmailTextMateBundleProvider` own lexical syntax highlighting and attach `EmailLspServerSupportProvider` by `VirtualFile.extension`. Do not register a conflicting custom `SyntaxHighlighter` or `Lexer`.

2. **Security & Supply Chain**:
   - Always verify SHA-256 checksums before accepting downloaded `email-language-server.cjs` release assets.
   - Treat all email headers, HTML payloads, and filenames as untrusted input.

3. **Code Style & Formatting**:
   - Kotlin, Gradle Kotlin DSL, XML, SVG: 4-space indentation, UTF-8, Unix `LF` line endings.
   - JSON, YAML, Markdown, Shell: 2-space indentation, UTF-8, Unix `LF` line endings.

4. **PR & Versioning Guidelines**:
   - Never push commits directly to `main` or merge PRs into `main`; all work must be submitted through a feature branch PR and merged by a human maintainer.
   - Stage SemVer bumps in `gradle.properties` and `CHANGELOG.md` when preparing a release PR.
