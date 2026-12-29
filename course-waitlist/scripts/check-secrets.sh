#!/usr/bin/env bash
# Lightweight pre-commit secret scan. Fails (exit 1) if a likely credential is found.
# Usage: ./scripts/check-secrets.sh
set -u
PATTERN='(password|passwd|secret|api[_-]?key|token|private[_-]?key)[[:space:]]*[:=][[:space:]]*["'"'"'][^"'"'"']+["'"'"']|AKIA[0-9A-Z]{16}|-----BEGIN [A-Z ]*PRIVATE KEY-----|ghp_[A-Za-z0-9]{36}'
if grep -rEIn --exclude-dir=.git --exclude-dir=target --exclude=check-secrets.sh -i "$PATTERN" .; then
  echo "Possible secret found - remove it before committing." >&2
  exit 1
fi
echo "No secrets detected."
