#!/usr/bin/env bash
set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PLUGIN_DIR_NAME="jetbrains-email"
LINK_TARGET="$REPO_ROOT/build/dev-link/$PLUGIN_DIR_NAME"

ACTION="link"
IDE_FILTER=""
SKIP_BUILD=0

usage() {
  cat <<'EOF'
Usage: ./scripts/link_jetbrains.sh [options]

Build and symlink jetbrains-email into locally installed JetBrains IDEs
(RubyMine, IntelliJ IDEA, WebStorm, PyCharm, GoLand, Rider, PhpStorm, CLion).

Options:
  link              Build and link the plugin into detected JetBrains IDEs (default)
  --unlink, unlink  Remove dev symlinks from detected JetBrains IDEs
  --status, status  Show detected JetBrains IDEs and link status
  --ide <name>      Filter by IDE directory prefix (e.g. RubyMine, IntelliJIdea, WebStorm)
  --skip-build      Skip running './gradlew buildPlugin' before linking
  -h, --help        Show this help message

Examples:
  ./scripts/link_jetbrains.sh                      # Build & link into all detected JetBrains IDEs
  ./scripts/link_jetbrains.sh --ide RubyMine       # Build & link into RubyMine only
  ./scripts/link_jetbrains.sh --status             # Inspect current link status
  ./scripts/link_jetbrains.sh --unlink             # Remove all dev symlinks
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    link)
      ACTION="link"
      ;;
    unlink|--unlink)
      ACTION="unlink"
      ;;
    status|--status)
      ACTION="status"
      ;;
    --ide)
      if [[ $# -lt 2 ]]; then
        echo "Error: --ide requires a value (e.g. RubyMine)" >&2
        exit 1
      fi
      IDE_FILTER="$2"
      shift
      ;;
    --skip-build)
      SKIP_BUILD=1
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Error: Unknown option '$1'" >&2
      echo >&2
      usage >&2
      exit 1
      ;;
  esac
  shift
done

resolve_jetbrains_base_dir() {
  case "$(uname -s)" in
    Darwin*)
      echo "$HOME/Library/Application Support/JetBrains"
      ;;
    Linux*)
      echo "${XDG_DATA_HOME:-$HOME/.local/share}/JetBrains"
      ;;
    MINGW*|MSYS*|CYGWIN*)
      echo "${APPDATA:-$HOME/AppData/Roaming}/JetBrains"
      ;;
    *)
      echo "Error: Unsupported OS: $(uname -s)" >&2
      exit 1
      ;;
  esac
}

resolve_java_home() {
  if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]]; then
    return 0
  fi

  local candidates=(
    "/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
    "/usr/local/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home"
  )
  for candidate in "${candidates[@]}"; do
    if [[ -x "$candidate/bin/java" ]]; then
      export JAVA_HOME="$candidate"
      return 0
    fi
  done

  if [[ -x "/usr/libexec/java_home" ]]; then
    local detected
    detected="$(/usr/libexec/java_home -v 21 2>/dev/null || true)"
    if [[ -n "$detected" && -x "$detected/bin/java" ]]; then
      export JAVA_HOME="$detected"
      return 0
    fi
  fi
}

