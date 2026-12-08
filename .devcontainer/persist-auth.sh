#!/usr/bin/env bash
# Keep Codex and Claude Code sign-in across Codespaces rebuilds.
# Only /workspaces survives a rebuild, so store their config directories there
# (outside the repo) and link them back into the home directory.
set -euo pipefail

# Link $2 (in $HOME) to persistent directory $1, moving over any existing data
# without overwriting what is already saved.
link_dir() {
  local persist_dir=$1 home_dir=$2
  mkdir -p "$persist_dir"
  chmod 700 "$persist_dir"
  [ -L "$home_dir" ] && return 0
  if [ -d "$home_dir" ]; then
    cp -an "$home_dir/." "$persist_dir/" 2>/dev/null || true
    rm -rf "$home_dir"
  fi
  ln -s "$persist_dir" "$home_dir"
}

# Codex: ~/.codex/auth.json
link_dir /workspaces/.codex "$HOME/.codex"

# Claude Code: ~/.claude/.credentials.json (+ ~/.claude.json, which lives in
# CLAUDE_CONFIG_DIR=/workspaces/.claude-config when that variable is set)
claude_dir=/workspaces/.claude-config
link_dir "$claude_dir" "$HOME/.claude"
if [ ! -e "$claude_dir/.claude.json" ] && [ -f "$HOME/.claude.json" ]; then
  cp -a "$HOME/.claude.json" "$claude_dir/.claude.json"
fi
