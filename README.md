# 顧客管理API

顧客の登録・編集・削除・一覧取得を行う社内Webシステム向けのバックエンドAPIです。

## 使用技術

Java 21、Spring Boot 4.1.3、Spring MVC、Spring Data JPA、Jakarta Validation、PostgreSQL 18、Flyway、Maven Wrapper、Docker Compose、GitHub Actions

## フォルダ構成

```text
customer-system/
├─ backend/
│  ├─ .mvn/wrapper/maven-wrapper.properties
│  ├─ mvnw
│  ├─ mvnw.cmd
│  ├─ pom.xml
│  └─ src/
│     ├─ main/
│     │  ├─ java/com/example/backend/
│     │  │  ├─ BackendApplication.java
│     │  │  ├─ common/       # 共通エラーレスポンスと例外処理
│     │  │  └─ customer/     # 顧客API、DTO、Entity、Repository
│     │  └─ resources/
│     │     ├─ application.yml
│     │     └─ db/migration/V1__create_customers_table.sql
│     └─ test/java/com/example/backend/BackendApplicationTests.java
├─ requests/
│  ├─ customer.json
│  └─ customer-invalid.json
├─ .github/workflows/maven.yml
├─ .devcontainer/devcontainer.json
├─ .env.example
├─ docker-compose.yml
├─ .gitattributes
├─ .gitignore
└─ README.md
```

## GitHub Codespacesで開発する

GitHubでこの設定を含むブランチを選び、**Code → Codespaces → Create codespace** を押します。Java 21とDocker Composeが入った開発環境が作成されます。初回に `.env.example` から開発用の `.env` が作成され、Codespaceの起動時にPostgreSQLが立ち上がります。

ターミナルでPostgreSQLの状態を確認し、Spring Bootを起動します。

```bash
docker compose ps
cd backend
bash ./mvnw spring-boot:run
```

VS Codeの **Ports** タブに表示される8080の転送先を開き、URLの末尾に `/api/customers` を付けると、顧客一覧APIを確認できます。

Codespaceには新しい開発用データベースが作成されます。手元のPostgreSQLのデータを引き継ぐ場合は、開発用データを別途エクスポートして復元します。秘密情報をクラウド側で使う場合は、GitHubのCodespaces Secretsに登録してください。

## 事前準備

- Java 21のJDKを用意し、`java -version` と `JAVA_HOME` を確認します。初回はMaven Wrapperと依存関係を取得するため、Maven Centralへの接続が必要です。
- 会社PCでDocker Desktop、VS Code、Git、DBeaver、PostmanまたはThunder Clientが利用できるか確認します。Microsoft Store以外から導入したアプリが社内ポリシーで停止されないかも確認してください。
- 既存のPostgreSQLなどがホストの5432ポートを使っている場合は、`.env` の `POSTGRES_PORT` を空いているポート（例 `5433`）に変更します。DBeaverで接続する場合も同じホスト側ポートを使います。

### Docker Desktopの会社利用

