# Orca と Codespaces の接続

このリポジトリでユーザーが「Orcaつないで」「Orcaをつないで」と頼んだら、Windows 版 Orca から、この Codespace の `ai-vscode-practice` を開けるように接続を確認する。

1. Codespace の Bash で `printenv CODESPACE_NAME` を実行し、現在の名前を確認する。リモートの Orca は `127.0.0.1:6768` で待ち受ける。すでに起動している場合はそのプロセスを使う。停止している場合は、確認済みのインストール先から起動する。

   ```bash
   ~/.local/opt/orca-server/bin/orca-ide serve --bind 127.0.0.1 --port 6768 --pairing-address 127.0.0.1 --refuse-public --no-pairing
   ```

2. ポート転送が必要なら、手元の **Windows PowerShell** 向けに、現在の Codespace 名を入れたコマンドを案内する。Windows 側では `6768` が競合したため、手元のポートには `16768` を使う。接続中は PowerShell を開いたままにする。

   ```powershell
   gh codespace ports forward 6768:16768 -c <現在の Codespace 名>
   ```

3. Windows 版 Orca の **設定 → リモート Orca サーバー** で既存の `127.0.0.1` を使う。再ペアリングが必要なときだけ、ユーザーに **Codespace の Bash** で次を実行してもらい、表示されたリンクを Orca の「サーバーを追加」に貼り付けてもらう。ペアリングリンクや GitHub の認証情報は保存しない。

   ```bash
   ~/.local/opt/orca-server/bin/orca-ide pair --address 127.0.0.1:16768
   ```

4. Codespace 側の `ss -H -tn state established '( sport = :6768 )'` で接続を確認し、`~/.local/opt/orca-server/bin/orca-ide repo list --json` で `/workspaces/ai-vscode-practice` の登録を確認する。Windows 側の操作は、Windows にアクセスできるセッションで行う。Codespace のみ操作できる場合は、残っている Windows 側の操作を案内する。

## Windows のポート転送を Orca の終了に合わせる

`scripts/Connect-Orca.ps1` を Windows 側に置いて実行すると、起動中の Orca に合わせてポート転送を開始し、Orca が終了したらそのスクリプトが開始した転送を止める。Codespace 名が変わった場合は、Windows 側で `-Codespace` に現在の名前を渡す。

ユーザーが「Orca閉じて」「Orcaを閉じて」と頼んだときは、Windows を操作できる場合、Orca を通常の方法で終了する。Codespace 側からのみ操作できる場合は、Windows 版 Orca を終了するよう案内する。手動で開始した転送の場合は、転送を実行している Windows PowerShell で `Ctrl+C` を押す。Codespace 自体の停止は別操作として扱う。
