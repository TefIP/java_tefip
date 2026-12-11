#!/usr/bin/env bash
# Copies the terminal's OpenAPI bundle into the test resources used by ContractTest.
# Usage: scripts/sync-openapi.sh [path to the tefip repository]   (default: ../tefip)
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
tefip="$(cd "${1:-$root/../tefip}" && pwd)"
source="$tefip/specs/openapi.bundle.yaml"
target="$root/src/test/resources/contract/openapi.bundle.yaml"

if [ ! -f "$source" ]; then
  echo "OpenAPI bundle not found: $source" >&2
  exit 1
fi

mkdir -p "$(dirname "$target")"
cp "$source" "$target"
echo "Copied $source to $target"
