#!/usr/bin/env bash
# Keep Codex sign-in (~/.codex/auth.json) across Codespaces rebuilds.
# Only /workspaces survives a rebuild, so store ~/.codex there (outside the repo)
# and link it back into the home directory.
set -euo pipefail

persist_dir=/workspaces/.codex
home_dir="$HOME/.codex"

mkdir -p "$persist_dir"
chmod 700 "$persist_dir"

if [ -L "$home_dir" ]; then
  exit 0
fi

if [ -d "$home_dir" ]; then
  # Move anything created before the link existed, without overwriting saved files.
  cp -an "$home_dir/." "$persist_dir/" 2>/dev/null || true
  rm -rf "$home_dir"
fi

ln -s "$persist_dir" "$home_dir"
