# jetbrains-email

![jetbrains-email](https://raw.githubusercontent.com/mariozaizar/jetbrains-email/main/docs/images/social.png)

RFC 5322, MIME, and MBOX email language support for **RubyMine**, **IntelliJ IDEA**, **WebStorm**, **PyCharm**, **GoLand**, **Rider**, **PhpStorm**, and other JetBrains IDEs.

## Features

- Syntax highlighting for `.eml`, `.mbox`, `.mbx`, `.mboxz`, and `.msg` files.
- Structure view, breadcrumbs, and smart code folding.
- Hover previews for timestamps, encoded headers, and Base64 blocks.
- Sanitized in-IDE email preview (`Email -> Preview Contents`).
- In-place Base64, Quoted-Printable, and RFC 2047 decode/encode actions.
- Safe attachment extraction.
- Visual Markdown + Mermaid delivery hop reports.
- Consistent email address and display-name anonymization.
- Built-in email templates for Plain-Text, HTML, and Multipart messages.
- Configurable settings under **Settings | Tools | Email**.

See **[FEATURES.md](FEATURES.md)** for the full feature overview.

## Screenshots

![JetBrains IDE in dark mode](https://raw.githubusercontent.com/mariozaizar/jetbrains-email/main/docs/images/dark.png)

![JetBrains IDE in light mode](https://raw.githubusercontent.com/mariozaizar/jetbrains-email/main/docs/images/light.png)

## Installation

Install **Email** (`io.github.mariozaizar.email`) from **[JetBrains Marketplace](https://plugins.jetbrains.com/plugin/37689-email)** (Settings | Plugins | Marketplace), or download the pre-built `.zip` from **[GitHub Releases](https://github.com/mariozaizar/jetbrains-email/releases/latest)** and use **Install Plugin from Disk...**.

Requires IntelliJ Platform **2026.1.4+** (build `261.26222+`) and **Node.js 20+** for `email-language-server`.

For local development (`./gradlew runIde`) and custom `email-language-server` path configuration, see **[INSTALL.md](INSTALL.md)**.

## References

- **Website**: [mariozaizar.github.io/jetbrains-email](https://mariozaizar.github.io/jetbrains-email/)
- **Documentation**:
  - [FEATURES.md](FEATURES.md)
  - [TODO.md](TODO.md)
  - [INSTALL.md](INSTALL.md)
  - [CHANGELOG.md](CHANGELOG.md)
  - [CONTRIBUTING.md](CONTRIBUTING.md)
  - [RELEASE.md](RELEASE.md)
- **Community & Policies**:
  - [ACCESSIBILITY.md](ACCESSIBILITY.md)
  - [SECURITY.md](SECURITY.md)
  - [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)
  - [LICENSE](LICENSE)
- **Sibling Packages**:
  - [email-language-server](https://github.com/mariozaizar/email-language-server) *(Editor-agnostic LSP & MCP server)*
  - [vscode-email](https://github.com/mariozaizar/vscode-email) *(Visual Studio Code & Open VSX)*
  - [zed-email](https://github.com/mariozaizar/zed-email) *(Zed)*
  - [email.sublime-syntax](https://github.com/mariozaizar/email.sublime-syntax) *(Sublime Text 4 & bat)*
  - [eml-tmLanguage](https://github.com/mariozaizar/eml-tmLanguage) *(Sublime Text 3 & TextMate 2)*
  - [language-eml](https://github.com/mariozaizar/language-eml) *(Pulsar & Atom)*
  - [emails](https://github.com/mariozaizar/emails) *(Shared test fixture corpus)*
