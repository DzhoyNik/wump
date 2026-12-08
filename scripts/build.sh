#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
project_dir=$(pwd -P)

cli_jar="$project_dir/lib/kotlinx-cli-jvm-0.3.6.jar"
h2_jar="$project_dir/lib/h2-2.5.252.jar"

for dependency in "$cli_jar" "$h2_jar"; do
    if [[ ! -f "$dependency" ]]; then
        printf 'Missing %s. Restore it from the repository.\n' "$dependency" >&2
        exit 1
    fi
done

mkdir -p out
work_dir=$(mktemp -d "$project_dir/out/build.XXXXXXXX")
work_dir=$(cd -- "$work_dir" && pwd -P)
case "$work_dir" in
    "$project_dir"/out/build.*) ;;
    *) printf 'Unexpected build directory: %s\n' "$work_dir" >&2; exit 1 ;;
esac
trap 'rm -rf -- "$work_dir"' EXIT

jar_tool=jar
if ! command -v jar >/dev/null 2>&1; then
    # Windows may expose java.exe through javapath without exposing jar.exe.
    java_home=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java\.home = //p' | tr -d '\r')
    if command -v cygpath >/dev/null 2>&1; then
        java_home=$(cygpath -u "$java_home")
    fi
    jar_tool="$java_home/bin/jar"
fi

kotlinc src -classpath "$cli_jar" -include-runtime -d "$work_dir/app.jar"
(
    cd -- "$work_dir"
    "$jar_tool" xf "$cli_jar" kotlinx META-INF/kotlinx-cli.kotlin_module
    "$jar_tool" xf "$h2_jar" org/h2 META-INF/services/java.sql.Driver META-INF/versions/21/org/h2
    cp -- "$project_dir/lib/THIRD-PARTY-NOTICES.txt" "$project_dir/lib/LICENSE-APACHE-2.0.txt" META-INF/
    printf 'Multi-Release: true\n' > manifest.mf
    "$jar_tool" ufm app.jar manifest.mf \
        kotlinx META-INF/kotlinx-cli.kotlin_module \
        org/h2 META-INF/services/java.sql.Driver META-INF/versions/21/org/h2 \
        META-INF/THIRD-PARTY-NOTICES.txt META-INF/LICENSE-APACHE-2.0.txt
)
mv -f -- "$work_dir/app.jar" app.jar
