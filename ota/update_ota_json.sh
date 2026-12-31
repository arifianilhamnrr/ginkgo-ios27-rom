#!/usr/bin/env bash
set -euo pipefail

# Usage:
#   ./ota/update_ota_json.sh <zip_file> <release_tag> [github_owner] [github_repo]
# Example:
#   ./ota/update_ota_json.sh out/target/product/ginkgo/Glass27-1.1-ginkgo.zip v1.1

if [[ $# -lt 2 ]]; then
  echo "Usage: $0 <rom_zip_path> <release_tag> [owner] [repo]"
  exit 1
fi

ZIP_PATH="$1"
TAG="$2"
OWNER="${3:-arifianilhamnrr}"
REPO="${4:-ginkgo-ios27-rom}"

if [[ ! -f "$ZIP_PATH" ]]; then
  echo "Error: ZIP file not found: $ZIP_PATH"
  exit 1
fi

FILENAME="$(basename "$ZIP_PATH")"
SIZE="$(stat -c%s "$ZIP_PATH")"
SHA256="$(sha256sum "$ZIP_PATH" | awk '{print $1}')"
DATETIME="$(date +%s)"
URL="https://github.com/${OWNER}/${REPO}/releases/download/${TAG}/${FILENAME}"

cat > "$(dirname "$0")/ginkgo.json" <<EOF
{
  "response": [
    {
      "datetime": ${DATETIME},
      "filename": "${FILENAME}",
      "id": "${SHA256}",
      "romtype": "UNOFFICIAL",
      "size": ${SIZE},
      "url": "${URL}",
      "version": "24.0"
    }
  ]
}
EOF

echo "Updated ota/ginkgo.json for ${FILENAME} (${SIZE} bytes, sha256=${SHA256})"
