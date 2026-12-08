#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
if [[ ! -f app.jar ]]; then
    ./scripts/build.sh
fi

test_dir=$(mktemp -d)
stdout_file="$test_dir/stdout"
stderr_file="$test_dir/stderr"
trap 'rm -f -- "$stdout_file" "$stderr_file"; rmdir -- "$test_dir"' EXIT

passed=0
total=0

check_output() {
    [[ ! -s "$stderr_file" ]] || return 1
    if [[ "$1" -eq 1 ]]; then
        [[ $(<"$stdout_file") == 'Usage: java -jar app.jar'* ]]
    else
        [[ ! -s "$stdout_file" ]]
    fi
}

run_case() {
    local name=$1 expected=$2 actual=0
    shift 2
    ((total += 1))

    ./scripts/run.sh "$@" >"$stdout_file" 2>"$stderr_file" || actual=$?
    if [[ "$actual" -eq "$expected" ]] && check_output "$expected"; then
        printf 'OK   %s\n' "$name"
        ((passed += 1))
    else
        printf 'FAIL %s (expected status %s, got %s)\n' "$name" "$expected" "$actual"
        cat -- "$stdout_file" "$stderr_file"
    fi
}

alice=(--login alice --password qwerty)
read_request=(--action read --resource A.B.C)

run_case 'Inherited access at the volume limit' 0 "${alice[@]}" "${read_request[@]}" --volume 20
run_case 'Explicit help' 1 --help
run_case 'Wrong password' 2 --login alice --password wrong "${read_request[@]}" --volume 10
run_case 'Unknown login' 3 --login nobody --password qwerty "${read_request[@]}" --volume 10
run_case 'Unknown action' 4 "${alice[@]}" --action delete --resource A.B.C --volume 10
run_case 'Access denied' 5 --login bob --password hunter2 --action write --resource A.A8B.C --volume 10
run_case 'Unknown resource' 6 "${alice[@]}" --action read --resource A.B.Missing --volume 10
run_case 'Invalid resource path' 7 "${alice[@]}" --action read --resource A..C --volume 10
run_case 'Volume limit exceeded' 8 "${alice[@]}" "${read_request[@]}" --volume 21
run_case 'Missing required flag' 1 "${alice[@]}" "${read_request[@]}"

printf '%s/%s\n' "$passed" "$total"
[[ "$passed" -eq "$total" ]]
