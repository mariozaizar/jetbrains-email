# Security Policy

The maintainers of `jetbrains-email` take the security of this project seriously. This document outlines our supported versions, vulnerability scope, and coordinated disclosure process.

## Supported Versions

Security fixes and regular updates are provided for the latest release line.

| Version | Supported          | Notes                                              |
| ------- | ------------------ | -------------------------------------------------- |
| `0.x`   | :white_check_mark: | Active initial development line (JetBrains plugin) |

## Reporting a Vulnerability

**Please do not report security vulnerabilities via public GitHub issues, discussions, or pull requests.**

Please submit vulnerability reports confidentially through GitHub's [Private Vulnerability Reporting](https://github.com/mariozaizar/jetbrains-email/security/advisories/new):

1. Navigate to the **Security** tab of the repository on GitHub.
2. Select **Advisories** from the left-hand menu.
3. Click **Report a vulnerability** to open a private disclosure draft.

## Scope

### In Scope
- Integrity or SHA-256 verification bypasses when downloading or caching `email-language-server.cjs`
- Command injection or unsafe process invocation in LSP startup
- Unsafe file extraction or path traversal when unpacking bundled TextMate resources
- Supply-chain or permission issues in repository GitHub Actions workflows

### Out of Scope
- Vulnerabilities in JetBrains IDEs themselves or third-party plugins (please report those directly to JetBrains or the respective maintainers)
- Parser/LSP vulnerabilities in `email-language-server` (please report via [`mariozaizar/email-language-server` Security Advisories](https://github.com/mariozaizar/email-language-server/security/advisories/new))

## What to Include in Your Report

To help us reproduce and resolve the issue quickly, please include:

- **Type of vulnerability**: e.g., checksum verification bypass, command injection, or workflow issue.
- **Proof of Concept**: Minimal steps or sanitized `.eml` file to reproduce.
- **Environment**: Operating system (macOS, Linux, Windows), JetBrains IDE & build version, plugin version, and Node.js version.
- **Impact**: A brief description of what an attacker could achieve.
- **Suggested Fix**: Any proposed patch or mitigation, if known.

## Response Process & Coordinated Disclosure

1. **Initial Acknowledgment**: We will acknowledge receipt of your report within **48 hours**.
2. **Investigation & Triage**: We will validate the report, assess severity, and share an initial response within **5 business days**.
3. **Remediation**: Confirmed vulnerabilities are fixed in a private security advisory branch.
4. **Coordinated Disclosure**: We follow a standard **90-day** coordinated disclosure window. Once a fix is released, we will publish a GitHub Security Advisory crediting the reporter unless anonymity is requested.

## Safe Harbor

We support good-faith security research conducted in accordance with this policy. If you make a genuine effort to avoid privacy violations, data destruction, and service disruption while reporting vulnerabilities responsibly, we will not pursue legal action against you for your research on this repository.
