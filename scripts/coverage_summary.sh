#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROJECT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"

cd "$PROJECT_DIR"

emacs --batch -u "$(whoami)" --script "$SCRIPT_DIR/docov.el"

cv="$(egrep "\| *Totals *\|" coverage.txt | cut -f 3 -d"|" | tr -d " ")"

echo "TOTAL COVERAGE: ${cv}%"
