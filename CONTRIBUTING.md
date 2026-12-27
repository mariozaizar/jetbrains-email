# Contributing

Thank you for considering contributing to `jetbrains-email`!

## Development Setup

1. Clone the repository and create a feature branch from `main`:
   ```bash
   git clone https://github.com/mariozaizar/jetbrains-email.git
   cd jetbrains-email
   git checkout -b feat/your-change
   ```
2. Ensure **JDK 21** and **Node.js 20+** are installed, then build and run tests:
   ```bash
   ./gradlew check
   ./gradlew buildPlugin
   ```
3. Launch a sandboxed JetBrains IDE instance with the plugin preloaded, or link into your local RubyMine installation:
   ```bash
   ./gradlew runIde
   ./gradlew runIde -Pide=rubymine
   ./scripts/link_jetbrains.sh --ide RubyMine
   ```
4. Verify plugin compatibility across JetBrains IDEs:
   ```bash
   ./gradlew verifyPlugin
   ```

## Upstream Grammar & Language Server

`jetbrains-email` is intentionally a thin IntelliJ Platform wrapper:

- **Syntax Grammar**: Bundled from [`mariozaizar/vscode-email`](https://github.com/mariozaizar/vscode-email) (`syntaxes/email.tmLanguage.json` and `language-configuration.json`). Contribute grammar fixes upstream there and sync them here.
- **Language Server**: Powered by [`mariozaizar/email-language-server`](https://github.com/mariozaizar/email-language-server). Contribute LSP hover, folding, outline, decode, attachment, delivery report, and anonymization enhancements upstream there.

## Code of Conduct

This project adheres to the Contributor Covenant Code of Conduct. By participating, you are expected to uphold this code. Please review [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) for details.

## AI Contribution Policy

AI-assisted contributions are welcome when backed by human review, local verification, and human communication; unattended automated pull requests are not permitted. See [AI_POLICY.md](AI_POLICY.md) and [AGENTS.md](AGENTS.md) for details.

## Security Vulnerabilities

If you discover a potential security vulnerability, please do not open a public issue. Refer to our [Security Policy](SECURITY.md) for instructions on confidential disclosure.

## Submitting Pull Requests

1. Create a feature branch from `main`.
2. Keep PRs focused on a single change or fix.
3. Add or update unit tests under `src/test/kotlin/` for any plugin changes.
4. Attach **before / after screenshots** illustrating visual highlighting or UI changes.
5. Follow the [Pull Request Template](.github/PULL_REQUEST_TEMPLATE.md).

## Release Process

For versioning conventions, changelog management, and JetBrains Marketplace publishing, see [RELEASE.md](RELEASE.md).

## References

- [RFC 5322: Internet Message Format](https://datatracker.ietf.org/doc/html/rfc5322)
- [RFC 2045: MIME Part One](https://datatracker.ietf.org/doc/html/rfc2045)
- [RFC 2047: MIME Message Header Extensions for Non-ASCII Text](https://datatracker.ietf.org/doc/html/rfc2047)
- [IntelliJ Platform Plugin SDK](https://plugins.jetbrains.com/docs/intellij/welcome.html)
- [IntelliJ Platform LSP API](https://plugins.jetbrains.com/docs/intellij/language-server-protocol.html)
