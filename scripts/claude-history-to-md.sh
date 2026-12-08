#!/usr/bin/env bash
# Claude Code の会話履歴（JSONL）を Markdown に変換して docs/claude-history/ に保存する。
#
# 使い方:
#   - Hook から: 標準入力に Hook の JSON（transcript_path, session_id を含む）を渡す
#   - 手動で:    scripts/claude-history-to-md.sh <transcript.jsonl> [...]
#
# 保存先はリポジトリ内なので、Git のコミット対象になる。
set -euo pipefail

repo_root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
out_dir="${CLAUDE_HISTORY_DIR:-$repo_root/docs/claude-history}"
mkdir -p "$out_dir"

convert() {
  local transcript="$1"
  [ -f "$transcript" ] || return 0

  local session_id first_ts title date out
  session_id="$(basename "$transcript" .jsonl)"

  # 会話イベント（ユーザーの発言・Claude のテキスト・ツール実行の目印）を抽出
  local events
  events="$(jq -cs '
    def clean:
      gsub("<system-reminder>[\\s\\S]*?</system-reminder>"; "")
      | gsub("<ide_selection>[\\s\\S]*?</ide_selection>"; "")
      | gsub("<ide_opened_file>[\\s\\S]*?</ide_opened_file>"; "")
      | gsub("<local-command-[a-z]+>[\\s\\S]*?</local-command-[a-z]+>"; "")
      | gsub("\\[Image: source: [^\\]]*\\]"; "（画像を添付）")
      | gsub("^\\s+|\\s+$"; "");

    [ .[]
      | select((.type == "user" or .type == "assistant")
               and (.isSidechain != true) and (.isMeta != true)
               and (.isCompactSummary != true))
      | .timestamp as $ts
      | .type as $role
      | (.message.content | if type == "string" then [{type: "text", text: .}] else . end)
      | .[]
      | if .type == "text" then
          {role: $role, ts: $ts, text: (.text | clean)}
        elif .type == "image" and $role == "user" then
          {role: "user", ts: $ts, text: "（画像を添付）"}
        elif .type == "tool_use" then
          {role: "tool", ts: $ts}
        else empty end
      | select(.role == "tool" or (.text | length > 0))
    ]
    # 同じ発言内の連続したユーザーテキストをまとめる
    | reduce .[] as $e ([];
        if ($e.role == "user") and (length > 0) and (.[-1].role == "user") and (.[-1].ts == $e.ts)
        then .[-1].text += "\n\n" + $e.text
        else . + [$e] end)
  ' "$transcript")"

  # ユーザーの発言がなければ保存しない
  if [ "$(jq '[.[] | select(.role == "user")] | length' <<<"$events")" = 0 ]; then
    return 0
  fi

  first_ts="$(jq -r '[.[] | select(.role == "user")][0].ts' <<<"$events")"
  date="${first_ts:0:10}"
  title="$(jq -r '[.[] | select(.role == "user")][0].text | split("\n")[0] | .[0:60]' <<<"$events")"
  out="$out_dir/${date}-${session_id:0:8}.md"

  jq -r --arg title "$title" --arg date "$date" '
    def fmt_ts: .[0:19] | sub("T"; " ") + " UTC";
    . as $ev
    | "# Claude Code 会話履歴 — \($title)\n\n\($date) の会話本文を時系列で記録しています。添付画像、内部設定、ツールの実行ログ、認証情報は省略しています。\n",
      ( range(0; $ev | length) as $i
        | $ev[$i]
        | select(.role != "tool")
        | if .role == "user" then
            "## ユーザー — \(.ts | fmt_ts)\n\n\(.text)\n"
          else
            # 次のユーザー発言までに続きがあれば「進捗」扱い
            ( [ $ev[$i + 1:][] ] as $rest
              | ([ $rest | to_entries[] | select(.value.role == "user") | .key ] | first // ($rest | length)) as $n
              | ($n > 0) ) as $progress
            | "## Claude\(if $progress then " の進捗" else "" end) — \(.ts | fmt_ts)\n\n\(.text)\n"
          end )
  ' <<<"$events" >"$out.tmp"
  mv "$out.tmp" "$out"
}

if [ "$#" -gt 0 ]; then
  for f in "$@"; do convert "$f"; done
else
  input="$(cat)"
  transcript="$(jq -r '.transcript_path // empty' <<<"$input")"
  [ -n "$transcript" ] && convert "$transcript"
fi
exit 0