collect_ide_dirs() {
  local base_dir="$1"
  local dirs=()
  if [[ ! -d "$base_dir" ]]; then
    return 0
  fi

  local known_prefixes=(
    "RubyMine"
    "IntelliJIdea"
    "IdeaIC"
    "WebStorm"
    "PyCharm"
    "PyCharmCE"
    "GoLand"
    "Rider"
    "PhpStorm"
    "CLion"
    "DataGrip"
  )

  shopt -s nullglob
  for entry in "$base_dir"/*; do
    [[ -d "$entry" ]] || continue
    local name
    name="$(basename "$entry")"

    if [[ -n "$IDE_FILTER" ]]; then
      if [[ "$name" == "$IDE_FILTER"* ]]; then
        dirs+=("$entry")
      fi
      continue
    fi

    for prefix in "${known_prefixes[@]}"; do
      if [[ "$name" == "$prefix"* ]]; then
        dirs+=("$entry")
        break
      fi
    done
  done
  shopt -u nullglob

  if [[ ${#dirs[@]} -gt 0 ]]; then
    printf '%s\n' "${dirs[@]}" | sort
  fi
}

build_and_unpack() {
  cd "$REPO_ROOT"
  if [[ "$SKIP_BUILD" -eq 0 ]]; then
    resolve_java_home
    echo "Building jetbrains-email plugin..."
    ./gradlew buildPlugin --no-daemon
  fi

  shopt -s nullglob
  local zips=("$REPO_ROOT"/build/distributions/jetbrains-email-*.zip)
  shopt -u nullglob
  if [[ ${#zips[@]} -eq 0 ]]; then
    echo "Error: No built plugin ZIP found in build/distributions/. Run without --skip-build." >&2
    exit 1
  fi

  local latest_zip="${zips[${#zips[@]}-1]}"
  rm -rf "$REPO_ROOT/build/dev-link"
  mkdir -p "$REPO_ROOT/build/dev-link"
  unzip -q -o "$latest_zip" -d "$REPO_ROOT/build/dev-link"

  if [[ ! -d "$LINK_TARGET" ]]; then
    echo "Error: Expected unpacked plugin directory at $LINK_TARGET" >&2
    exit 1
  fi
}

BASE_DIR="$(resolve_jetbrains_base_dir)"
IDE_DIRS=()
while IFS= read -r dir; do
  [[ -n "$dir" ]] && IDE_DIRS+=("$dir")
done < <(collect_ide_dirs "$BASE_DIR")

case "$ACTION" in
  status)
    echo "JetBrains plugins base: $BASE_DIR"
    if [[ ${#IDE_DIRS[@]} -eq 0 ]]; then
      echo "No matching JetBrains IDE config directories found."
      exit 0
    fi
    for ide_dir in "${IDE_DIRS[@]}"; do
      local_name="$(basename "$ide_dir")"
      dest="$ide_dir/plugins/$PLUGIN_DIR_NAME"
      if [[ -L "$dest" ]]; then
        echo "  [LINKED]    $local_name -> $(readlink "$dest")"
      elif [[ -d "$dest" ]]; then
        echo "  [INSTALLED] $local_name ($dest)"
      else
        echo "  [NONE]      $local_name"
      fi
    done
    ;;

  link)
    build_and_unpack
    if [[ ${#IDE_DIRS[@]} -eq 0 ]]; then
      echo "No JetBrains IDE directories found under: $BASE_DIR"
      echo "Unpacked plugin is ready at: $LINK_TARGET"
      echo "Or install the ZIP directly via Settings | Plugins | Install Plugin from Disk..."
      exit 0
    fi
    for ide_dir in "${IDE_DIRS[@]}"; do
      plugins_dir="$ide_dir/plugins"
      dest="$plugins_dir/$PLUGIN_DIR_NAME"
      mkdir -p "$plugins_dir"
      if [[ -e "$dest" && ! -L "$dest" ]]; then
        echo "Skipping $(basename "$ide_dir"): $dest exists and is not a symlink (uninstall Marketplace copy first)."
        continue
      fi
      ln -sfn "$LINK_TARGET" "$dest"
      echo "Linked $(basename "$ide_dir") -> $LINK_TARGET"
    done
    echo "Done! Restart your JetBrains IDE to load the updated plugin."
    ;;

  unlink)
    if [[ ${#IDE_DIRS[@]} -eq 0 ]]; then
      echo "No matching JetBrains IDE directories found under: $BASE_DIR"
      exit 0
    fi
    for ide_dir in "${IDE_DIRS[@]}"; do
      dest="$ide_dir/plugins/$PLUGIN_DIR_NAME"
      if [[ -L "$dest" ]]; then
        rm "$dest"
        echo "Unlinked $(basename "$ide_dir")"
      fi
    done
    echo "Done! Restart your JetBrains IDE to complete unlinking."
    ;;
esac
