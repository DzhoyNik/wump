#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
project_dir=$(pwd -P)

cli_jar=kotlinx-cli-jvm-0.3.6.jar
dependency="$project_dir/out/deps/$cli_jar"
dependency_url="https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/kotlinx-cli-jvm/0.3.6/$cli_jar"
dependency_checksum=0e4da33d9fe183be034f447556d2d5880a18a34a13359de6791ebd0f2a487026

check_dependency() {
    printf '%s  %s\n' "$dependency_checksum" "$1" | sha256sum --check --status
}

mkdir -p out/deps
work_dir=$(mktemp -d "$project_dir/out/build.XXXXXXXX")
work_dir=$(cd -- "$work_dir" && pwd -P)
case "$work_dir" in
    "$project_dir"/out/build.*) ;;
    *) printf 'Unexpected build directory: %s\n' "$work_dir" >&2; exit 1 ;;
esac
trap 'rm -rf -- "$work_dir"' EXIT

if [[ ! -f "$dependency" ]] || ! check_dependency "$dependency"; then
    curl --fail --silent --show-error --location --connect-timeout 10 \
        --output "$work_dir/$cli_jar" "$dependency_url"
    if ! check_dependency "$work_dir/$cli_jar"; then
        printf 'Checksum mismatch for %s\n' "$cli_jar" >&2
        exit 1
    fi
    mv -f -- "$work_dir/$cli_jar" "$dependency"
fi

jar_tool=jar
if ! command -v jar >/dev/null 2>&1; then
    # Windows may expose java.exe through javapath without exposing jar.exe.
    java_home=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java\.home = //p' | tr -d '\r')
    if command -v cygpath >/dev/null 2>&1; then
        java_home=$(cygpath -u "$java_home")
    fi
    jar_tool="$java_home/bin/jar"
fi

kotlinc src -classpath "$dependency" -include-runtime -d "$work_dir/app.jar"
(
    cd -- "$work_dir"
    "$jar_tool" xf "$dependency" kotlinx META-INF/kotlinx-cli.kotlin_module
    "$jar_tool" uf app.jar kotlinx META-INF/kotlinx-cli.kotlin_module
)
mv -f -- "$work_dir/app.jar" app.jar
