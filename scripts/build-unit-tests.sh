#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

junit_jar=lib/junit-platform-console-standalone-1.12.2.jar
if [[ ! -f "$junit_jar" ]]; then
    printf 'Missing %s. Restore it from the repository.\n' "$junit_jar" >&2
    exit 1
fi

case "$(uname -s)" in
    MINGW*|MSYS*|CYGWIN*) classpath_separator=';' ;;
    *) classpath_separator=':' ;;
esac

./scripts/build.sh
kotlinc tests -classpath "app.jar$classpath_separator$junit_jar" \
    -Xfriend-paths=app.jar -d out/unit-tests.jar
