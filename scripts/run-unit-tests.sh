#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

./scripts/build-unit-tests.sh
exec java -jar lib/junit-platform-console-standalone-1.12.2.jar execute \
    --class-path=app.jar --class-path=out/unit-tests.jar --scan-class-path=out/unit-tests.jar \
    --include-engine=junit-jupiter --fail-if-no-tests --disable-ansi-colors
