<div align="center">

<img src="apps/web/public/fitmix-logo.svg" alt="FitMix 標誌" width="96" />

# FitMix

**將衣櫥素材帶進新的畫面。**

開源 AI 穿搭創作與個人衣櫥專案。選擇本機人臉、服裝和姿勢素材，加入背景後組合生成；也可以上傳靈感圖片，擷取服裝、背景和姿勢參考。

<p>
  <img src="https://img.shields.io/badge/Web-React%20%2B%20Vite-646CFF?logo=vite&logoColor=white" alt="React 與 Vite" />
  <img src="https://img.shields.io/badge/API-Java%2021-ED8B00?logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Backend-Spring%20Boot-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/Languages-4-1D6F91" alt="四種介面語言" />
</p>

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md)

[功能](#功能) · [執行畫面](#執行畫面) · [架構](#架構) · [快速開始](#快速開始) · [開發](#開發)

</div>

> **專案狀態：開發中。** 目前客戶端為 Web；後續依序支援 Windows、Android、微信小程式、macOS 和 iOS。

## 功能

| 功能 | 狀態 | 說明 |
| --- | --- | --- |
| 電子郵件驗證碼登入 | 已實作 | 驗證後自動建立使用者；採用 JWT Access / Refresh Token |
| 本機素材圖庫 | 已實作 | 人臉、服裝和姿勢從專案本機載入；背景可自行上傳 |
| 造型工作台 | 已實作 | 選擇素材組合生成，底部可查看任務執行狀態和已完成的作品 |
| 拍照存衣 | 基本流程已實作 | 上傳服裝照片至個人衣櫥 |
| 圖片解析 | 已實作 | 並行生成服裝、姿勢和背景參考圖片。可從解析記錄重新開啟、下載或存入造型工作台的個人圖庫 |
| 作品 | 已實作 | 點選作品可查看參考圖片、Prompt、模型廠商與模型，以及生成圖片資訊 |
| 多語言 | 已實作 | 英文、簡體中文、繁體中文和日文 |

## 執行畫面

以下為桌面 Web 專案的完整頁面截圖，包含首屏以下的內容；點選圖片可檢視原始尺寸。

| 登入 | 圖片解析 |
| --- | --- |
| ![FitMix 登入](docs/screenshots/01-sign-in.jpg) | ![FitMix 圖片解析](docs/screenshots/02-image-analysis.jpg) |

| 造型工作台 | 素材選擇視窗 |
| --- | --- |
| ![FitMix 造型工作台](docs/screenshots/03-outfit-studio.jpg) | ![FitMix 素材選擇](docs/screenshots/04-reference-picker.jpg) |

| 我的衣櫥 | 作品管理 |
| --- | --- |
| ![FitMix 衣櫥](docs/screenshots/05-wardrobe.jpg) | ![FitMix 作品](docs/screenshots/06-works.jpg) |

### 新增完整頁面截圖

| 最新作品頁面 | 最新衣櫥頁面 |
| --- | --- |
| ![FitMix 作品頁面](docs/screenshots/07-works-current.png) | ![FitMix 衣櫥頁面](docs/screenshots/08-wardrobe-current.png) |

| 圖片解析頁面 | 圖片解析紀錄 |
| --- | --- |
| ![FitMix 圖片解析](docs/screenshots/09-image-analysis-current.png) | ![FitMix 圖片解析紀錄](docs/screenshots/10-image-analysis-history.png) |

## 技術架構

| 層級 | 技術 |
| --- | --- |
| Web | React、Vite |
| 後端 API | Java 21、Spring Boot、Spring Security |
| 資料庫與 ORM | PostgreSQL 或 SQLite、MyBatis-Plus、Flyway |
| 圖片生成 | 統一 Provider 介面與路由；目前整合 OpenAI，預設模型為 `gpt-image-2` |
| 檔案儲存 | 本機儲存；支援 S3 相容設定 |

後端採用模組化單體架構。各模型供應商的驗證、請求及回應格式由獨立介接器封裝，避免產品功能直接依賴供應商細節，方便日後擴充模型。

## 架構圖

```mermaid
flowchart LR
  WEB[React Web] --> API[Spring Boot API]
  API --> DB[(PostgreSQL / SQLite)]
  API --> STORE[本機 / S3 相容儲存]
  API --> ROUTER[ProviderRouter]
  ROUTER --> MODEL[OpenAI · gpt-image-2]
  WEB --> MATERIALS[本機素材圖庫]
```

## 多語言

介面支援英文（`en`）、簡體中文（`zh-CN`）、繁體中文（`zh-TW`）和日文（`ja`）。預設語言為英文，可在介面中切換；Web 客戶端會記住選擇。翻譯文案集中維護於 [`apps/web/src/i18n.jsx`](apps/web/src/i18n.jsx)。

## 快速開始

### 環境需求

- JDK 21+
- Maven 3.9+
- Node.js 22+
- PostgreSQL 16，或 SQLite 3（無需伺服器）

### 1. 取得程式碼並設定環境

```bash
git clone https://github.com/linyshdhhcb/FitMix.git
cd FitMix
cp .env.example .env
```

Windows PowerShell：

```powershell
Copy-Item .env.example .env
```

編輯 `.env`，設定資料庫連線、`AUTH_CODE_PEPPER`、`AUTH_JWT_SECRET` 和 `AUTH_REFRESH_TOKEN_PEPPER`。電子郵件登入需設定 SMTP；QQ 郵箱的 `MAIL_PASSWORD` 請填入郵箱授權碼。圖片生成需設定 `OPENAI_ENABLED=true` 和 `OPENAI_API_KEY`。請勿將真實金鑰提交至 Git。

### 2. 啟動後端

SQLite 是預設資料庫，不需要安裝資料庫服務。首次啟動會建立 `services/api/fitmix.db` 並套用 SQLite 遷移。URL 中請保留 `foreign_keys=on` 以啟用外鍵約束：

```bash
cd services/api
mvn spring-boot:run
```

API 預設位址為 `http://localhost:8856`。Flyway 會於啟動時套用資料庫遷移。

如需使用 PostgreSQL，請在 `.env` 設定以下內容並先建立資料庫：

```bash
DATABASE_URL=jdbc:postgresql://localhost:5432/fitmix
DATABASE_USERNAME=fitmix
DATABASE_PASSWORD=your-password
```

### 3. 啟動 Web

另開一個終端機：

```bash
cd apps/web
npm ci
npm run dev
```

瀏覽 `http://localhost:8857`。Vite 預設會將 `/api` 請求代理到 8856 埠；可用 `VITE_BACKEND_URL` 修改 API 位址。

### 建置 Web

```bash
cd apps/web
npm run build
```

建置檔案位於 `apps/web/dist/`。

## API 概覽

受保護的 API 使用 JWT 辨識目前使用者。

| 用途 | 端點 |
| --- | --- |
| 電子郵件驗證碼與驗證 | `POST /api/v1/auth/email/code`、`POST /api/v1/auth/email/verify` |
| 更新工作階段與登出 | `POST /api/v1/auth/token/refresh`、`POST /api/v1/auth/logout` |
| 衣櫥 | `/api/v1/wardrobe/items` |
| 圖片解析 | `POST /api/v1/analysis-tasks`、`GET /api/v1/analysis-tasks?page=0&size=12`、`GET /api/v1/analysis-tasks/{taskId}`、`POST /api/v1/analysis-tasks/{taskId}/rerun` |
| 作品與生成詳情 | `/api/v1/works`、`/api/v1/works/{workId}/image`、`/api/v1/works/{workId}/references/{role}/image` |

## 專案結構

```text
FitMix/
├─ apps/web/                 # React + Vite Web 客戶端
│  ├─ public/materials/      # 本機圖片素材和圖庫清單
│  └─ src/                   # 畫面、API 客戶端和多語言文案
├─ services/api/             # Spring Boot 模組化單體
│  └─ src/main/java/com/fitmix/
├─ docs/screenshots/         # README 使用的執行畫面
├─ .env.example
├─ AGENTS.md
└─ README.md                 # 預設英文文件
```

開發和正式環境皆從 Web 靜態目錄的 `/materials/` 載入圖庫清單及圖片。

## 開發

執行後端檢查：

```bash
cd services/api
mvn test
```

整合測試執行於 SQLite 記憶體資料庫，不需要本機資料庫服務。它不涵蓋 PostgreSQL 專有行為；修改原生 SQL 或遷移時，請在兩種資料庫上各跑一次受影響的介面。

資料庫遷移依方言分開存放：`services/api/src/main/resources/db/migration/postgresql` 與 `.../sqlite`，Flyway 會依目前連線自動選擇。

每次提交請聚焦一個功能或修正，並使用 Conventional Commits，例如：

```text
feat(auth): add email verification login
feat(web): add local reference picker
fix(wardrobe): validate uploaded image type
docs: improve multilingual README
```

請參閱 [`AGENTS.md`](AGENTS.md) 的開發規範。

## 圖片素材與授權

程式碼和圖片素材可能適用不同授權。人臉、服裝及姿勢素材均須遵守各自來源條款；不能僅依軟體授權推定圖片可再散布或商用。

> 公開儲存庫前，請核對 [`NOTICE.md`](NOTICE.md) 與 `apps/web/public/materials/` 的實際檔案是否一致，並逐一確認各素材集的再散布權。姿勢和服裝圖片的來源條款禁止再散布。

## 開源發布前檢查

目前儲存庫根目錄沒有 `LICENSE`，程式碼授權尚未宣告。現有 `NOTICE.md` 表示未附上圖庫圖片，但 `apps/web/public/materials/` 目前實際包含圖片。公開前必須修正這兩處，並確認圖片再散布權；姿勢和服裝來源條款禁止再散布圖片。

## 多端路線

| 順序 | 平台 | 狀態 |
| ---: | --- | --- |
| 1 | Web | 開發中 |
| 2 | Windows | 規劃中 |
| 3 | Android | 規劃中 |
| 4 | 微信小程式 | 規劃中 |
| 5 | macOS | 規劃中 |
| 6 | iOS | 規劃中 |
