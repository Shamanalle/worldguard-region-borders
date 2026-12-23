#!/usr/bin/env bash
# Prints release notes for one version from CHANGELOG.md (supports "## X.Y.Z" and "## [X.Y.Z]"),
# followed by pointers to the version/file tables in README.md and README.ru.md.
# Usage: release-notes.sh <version or tag>, e.g. 1.3.1 or v1.3.1.
set -euo pipefail

version="${1#v}"
changelog="$(dirname "$0")/../../CHANGELOG.md"

section="$(awk -v v="$version" '
  $0 == "## " v || index($0, "## " v " ") == 1 || index($0, "## [" v "]") == 1 { found = 1; next }
  found && /^## / { exit }
  found { print }
' "$changelog")"

if [ -z "$(printf '%s' "$section" | tr -d '[:space:]')" ]; then
  echo "CHANGELOG.md has no section for ${version}" >&2
  exit 1
fi

printf '%s\n\n---\n\n' "$section"
cat <<NOTES
**Which file do I need?** See [Versions and files](https://github.com/Shamanalle/worldguard-region-borders/blob/v${version}/README.md#versions-and-files) in the README.

**Какой файл нужен?** См. раздел [Версии и файлы](https://github.com/Shamanalle/worldguard-region-borders/blob/v${version}/README.ru.md#версии-и-файлы) в README.
NOTES
