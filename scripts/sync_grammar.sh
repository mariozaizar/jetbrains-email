#!/usr/bin/env bash
set -euo pipefail

# Sync TextMate grammar and language configuration from a GitHub Release of
# mariozaizar/vscode-email into src/main/resources/textmate/email/.
#
# Usage:
#   ./scripts/sync_grammar.sh           # Sync the latest release
#   ./scripts/sync_grammar.sh v1.0.3    # Sync a specific release tag

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
UPSTREAM_REPO="mariozaizar/vscode-email"
TARGET_DIR="${REPO_ROOT}/src/main/resources/textmate/email"

CURL_AUTH_ARGS=()
if [ -n "${GITHUB_TOKEN:-}" ]; then
  CURL_AUTH_ARGS=(-H "Authorization: Bearer ${GITHUB_TOKEN}")
fi

if [ $# -ge 1 ] && [ -n "$1" ]; then
  RAW_VERSION="${1#v}"
  TAG="v${RAW_VERSION}"
else
  TAG="$(
    curl -fsSL \
      -H "Accept: application/vnd.github+json" \
      ${CURL_AUTH_ARGS[@]+"${CURL_AUTH_ARGS[@]}"} \
      "https://api.github.com/repos/${UPSTREAM_REPO}/releases/latest" \
    | python3 -c 'import json, sys; print(json.load(sys.stdin)["tag_name"])'
  )"
  RAW_VERSION="${TAG#v}"
fi

if ! [[ "$TAG" =~ ^v[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z.-]+)?$ ]]; then
  echo "Error: Invalid release tag '${TAG}'. Expected SemVer format (e.g. v1.0.3)." >&2
  exit 1
fi

VSIX="email-${RAW_VERSION}.vsix"
BASE_URL="https://github.com/${UPSTREAM_REPO}/releases/download/${TAG}"

TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

echo "Downloading ${UPSTREAM_REPO}@${TAG} (${VSIX}) and SHA256SUMS.txt..."
curl -fsSL ${CURL_AUTH_ARGS[@]+"${CURL_AUTH_ARGS[@]}"} -o "${TMP_DIR}/${VSIX}" "${BASE_URL}/${VSIX}"
curl -fsSL ${CURL_AUTH_ARGS[@]+"${CURL_AUTH_ARGS[@]}"} -o "${TMP_DIR}/SHA256SUMS.txt" "${BASE_URL}/SHA256SUMS.txt"

echo "Verifying SHA-256 checksum..."
(
  cd "$TMP_DIR"
  grep -E "[[:space:]]${VSIX}\$" SHA256SUMS.txt > SHA256SUMS.vsix.txt
  if [ ! -s SHA256SUMS.vsix.txt ]; then
    echo "Error: ${VSIX} entry not found in SHA256SUMS.txt." >&2
    exit 1
  fi
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum -c SHA256SUMS.vsix.txt
  elif command -v shasum >/dev/null 2>&1; then
    shasum -a 256 -c SHA256SUMS.vsix.txt
  else
    echo "Error: Neither sha256sum nor shasum was found in PATH." >&2
    exit 1
  fi
)

echo "Extracting and validating grammar files..."
python3 - "${TMP_DIR}/${VSIX}" "${TARGET_DIR}" << 'EOF'
import json
import os
import sys
import tempfile
import zipfile

vsix_path, target_dir = sys.argv[1], sys.argv[2]
files = {
    "extension/syntaxes/email.tmLanguage.json": os.path.join(target_dir, "syntaxes", "email.tmLanguage.json"),
    "extension/language-configuration.json": os.path.join(target_dir, "language-configuration.json"),
}

with zipfile.ZipFile(vsix_path, "r") as zf:
    for member, dest in files.items():
        if member not in zf.namelist():
            raise SystemExit(f"Error: Missing expected entry '{member}' in {vsix_path}")
        raw = zf.read(member)
        json.loads(raw.decode("utf-8"))
        os.makedirs(os.path.dirname(dest), exist_ok=True)
        fd, tmp_path = tempfile.mkstemp(prefix=".tm-sync-", dir=os.path.dirname(dest))
        try:
            with os.fdopen(fd, "wb") as out:
                out.write(raw)
            os.replace(tmp_path, dest)
        finally:
            if os.path.exists(tmp_path):
                os.unlink(tmp_path)
EOF

echo "Synced TextMate grammar and language configuration from ${UPSTREAM_REPO}@${TAG}."
