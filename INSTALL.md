# Installation

## Requirements

- A JetBrains IDE based on **IntelliJ Platform 2026.1.4+** (build `261.26222+`), including **RubyMine**, **IntelliJ IDEA**, **WebStorm**, **PyCharm**, **GoLand**, **Rider**, **PhpStorm**, or **CLion**.
- **Node.js 20+** available on `PATH` (or configured via `NODE_BINARY`) to run `email-language-server`.

## JetBrains Marketplace

Install directly from **[JetBrains Marketplace](https://plugins.jetbrains.com/plugin/37689-email)**, or from inside your IDE:

1. Open **Settings / Preferences | Plugins | Marketplace** in RubyMine or any JetBrains IDE.
2. Search for **Email** (`io.github.mariozaizar.email`) and click **Install**.
3. Restart the IDE if prompted.

## Installing from Disk (GitHub Releases)

Pre-built `jetbrains-email-X.Y.Z.zip` packages are attached to every release on **[GitHub Releases](https://github.com/mariozaizar/jetbrains-email/releases/latest)**:

1. Download `jetbrains-email-X.Y.Z.zip`.
2. In RubyMine (or any JetBrains IDE), open **Settings / Preferences | Plugins**.
3. Click the **Gear Icon** → **Install Plugin from Disk...** and select the downloaded `.zip` file.

## Local Development Installation

1. Clone this repository:
   ```bash
   git clone https://github.com/mariozaizar/jetbrains-email.git
   cd jetbrains-email
   ```
2. Build the plugin ZIP and run tests:
   ```bash
   ./gradlew check buildPlugin
   ```
3. Test locally using any of these options:
   - **Link into your installed RubyMine / JetBrains IDEs**:
     ```bash
     ./scripts/link_jetbrains.sh                # Link into all detected JetBrains IDEs
     ./scripts/link_jetbrains.sh --ide RubyMine # Link into RubyMine only
     ./scripts/link_jetbrains.sh --status       # Check link status
     ./scripts/link_jetbrains.sh --unlink       # Remove dev symlinks
     ```
     *(Restart the IDE after linking or unlinking.)*
   - **Launch a sandboxed IDE via Gradle**:
     ```bash
     ./gradlew runIde                                         # Sandboxed IntelliJ IDEA
     ./gradlew runIde -Pide=rubymine                          # Sandboxed RubyMine
     ./gradlew runIde -PlocalIdePath=/Applications/RubyMine.app
     ```
   - **Install from Disk**: Select `build/distributions/jetbrains-email-*.zip` via **Settings | Plugins | Gear Icon | Install Plugin from Disk...**.

## Customizing `email-language-server` Resolution

By default, the plugin resolves `email-language-server` in this order:

1. `EMAIL_LANGUAGE_SERVER_PATH` environment variable (path to a local `email-language-server.cjs` or executable)
2. `email-language-server` executable on `PATH`
3. Auto-downloaded release bundle cached at `~/.cache/email-language-server/<version>/email-language-server.cjs` (SHA-256 verified)
