#!/usr/bin/env bash
# Stop hook: formats changed Kotlin files with Spotless at the end of a turn.
# Exit code 2 hands violations ktlint can't fix back to the agent; when the agent is already
# continuing because of this hook (stop_hook_active), it reports them without blocking again.
set -uo pipefail

stop_hook_active=$(jq -r '.stop_hook_active // false')

cd "$(dirname "$0")/../.." || exit 0

if [ -z "$(git status --porcelain -- '*.kt' '*.kts')" ]; then
    exit 0
fi

if output=$(./gradlew --quiet spotlessApply 2>&1); then
    exit 0
fi

{
    echo "./gradlew spotlessApply failed; fix these and run it again:"
    violations=$(grep -E 'ktlint\(' <<<"$output")
    if [ -n "$violations" ]; then
        echo "$violations"
    else
        tail -n 30 <<<"$output"
    fi
} >&2

if [ "$stop_hook_active" = "true" ]; then
    exit 1
fi
exit 2
