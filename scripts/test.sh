#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

cd "$PROJECT_DIR"

./gradlew build
./gradlew cloverGenerateReport
./scripts/coverage_summary.sh
mkdir -p /coverage-out
cp -r app/build/reports/clover/html/* /coverage-out/
