#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
if [[ ! -f target/app.jar || ! -f target/h2.jar ]]; then
    ./scripts/build.sh
fi

mkdir -p out
test_dir=$(mktemp -d "$(pwd -P)/out/test.XXXXXXXX")
stdout_file="$test_dir/stdout"
stderr_file="$test_dir/stderr"
log_file="$test_dir/wump.log"
trap 'rm -f -- "$stdout_file" "$stderr_file" "$log_file" "$test_dir/blocker" "$test_dir"/*.db; rmdir -- "$test_dir"' EXIT

database_dir=$test_dir
if command -v cygpath >/dev/null 2>&1; then
    database_dir=$(cygpath -am -- "$database_dir")
fi
export WUMP_DB_PATH="$database_dir/access"
export WUMP_LOG_PATH="$database_dir/wump.log"

passed=0
total=0

h2_sql() {
    java -cp target/h2.jar org.h2.tools.Shell -url "jdbc:h2:file:$1;TRACE_LEVEL_FILE=0" -user sa -sql "$2" >/dev/null
}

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

run_case 'First request migrates a fresh database and grants inherited access' 0 \
    "${alice[@]}" "${read_request[@]}" --volume 20
WUMP_DB_PATH="$database_dir/help-only" run_case 'Explicit help with no database' 1 --help
if [[ -e "$test_dir/help-only.mv.db" ]]; then
    printf 'FAIL Help created a database file\n'
    exit 1
fi
run_case 'Wrong password' 2 --login alice --password wrong "${read_request[@]}" --volume 10
run_case 'Unknown login' 3 --login nobody --password qwerty "${read_request[@]}" --volume 10
run_case 'Unknown action' 4 "${alice[@]}" --action delete --resource A.B.C --volume 10
run_case 'Access denied' 5 --login bob --password hunter2 --action write --resource A.A8B.C --volume 10
run_case 'Unknown resource' 6 "${alice[@]}" --action read --resource A.B.Missing --volume 10
run_case 'Invalid resource path' 7 "${alice[@]}" --action read --resource A..C --volume 10
run_case 'Volume limit exceeded' 8 "${alice[@]}" "${read_request[@]}" --volume 21
run_case 'Missing required flag' 1 "${alice[@]}" "${read_request[@]}"
: > "$test_dir/blocker"
WUMP_DB_PATH="$database_dir/blocker/access" run_case 'Database connection error' 9 \
    "${alice[@]}" "${read_request[@]}" --volume 10

h2_sql "$database_dir/broken" 'CREATE SCHEMA WUMP; CREATE TABLE WUMP.untracked (id INT);'
WUMP_DB_PATH="$database_dir/broken" run_case 'Flyway rejects a schema with no migration history' 10 \
    "${alice[@]}" "${read_request[@]}" --volume 10

h2_sql "$WUMP_DB_PATH" "UPDATE WUMP.resources SET volume_limit = 21 WHERE resource_path = 'A.B.C'"
./scripts/init-db.sh
run_case 'Repeated migrations preserve an updated volume limit' 0 "${alice[@]}" "${read_request[@]}" --volume 21

legacy_path="$database_dir/legacy"
java -cp target/h2.jar org.h2.tools.RunScript -url "jdbc:h2:file:$legacy_path;TRACE_LEVEL_FILE=0" \
    -user sa -script src/test/resources/legacy-h2.sql
h2_sql "$legacy_path" "UPDATE PUBLIC.resources SET volume_limit = 22 WHERE resource_path = 'A.B.C';
    DELETE FROM PUBLIC.resource_grants WHERE login = 'bob' AND resource_path = 'Tools' AND action_name = 'execute'"
WUMP_DB_PATH="$legacy_path" run_case 'Legacy migration preserves the modified volume limit' 0 \
    "${alice[@]}" "${read_request[@]}" --volume 22
WUMP_DB_PATH="$legacy_path" run_case 'Legacy migration preserves a revoked grant' 5 \
    --login bob --password hunter2 --action execute --resource Tools.Run --volume 1

((total += 1))
if grep -Fq 'CLI exit code: 0' "$log_file" && grep -Fq 'CLI exit code: 10' "$log_file" &&
    ! grep -Eq 'qwerty|hunter2|--password' "$log_file"; then
    printf 'OK   File logs record exit codes without CLI passwords\n'
    ((passed += 1))
else
    printf 'FAIL File logs are missing results or include CLI passwords\n'
fi

printf '%s/%s\n' "$passed" "$total"
[[ "$passed" -eq "$total" ]]
