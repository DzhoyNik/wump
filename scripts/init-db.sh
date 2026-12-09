#!/usr/bin/env bash
set -euo pipefail

project_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)

if [[ -n "${WUMP_DB_PATH:-}" ]] && command -v cygpath >/dev/null 2>&1; then
    WUMP_DB_PATH=$(cygpath -am -- "$WUMP_DB_PATH")
    export WUMP_DB_PATH
fi

if [[ ! -f "$project_dir/target/app.jar" ]]; then
    "$project_dir/scripts/build.sh"
fi

exec "$project_dir/scripts/run.sh" --init-db
