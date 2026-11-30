<div align="center">

<img src="apps/web/public/fitmix-logo.svg" alt="FitMix ロゴ" width="96" />

# FitMix

**ワードローブのアイテムを、新しいビジュアルへ。**

オープンソースの AI ファッション制作・パーソナルワードローブプロジェクトです。ローカルの顔、服、ポーズ素材を選んで背景を加え、新しいコーディネートを生成できます。参考画像をアップロードして、服・背景・ポーズの参考素材を抽出することもできます。

<p>
  <img src="https://img.shields.io/badge/Web-React%20%2B%20Vite-646CFF?logo=vite&logoColor=white" alt="React and Vite" />
  <img src="https://img.shields.io/badge/API-Java%2021-ED8B00?logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Backend-Spring%20Boot-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/Languages-4-1D6F91" alt="Four interface languages" />
</p>

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md)

[機能](#機能) · [実行画面](#実行画面) · [アーキテクチャ](#アーキテクチャ) · [クイックスタート](#クイックスタート) · [開発](#開発)

</div>

> **プロジェクトの状態：開発中。** 現在は Web クライアントを開発しています。今後、Windows、Android、WeChat ミニプログラム、macOS、iOS の順で対応予定です。

## 機能

| 機能 | 状態 | 説明 |
| --- | --- | --- |
| メール認証コードでログイン | 実装済み | メール認証後にユーザーを自動作成。JWT Access / Refresh Token に対応 |
| ローカル素材ライブラリ | 実装済み | 顔、服、ポーズ素材をリポジトリから読み込み。背景画像はアップロード可能 |
| コーディネートスタジオ | 実装済み | 素材を組み合わせて生成し、画面下の履歴から進捗と完成作品を確認 |
| 服を撮影してワードローブに保存 | 基本フローを実装 | 服の写真を個人ワードローブにアップロード |
| 画像解析 | 実装済み | 服、ポーズ、背景の参照画像を並行生成。履歴から再表示し、ダウンロードやマイライブラリへの保存が可能 |
| 作品 | 実装済み | 作品を開いて参照画像、Prompt、プロバイダーとモデル、生成画像の情報を確認 |
| 多言語対応 | 実装済み | 英語、簡体字中国語、繁体字中国語、日本語 |

## 実行画面

以下はデスクトップ Web アプリ全体のスクリーンショットです。初期表示の下にあるコンテンツも含みます。画像をクリックすると原寸で表示できます。

| ログイン | 画像解析 |
| --- | --- |
| ![FitMix ログイン](docs/screenshots/01-sign-in.jpg) | ![FitMix 画像解析](docs/screenshots/02-image-analysis.jpg) |

| コーディネートスタジオ | 素材選択ダイアログ |
| --- | --- |
| ![FitMix スタジオ](docs/screenshots/03-outfit-studio.jpg) | ![FitMix 素材選択](docs/screenshots/04-reference-picker.jpg) |

| ワードローブ | 作品一覧 |
| --- | --- |
| ![FitMix ワードローブ](docs/screenshots/05-wardrobe.jpg) | ![FitMix 作品](docs/screenshots/06-works.jpg) |

### 追加の全体画面キャプチャ

| 最新の作品一覧 | 最新のワードローブ |
| --- | --- |
| ![FitMix 作品一覧](docs/screenshots/07-works-current.png) | ![FitMix ワードローブ](docs/screenshots/08-wardrobe-current.png) |

| 画像解析画面 | 画像解析履歴 |
| --- | --- |
| ![FitMix 画像解析](docs/screenshots/09-image-analysis-current.png) | ![FitMix 画像解析履歴](docs/screenshots/10-image-analysis-history.png) |

## 技術スタック

| レイヤー | 技術 |
| --- | --- |
| Web | React、Vite |
| バックエンド API | Java 21、Spring Boot、Spring Security |
| データベース / ORM | PostgreSQL または SQLite、MyBatis-Plus、Flyway |
| 画像生成 | Provider インターフェースとルーター。現在は OpenAI を接続し、`gpt-image-2` をデフォルトモデルとして使用 |
| ファイルストレージ | ローカルストレージ。S3 互換設定にも対応 |

バックエンドはモジュラーモノリスです。各モデルプロバイダー固有の認証、リクエスト、レスポンス形式をアダプター内にまとめ、製品機能とプロバイダーの詳細を分離しています。

## アーキテクチャ

```mermaid
flowchart LR
  WEB[React Web] --> API[Spring Boot API]
  API --> DB[(PostgreSQL / SQLite)]
  API --> STORE[ローカル / S3 互換ストレージ]
  API --> ROUTER[ProviderRouter]
  ROUTER --> MODEL[OpenAI · gpt-image-2]
  WEB --> MATERIALS[ローカル素材ライブラリ]
```

## 多言語

英語（`en`）、簡体字中国語（`zh-CN`）、繁体字中国語（`zh-TW`）、日本語（`ja`）に対応しています。デフォルト言語は英語です。画面から言語を切り替えると、Web クライアントに設定が保存されます。翻訳メッセージは [`apps/web/src/i18n.jsx`](apps/web/src/i18n.jsx) で管理します。

## クイックスタート

### 必要な環境

- JDK 21 以上
- Maven 3.9 以上
- Node.js 22 以上
- PostgreSQL 16、または SQLite 3（サーバー不要）

### 1. ソースコードを取得して環境を設定

```bash
git clone https://github.com/linyshdhhcb/FitMix.git
cd FitMix
cp .env.example .env
```

Windows PowerShell の場合：

```powershell
Copy-Item .env.example .env
```

`.env` を編集し、データベース接続情報、`AUTH_CODE_PEPPER`、`AUTH_JWT_SECRET`、`AUTH_REFRESH_TOKEN_PEPPER` を設定します。メールログインには SMTP 設定が必要です。QQ Mail の場合、`MAIL_PASSWORD` にはメールボックスの認証コードを指定します。画像生成には `OPENAI_ENABLED=true` と `OPENAI_API_KEY` が必要です。実際のシークレットを Git にコミットしないでください。

### 2. API を起動

SQLite がデフォルトで、データベースサーバーは不要です。初回起動時に `services/api/fitmix.db` を作成し、SQLite 用マイグレーションを適用します。外部キー制約を有効にするため、URL に `foreign_keys=on` を残してください。

```bash
cd services/api
mvn spring-boot:run
```

API のデフォルト URL は `http://localhost:8856` です。起動時に Flyway がデータベースマイグレーションを適用します。

PostgreSQL を使う場合は、`.env` に次の値を設定し、先にデータベースを作成します。

```bash
DATABASE_URL=jdbc:postgresql://localhost:5432/fitmix
DATABASE_USERNAME=fitmix
DATABASE_PASSWORD=your-password
```

### 3. Web クライアントを起動

別のターミナルで実行します。

```bash
cd apps/web
npm ci
npm run dev
```

`http://localhost:8857` を開きます。Vite は `/api` リクエストをポート `8856` にプロキシします。API の接続先は `VITE_BACKEND_URL` で変更できます。

### Web をビルド

```bash
cd apps/web
npm run build
```

ビルド成果物は `apps/web/dist/` に出力されます。

## API 概要

認証が必要なエンドポイントでは JWT を使ってユーザーを識別します。

| 用途 | エンドポイント |
| --- | --- |
| メール認証コードと検証 | `POST /api/v1/auth/email/code`、`POST /api/v1/auth/email/verify` |
| トークン更新とログアウト | `POST /api/v1/auth/token/refresh`、`POST /api/v1/auth/logout` |
| ワードローブ | `/api/v1/wardrobe/items` |
| 画像解析 | `POST /api/v1/analysis-tasks`、`GET /api/v1/analysis-tasks?page=0&size=12`、`GET /api/v1/analysis-tasks/{taskId}`、`POST /api/v1/analysis-tasks/{taskId}/rerun` |
| 作品と生成詳細 | `/api/v1/works`、`/api/v1/works/{workId}/image`、`/api/v1/works/{workId}/references/{role}/image` |

## ディレクトリ構成

```text
FitMix/
├─ apps/web/                 # React + Vite Web クライアント
│  ├─ public/materials/      # ローカル画像素材とカタログ
│  └─ src/                   # 画面、API クライアント、多言語メッセージ
├─ services/api/             # Spring Boot モジュラーモノリス
│  └─ src/main/java/com/fitmix/
├─ docs/screenshots/         # README 用の実行画面
├─ .env.example
├─ AGENTS.md
└─ README.md                 # デフォルトの英語ドキュメント
```

開発・本番環境ともに、Web の静的ディレクトリにある `/materials/` からカタログと画像を読み込みます。

## 開発

バックエンドのチェックを実行するには：

```bash
cd services/api
mvn test
```

統合テストは SQLite のインメモリデータベースで実行されるため、ローカルのデータベースサーバーは不要です。PostgreSQL 固有の挙動はカバーしません。ネイティブ SQL やマイグレーションを変更したときは、対象の API を両方のデータベースで実行してください。

マイグレーションは方言ごとに `services/api/src/main/resources/db/migration/postgresql` と `.../sqlite` に分かれており、Flyway が接続先に合わせて選択します。

コミットは機能や修正ごとに分け、Conventional Commits に従ってください。例：

```text
feat(auth): add email verification login
feat(web): add local reference picker
fix(wardrobe): validate uploaded image type
docs: improve multilingual README
```

開発ルールは [`AGENTS.md`](AGENTS.md) を参照してください。

## 画像素材とライセンス

ソースコードと画像素材は別のライセンスに従う場合があります。顔、服、ポーズ素材はそれぞれの配布元の条件に従ってください。ソフトウェアのライセンスだけを根拠に、画像の再配布や商用利用が許可されると判断しないでください。

> リポジトリを公開する前に、[`NOTICE.md`](NOTICE.md) の記述と `apps/web/public/materials/` の実ファイルを照合し、各素材の再配布権を確認してください。ポーズと服の画像は、配布元の条件により再配布できません。

## 公開前の確認事項

現時点でリポジトリのルートに `LICENSE` がなく、コードのライセンスは宣言されていません。また、既存の `NOTICE.md` には画像ライブラリを同梱していないと記載されていますが、`apps/web/public/materials/` には現在画像が含まれています。公開前にこの不一致を解消し、画像の再配布権を確認してください。ポーズと服の画像は再配布できません。

## プラットフォームロードマップ

| 順序 | プラットフォーム | 状態 |
| ---: | --- | --- |
| 1 | Web | 開発中 |
| 2 | Windows | 予定 |
| 3 | Android | 予定 |
| 4 | WeChat ミニプログラム | 予定 |
| 5 | macOS | 予定 |
| 6 | iOS | 予定 |
