#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

mkdir -p "$PROJECT_DIR/coverage"
docker run --rm -v "$PROJECT_DIR/coverage:/coverage-out" citest ./scripts/test.sh
