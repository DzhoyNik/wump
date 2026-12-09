#!/usr/bin/env bash
set -euo pipefail

if [[ -z "${TELEGRAM_BOT_TOKEN:-}" || -z "${TELEGRAM_CHAT_ID:-}" ]]; then
    printf 'Set the TELEGRAM_BOT_TOKEN and TELEGRAM_CHAT_ID repository secrets.\n' >&2
    exit 1
fi

status=$1
workflow=${2:-$GITHUB_WORKFLOW}
run_id=${3:-$GITHUB_RUN_ID}
run_url="$GITHUB_SERVER_URL/$GITHUB_REPOSITORY/actions/runs/$run_id"
message=$(printf '%s • %s: %s\n%s' "$GITHUB_REPOSITORY" "$workflow" "$status" "$run_url")

if ! curl --silent --fail --max-time 20 --output /dev/null \
    --data-urlencode "chat_id=$TELEGRAM_CHAT_ID" \
    --data-urlencode "text=$message" \
    "https://api.telegram.org/bot$TELEGRAM_BOT_TOKEN/sendMessage"; then
    printf 'Telegram notification failed. Check bot credentials and access to the chat.\n' >&2
    exit 1
fi
