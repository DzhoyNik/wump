#!/usr/bin/env bash
set -euo pipefail

project_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd -P)
database_path=${WUMP_DB_PATH:-"$project_dir/data/wump"}

if command -v cygpath >/dev/null 2>&1; then
    database_path=$(cygpath -am -- "$database_path")
elif [[ "$database_path" != /* ]]; then
    database_path="$PWD/$database_path"
fi

if [[ "$database_path" == *';'* ]]; then
    printf 'The database path must not contain a semicolon.\n' >&2
    exit 1
fi

mkdir -p -- "$(dirname -- "$database_path")"
exec java -cp "$project_dir/lib/h2-2.5.252.jar" org.h2.tools.RunScript \
    -url "jdbc:h2:file:$database_path;TRACE_LEVEL_FILE=0" -user sa -script "$project_dir/scripts/init.sql"
