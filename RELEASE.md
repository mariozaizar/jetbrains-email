# Release Process

This plugin follows [Semantic Versioning (SemVer)](https://semver.org/). Releases are built in GitHub Actions (`.github/workflows/release.yml`), attached as `jetbrains-email-X.Y.Z.zip` on GitHub Releases, and optionally signed and published to the [JetBrains Marketplace](https://plugins.jetbrains.com/).

## External Pull Requests

1. **Merge Cleanly**: Review and merge external PRs directly into `main` without requiring contributors to edit `CHANGELOG.md` or version fields.
2. **Curate the Release**: Follow up with a release preparation PR that bumps `version` in `gradle.properties` and updates `CHANGELOG.md` (with contributor credit).

## Pre-Release Checklist

1. **Bump `version` in `gradle.properties`**: Follow SemVer (`patch` for bug fixes/docs, `minor` for new backwards-compatible features, `major` for breaking changes).
2. **Update `CHANGELOG.md`**: Move unreleased entries into a new `## [X.Y.Z] - YYYY-MM-DD` section and update the comparison links at the bottom.
3. **Verify Checks**:
   - Run `./gradlew check`, `./gradlew buildPlugin`, and `./gradlew verifyPlugin` cleanly.
   - Smoke-test the packaged `.zip` in RubyMine or IntelliJ IDEA across light and dark color schemes.
4. **Publish**:
   - Merge the release PR into `main`. `.github/workflows/release.yml` automatically:
     - Builds and tests the plugin (`./gradlew check buildPlugin`).
     - Tags `vX.Y.Z` and attaches `build/distributions/jetbrains-email-*.zip` to the GitHub Release.
     - Signs and publishes to JetBrains Marketplace (`./gradlew publishPlugin`) when `PUBLISH_TOKEN`, `CERTIFICATE_CHAIN`, `PRIVATE_KEY`, and `PRIVATE_KEY_PASSWORD` secrets are configured.
   - *Note*: JetBrains Marketplace requires the very first release (`v0.1.0`) to be uploaded manually at [plugins.jetbrains.com](https://plugins.jetbrains.com/) to register the plugin ID before automated `publishPlugin` uploads can run.
