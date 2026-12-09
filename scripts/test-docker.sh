#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
    printf 'Usage: %s IMAGE\n' "$0" >&2
    exit 1
fi
image=$1
failed=0

check_container() {
    local name=$1 expected=$2 actual=0 output
    shift 2
    output=$(docker run --rm "$image" "$@" 2>&1) || actual=$?

    if [[ "$actual" -eq "$expected" ]] &&
        { [[ "$expected" -eq 1 && "$output" == 'Usage: java -jar app.jar'* ]] ||
          [[ "$expected" -ne 1 && -z "$output" ]]; }; then
        printf 'OK   %s (exit %s)\n' "$name" "$actual"
    else
        printf 'FAIL %s (expected %s, got %s)\n%s\n' "$name" "$expected" "$actual" "$output" >&2
        failed=1
    fi
}

check_container 'Access granted' 0 --login alice --password qwerty \
    --action read --resource A.B.C --volume 10
check_container 'Access denied' 5 --login bob --password hunter2 \
    --action write --resource A.A8B.C --volume 10
check_container 'Help' 1 --help

exit "$failed"
