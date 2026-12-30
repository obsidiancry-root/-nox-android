#!/usr/bin/env bash
# Nox: point the whole app at your laptop server in one step.
# Usage: tools/nox-set-homeserver.sh https://192.168.1.150
set -euo pipefail
cd "$(dirname "$0")/.."
NEW="${1:?usage: $0 https://<laptop address>}"
NEW="${NEW%/}"
[[ "$NEW" == https://* ]] || { echo "must start with https://"; exit 1; }
OLD="$(sed -n 's/.*NOX_DEFAULT_HOMESERVER = "\([^"]*\)".*/\1/p' plugins/src/main/kotlin/config/BuildTimeConfig.kt)"
[[ -n "$OLD" ]] || { echo "could not read current NOX_DEFAULT_HOMESERVER"; exit 1; }
[[ "$OLD" != "$NEW" ]] || { echo "already $NEW"; exit 0; }
git grep -lF "$OLD" -- ':!tools/nox-set-homeserver.sh' | xargs sed -i "s#${OLD}#${NEW}#g"
echo "Homeserver: $OLD -> $NEW"
