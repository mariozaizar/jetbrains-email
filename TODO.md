# TODO

Planned enhancements for future releases of `jetbrains-email`:

- [ ] **JCEF Email Preview Tab**: Side-by-side sanitized HTML & plain-text email preview pane (blocking scripts and remote tracking pixels by default).
- [ ] **Settings UI**: IDE Settings page under **Tools | Email** to configure custom `node` and `email-language-server` paths, plus LSP version pinning.
- [ ] **Plugin Signing Certificate**: Generate an X.509 signing certificate (`chain.crt` / `private.pem`) and add `CERTIFICATE_CHAIN`, `PRIVATE_KEY`, and `PRIVATE_KEY_PASSWORD` secrets to GitHub Actions for self-signed plugin uploads.
