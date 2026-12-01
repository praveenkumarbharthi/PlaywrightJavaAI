#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
mkdir -p "${ROOT}/tmp"

if [[ $# -gt 0 ]]; then
  printf '%s\n' "$*" > "${ROOT}/tmp/latest.curl"
elif [[ ! -t 0 ]]; then
  cat > "${ROOT}/tmp/latest.curl"
else
  echo "Usage: scripts/from-curl.sh 'curl https://...'"
  echo "   or: pbpaste | scripts/from-curl.sh"
  exit 1
fi

cd "${ROOT}"
mvn -q exec:java -Dexec.args="--file tmp/latest.curl"
