#!/usr/bin/env bash
# Nox: point the whole app at your laptop server in one step.
# Usage: tools/nox-set-homeserver.sh https://nox-laptop.tail1234.ts.net
set -euo pipefail
NEW="${1:?usage: $0 https://<laptop>.ts.net}"
NEW="${NEW%/}"
[[ "$NEW" == https://* ]] || { echo "must start with https://"; exit 1; }
OLD="https://YOUR-LAPTOP.tailnet.ts.net"
git grep -l "$OLD" -- ':!tools/nox-set-homeserver.sh' | xargs sed -i "s#${OLD}#${NEW}#g"
echo "Homeserver set to $NEW"
