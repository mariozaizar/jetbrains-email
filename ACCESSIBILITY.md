# Accessibility

`jetbrains-email` is committed to providing an accessible, inclusive experience for all users and contributors, following [GitHub's accessibility best practices](https://accessibility.github.com/) and [WCAG 2.1](https://www.w3.org/TR/WCAG21/) principles wherever applicable to a JetBrains IntelliJ Platform plugin.

## Accessibility in JetBrains IDEs

- **Color Scheme & High-Contrast Independence**: All syntax highlighting uses standard TextMate scope names via JetBrains' bundled TextMate engine rather than hardcoded foreground or background colors. Your chosen light, dark, high-contrast, or color-vision-friendly IDE color scheme always controls contrast and legibility.
- **Full Keyboard Operability**: Core navigation, folding, and inspection workflows work without a pointer:
  - Navigate message structure with **File Structure** (`Cmd+F12` / `Ctrl+F12`) and the **Structure** tool window.
  - Fold and unfold headers, MIME parts, and Base64 blocks via standard folding shortcuts (`Cmd+-` / `Ctrl+-` and `Cmd++` / `Ctrl++`).
  - Trigger LSP code actions and quick-fixes via **Show Context Actions** (`Option+Enter` / `Alt+Enter`).
  - Inspect hover documentation via **Quick Documentation** (`F1` / `Ctrl+Q`).
- **No Motion or Flashing**: Highlighting is static and hover popups appear only on explicit user interaction, with no animations or auto-refreshing elements.
- **Safe, Readable Hover Content**: Hover previews from `email-language-server` sanitize untrusted HTML and Markdown so content renders cleanly across light, dark, and high-contrast themes.

## Documentation Accessibility

- Repository documentation is written in clean, semantic Markdown with logical heading hierarchies (`#`, `##`, `###`) for screen readers and keyboard navigation.
- Images and SVG assets include descriptive `alt` text.

## Feedback & Reporting Accessibility Issues

If you encounter an accessibility barrier—such as poor contrast in hover popups, missing keyboard alternatives, unclear documentation structure, or missing alt text—please let us know:

- Open an issue using our [Bug report](https://github.com/mariozaizar/jetbrains-email/issues/new?template=bug_report.yml) or [Feature request](https://github.com/mariozaizar/jetbrains-email/issues/new?template=feature_request.yml) form.
- Include your operating system, JetBrains IDE & build version, active color scheme, and any assistive technology you use so we can reproduce and address the issue accurately.
