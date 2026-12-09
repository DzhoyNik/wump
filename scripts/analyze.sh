#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."

version=1.23.8
file="detekt-cli-$version-all.jar"
jar="lib/$file"
checksum=3afe89a11120303c73c9bdda3d8fe558dd9070a6937d27819ddc04b275381245

if [[ ! -f "$jar" ]]; then
    temporary_jar=$(mktemp 'lib/.detekt-download.XXXXXXXX')
    trap 'rm -f -- "$temporary_jar"' EXIT

    curl --fail --silent --show-error --location --retry 3 \
        "https://repo.maven.apache.org/maven2/io/gitlab/arturbosch/detekt/detekt-cli/$version/$file" \
        --output "$temporary_jar"
    printf '%s  %s\n' "$checksum" "$temporary_jar" | sha256sum --check --status
    mv -f -- "$temporary_jar" "$jar"
fi

if ! printf '%s  %s\n' "$checksum" "$jar" | sha256sum --check --status; then
    printf 'Checksum mismatch for %s\n' "$jar" >&2
    exit 1
fi

exec java -jar "$jar" --input src/main/kotlin,src/test/kotlin --baseline detekt-baseline.xml