Docker Desktopを導入する前に、社内の利用承認と契約を確認してください。小規模企業向けの無償条件は従業員250人未満かつ年間売上高1,000万米ドル未満です。大規模組織での業務利用や政府機関での利用には有償契約が必要です。 [Docker Desktopのライセンス](https://docs.docker.com/subscription-billing/desktop-license)

### Spring Initializrの雛形

雛形を作る場合は、Maven、Java、Spring Boot 4.1系の最新安定版、Java 21、Jar、Group `com.example`、Artifact `backend` を選びます。依存関係はSpring Web、Spring Data JPA、Validation、PostgreSQL Driver、Flyway Migrationです。 [Spring Initializr](https://start.spring.io/)

このプロジェクトはInitializrが生成したSpring Bootのバージョン、`pom.xml` の依存関係、Maven Wrapperをそのまま使用しています。雛形を作り直す際も生成された依存関係を原則維持し、Flywayスターター、PostgreSQL向けFlywayモジュール、PostgreSQLドライバーに不足があれば補います。

Windowsから `mvnw` を新規登録したり差し替えたりする場合は、`git add backend/mvnw` の後、ルートで実行権限をGitに記録します。

```sh
git update-index --chmod=+x backend/mvnw
```

## PostgreSQLを起動する

Docker Desktopを起動し、プロジェクトルートで `.env.example` を `.env` にコピーします。`.env` はGitの除外対象です。

macOS / Linux / Git Bash

```bash
cp .env.example .env
```

Windows PowerShell

```powershell
Copy-Item .env.example .env
```

```sh
docker compose up -d
docker compose ps
```

`local-postgres` が `healthy` になってからアプリまたはテストを起動します。初期値はDB名 `app_db`、ユーザー名 `app_user`、パスワード `app_password`、ホストポート `5432` です。PostgreSQL 18のデータは `/var/lib/postgresql` にマウントした名前付きボリュームに保存します。 [PostgreSQL公式イメージの説明](https://github.com/docker-library/docs/blob/master/postgres/README.md#pgdata)

## Spring Bootを起動する

Spring Bootは **`backend` フォルダから** 起動してください。初回は下記コマンドを使います。VS Codeの実行ボタンから起動すると、作業ディレクトリによって `../.env` を読み込めない場合があります。起動時にFlywayが `customers` テーブルを作成し、Hibernateがテーブル定義を検証します。

macOS / Linux / Git Bash

```bash
cd backend
./mvnw spring-boot:run
```

Windows PowerShell

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

## API一覧

| メソッド | パス | 成功時 | 内容 |
| --- | --- | --- | --- |
| GET | `/api/customers` | 200 OK | 顧客一覧をID昇順のJSON配列で返す |
| GET | `/api/customers/search?name=xxx` | 200 OK | 名前の部分一致で検索し、結果をID昇順のJSON配列で返す |
| POST | `/api/customers` | 201 Created | JSONで受け取った顧客情報を保存して返す |
| PUT | `/api/customers/{id}` | 200 OK | 指定したIDの顧客情報を更新して返す |
| DELETE | `/api/customers/{id}` | 204 No Content | 指定したIDの顧客を削除する。存在しないIDには404を返す |

顧客の返却項目は `id`、`name`、`email`、`phone`、`createdAt` です。登録・編集時の `name` と `email` は必須です。編集時に `phone` を省略するか `null` を送ると、登録済みの電話番号が消去されます。存在しない顧客IDは `404 Not Found`、ほかの顧客とメールアドレスが重複すると `409 Conflict` を返します。

検索は大文字・小文字を区別しません。`name` が未指定または空白のみの場合は `400 Bad Request`、一致する顧客がいない場合は空配列 `[]` を返します。

## APIを確認する

別のターミナルを開き、プロジェクトルートで実行します。`-i` でHTTPステータスとヘッダーも表示します。

macOS / Linux / Git Bash

```bash
curl -i http://localhost:8080/api/customers

curl -i -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d @requests/customer.json
```

Windows PowerShell

```powershell
curl.exe -i http://localhost:8080/api/customers

curl.exe -i -X POST http://localhost:8080/api/customers `
  -H "Content-Type: application/json" `
  -d "@requests/customer.json"
```

登録後にもう一度GETを実行して一覧を確認できます。DBeaverやコンテナ内の `psql` でも保存結果を確認できます。次は既定のDB設定での例です。

```sh
docker compose exec db psql -U app_user -d app_db -c "SELECT id, name, email, phone, created_at FROM customers ORDER BY id;"
```

### 入力エラーと重複を確認する

`requests/customer-invalid.json` を送ると `400 Bad Request` が返り、`errors` に `name` と `email` の項目別エラーが入ります。

macOS / Linux / Git Bash

```bash
curl -i -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d @requests/customer-invalid.json

curl -i -X POST http://localhost:8080/api/customers \
  -H "Content-Type: application/json" \
  -d '{'
```

Windows PowerShell

```powershell
curl.exe -i -X POST http://localhost:8080/api/customers `
  -H "Content-Type: application/json" `
  -d "@requests/customer-invalid.json"

curl.exe -i -X POST http://localhost:8080/api/customers `
  -H "Content-Type: application/json" `
  -d '{'
```

不正JSONも `400 Bad Request` になり、`errors` は空配列です。登録済みの `requests/customer.json` をもう一度送ると `409 Conflict` になります。すでに同じメールが登録されている環境で `201` を確認する場合は、サンプルのメールアドレスを変更してください。

存在しないURLは `404 Not Found`、未対応メソッドは `405 Method Not Allowed`、未対応のContent-Typeは `415 Unsupported Media Type` です。エラーレスポンスには `status`、`error`、`message`、`path`、`errors` が含まれます。

## テストを実行する

**`./mvnw test` の前にPostgreSQLを起動してください。** プロジェクトルートで `docker compose up -d` を実行し、`docker compose ps` で `healthy` を確認してから、`backend` に移動します。テストは起動時のFlyway適用と、実際のPostgreSQLを使った顧客登録・一覧・重複判定を検証します。

macOS / Linux / Git Bash

```bash
cd backend
./mvnw test
```

Windows PowerShell

```powershell
cd backend
.\mvnw.cmd test
```

## GitHub Actions

`main` へのpushと `main` 宛てのpull requestで実行します。`ubuntu-latest` 上でJava 21とPostgreSQL 18サービスを使い、DB接続情報を環境変数で渡します。`backend` で `chmod +x mvnw` の後に `./mvnw test` を実行します。

## よくあるエラー

| 症状 | 確認箇所 |
| --- | --- |
| Dockerデーモンに接続できない | Docker Desktopの起動状態と社内の利用ポリシーを確認します。 |
| ポート5432を公開できない | 既存のPostgreSQLなどの使用状況を確認し、`.env` の `POSTGRES_PORT` を変更します。 |
| DBに接続できない | DBが `healthy` か、`.env` の接続情報と実際の接続先が一致するか、`backend` から起動したかを確認します。 |
| DB名やパスワードを変えても接続できない | イメージの初期化用環境変数は空のデータ領域に対して適用されます。既存ボリュームを使う場合は初期化済みの接続情報を確認します。 |
| `mvnw` の実行権限エラー | `chmod +x mvnw` を実行し、コミット時は上記の `git update-index` で権限を記録します。 |
| アプリ起動時にポート8080が使用中 | 8080を使っているプロセスを確認します。 |
