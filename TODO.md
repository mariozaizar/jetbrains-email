# TODO

Planned enhancements for future releases of `jetbrains-email`:

- [ ] **JCEF Email Preview Tab**: Side-by-side sanitized HTML & plain-text email preview pane (blocking scripts and remote tracking pixels by default).
- [ ] **Live Templates**: Built-in JetBrains Live Templates for Plain-Text, HTML, and Multipart `.eml` authoring.
- [ ] **Settings UI**: IDE Settings page under **Tools | Email** to configure custom `node` and `email-language-server` paths, plus LSP version pinning.
- [x] **Grammar Sync Automation**: Scheduled workflow to sync `syntaxes/email.tmLanguage.json` and `language-configuration.json` from `mariozaizar/vscode-email`.
- [x] **RubyMine / IntelliJ Screenshots**: Capture light and dark JetBrains IDE screenshots for `README.md` and `docs/`.
- [ ] **Automated JetBrains Marketplace Publishing**: Once [plugin 37689-email](https://plugins.jetbrains.com/plugin/37689-email) is approved, generate a Permanent Token and signing certificate (`chain.crt` / `private.pem`) and add `PUBLISH_TOKEN`, `CERTIFICATE_CHAIN`, `PRIVATE_KEY`, and `PRIVATE_KEY_PASSWORD` to GitHub Actions secrets so `.github/workflows/release.yml` publishes future releases automatically.
