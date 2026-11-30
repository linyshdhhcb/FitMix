<div align="center">

<img src="apps/web/public/fitmix-logo.svg" alt="FitMix 标志" width="96" />

# FitMix · 搭搭

**把衣橱素材带进新的画面。**

开源 AI 穿搭创作与个人衣橱项目。选择本地人脸、服装和姿势素材，添加背景并组合生成；也可以上传灵感图片，提取服装、背景和姿势参考。

<p>
  <img src="https://img.shields.io/badge/Web-React%20%2B%20Vite-646CFF?logo=vite&logoColor=white" alt="React 与 Vite" />
  <img src="https://img.shields.io/badge/API-Java%2021-ED8B00?logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Backend-Spring%20Boot-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/Languages-4-1D6F91" alt="四种界面语言" />
</p>

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md)

[功能](#功能) · [运行截图](#运行截图) · [架构](#架构) · [快速开始](#快速开始) · [开发](#开发)

</div>

> **项目状态：开发中。** 当前客户端为 Web；后续按顺序支持 Windows、Android、微信小程序、macOS 和 iOS。

## 功能

| 功能 | 状态 | 说明 |
| --- | --- | --- |
| 邮箱验证码登录 | 已实现 | 邮箱验证后自动创建用户；使用 JWT Access / Refresh Token |
| 本地素材图库 | 已实现 | 人脸、服装和姿势从仓库本地读取；背景可上传 |
| 造型工作台 | 已实现 | 选择素材组合生成，底部可查看任务执行状态和已完成的作品 |
| 拍照存衣 | 基础流程已实现 | 上传服装照片到个人衣橱 |
| 图片解析 | 已实现 | 并行生成服装、姿势和背景参考图。结果可从解析记录重新打开、下载或存入造型工作台的个人图库 |
| 作品 | 已实现 | 点击作品查看参考图片、Prompt、模型厂商与模型、生成图片信息 |
| 多语言 | 已实现 | 英语、简体中文、繁体中文和日语 |

## 运行截图

以下为桌面 Web 项目的整页运行截图，包含首屏以下的页面内容，可点击查看原图。

| 登录 | 图片解析 |
| --- | --- |
| ![FitMix 登录](docs/screenshots/01-sign-in.jpg) | ![FitMix 图片解析](docs/screenshots/02-image-analysis.jpg) |

| 造型工作台 | 素材选择弹窗 |
| --- | --- |
| ![FitMix 造型工作台](docs/screenshots/03-outfit-studio.jpg) | ![FitMix 素材选择](docs/screenshots/04-reference-picker.jpg) |

| 我的衣橱 | 作品管理 |
| --- | --- |
| ![FitMix 衣橱](docs/screenshots/05-wardrobe.jpg) | ![FitMix 作品](docs/screenshots/06-works.jpg) |

### 新增整页截图

| 最新作品页面 | 最新衣橱页面 |
| --- | --- |
| ![FitMix 作品页面](docs/screenshots/07-works-current.png) | ![FitMix 衣橱页面](docs/screenshots/08-wardrobe-current.png) |

| 图片解析页面 | 图片解析记录 |
| --- | --- |
| ![FitMix 图片解析](docs/screenshots/09-image-analysis-current.png) | ![FitMix 图片解析记录](docs/screenshots/10-image-analysis-history.png) |

## 技术栈

| 层级 | 技术 |
| --- | --- |
| Web | React、Vite |
| 后端 API | Java 21、Spring Boot、Spring Security |
| 数据库与 ORM | PostgreSQL 或 SQLite、MyBatis-Plus、Flyway |
| 图片生成 | 统一 Provider 接口与路由；当前接入 OpenAI，默认模型 `gpt-image-2` |
| 文件存储 | 本地存储；支持 S3 兼容配置 |

后端采用模块化单体。各模型厂商的鉴权、请求和响应格式由独立适配器封装，避免业务功能直接依赖厂商细节，便于后续扩展模型。

## 架构

```mermaid
flowchart LR
  WEB[React Web] --> API[Spring Boot API]
  API --> DB[(PostgreSQL / SQLite)]
  API --> STORE[本地 / S3 兼容存储]
  API --> ROUTER[ProviderRouter]
  ROUTER --> MODEL[OpenAI · gpt-image-2]
  WEB --> MATERIALS[本地素材图库]
```

## 多语言

界面支持英语（`en`）、简体中文（`zh-CN`）、繁体中文（`zh-TW`）和日语（`ja`）。默认语言为英语，可在界面中切换，Web 客户端会记住选择。翻译文案维护于 [`apps/web/src/i18n.jsx`](apps/web/src/i18n.jsx)。

## 快速开始

### 环境要求

- JDK 21+
- Maven 3.9+
- Node.js 22+
- PostgreSQL 16，或 SQLite 3（无需服务端）

### 1. 获取代码并配置环境

```bash
git clone https://github.com/linyshdhhcb/FitMix.git
cd FitMix
cp .env.example .env
```

Windows PowerShell：

```powershell
Copy-Item .env.example .env
```

编辑 `.env`，配置数据库连接、`AUTH_CODE_PEPPER`、`AUTH_JWT_SECRET` 和 `AUTH_REFRESH_TOKEN_PEPPER`。邮箱登录需要配置 SMTP；QQ 邮箱的 `MAIL_PASSWORD` 应填写邮箱授权码。图片生成需要配置 `OPENAI_ENABLED=true` 和 `OPENAI_API_KEY`。不要将真实密钥提交到 Git。

### 2. 启动后端

SQLite 是默认数据库，无需安装数据库服务。首次启动会创建 `services/api/fitmix.db` 并应用 SQLite 迁移。URL 中保留 `foreign_keys=on`，以启用外键约束：

```bash
cd services/api
mvn spring-boot:run
```

API 默认地址为 `http://localhost:8856`，Flyway 会在启动时应用数据库迁移。

如需使用 PostgreSQL，在 `.env` 中设置以下配置，并提前创建数据库：

```bash
DATABASE_URL=jdbc:postgresql://localhost:5432/fitmix
DATABASE_USERNAME=fitmix
DATABASE_PASSWORD=your-password
```

### 3. 启动 Web

另开一个终端：

```bash
cd apps/web
npm ci
npm run dev
```

访问 `http://localhost:8857`。Vite 默认将 `/api` 请求代理到 8856 端口；可通过 `VITE_BACKEND_URL` 修改 API 地址。

### 构建 Web

```bash
cd apps/web
npm run build
```

构建产物位于 `apps/web/dist/`。

## API 概览

受保护接口使用 JWT 识别当前用户。

| 用途 | 接口 |
| --- | --- |
| 邮箱验证码与验证 | `POST /api/v1/auth/email/code`、`POST /api/v1/auth/email/verify` |
| 刷新会话与退出 | `POST /api/v1/auth/token/refresh`、`POST /api/v1/auth/logout` |
| 衣橱 | `/api/v1/wardrobe/items` |
| 图片解析 | `POST /api/v1/analysis-tasks`、`GET /api/v1/analysis-tasks?page=0&size=12`、`GET /api/v1/analysis-tasks/{taskId}`、`POST /api/v1/analysis-tasks/{taskId}/rerun` |
| 作品与生成详情 | `/api/v1/works`、`/api/v1/works/{workId}/image`、`/api/v1/works/{workId}/references/{role}/image` |

## 项目结构

```text
FitMix/
├─ apps/web/                 # React + Vite Web 客户端
│  ├─ public/materials/      # 本地图片素材和图库清单
│  └─ src/                   # 页面、API 客户端和多语言文案
├─ services/api/             # Spring Boot 模块化单体
│  └─ src/main/java/com/fitmix/
├─ docs/screenshots/         # README 使用的运行截图
├─ .env.example
├─ AGENTS.md
└─ README.md                 # 默认英文文档
```

开发和生产环境均从 Web 静态目录的 `/materials/` 读取图库清单与图片。

## 开发

运行后端检查：

```bash
cd services/api
mvn test
```

集成测试运行在 SQLite 内存库上，不需要本地数据库服务。它不覆盖 PostgreSQL 的专有行为；改动原生 SQL 或迁移时，请在两种数据库上各跑一遍受影响的接口。

数据库迁移按方言分开存放：`services/api/src/main/resources/db/migration/postgresql` 与 `.../sqlite`，Flyway 会按当前连接自动选择。

提交按功能点拆分，并使用 Conventional Commits，例如：

```text
feat(auth): add email verification login
feat(web): add local reference picker
fix(wardrobe): validate uploaded image type
docs: improve multilingual README
```

开发约定见 [`AGENTS.md`](AGENTS.md)。

## 图片素材与授权

代码与图片素材可能遵循不同授权。人脸、服装和姿势素材须遵守各自来源条款；不能仅凭软件许可证推断图片可以再分发或商用。

> 公开仓库前，请核对 [`NOTICE.md`](NOTICE.md) 与 `apps/web/public/materials/` 中实际文件是否一致，并逐类确认图片再分发授权。姿势和服装图片的来源条款禁止再分发。

## 开源发布检查

当前仓库根目录没有 `LICENSE` 文件，因此代码许可证尚未声明。现有 `NOTICE.md` 表示图库图片未随仓库发布，但 `apps/web/public/materials/` 目前实际包含图片。公开前须修正这两处，并确认图片的再分发权；姿势和服装来源条款禁止再分发图片。

## 多端路线

| 顺序 | 平台 | 状态 |
| ---: | --- | --- |
| 1 | Web | 开发中 |
| 2 | Windows | 规划中 |
| 3 | Android | 规划中 |
| 4 | 微信小程序 | 规划中 |
| 5 | macOS | 规划中 |
| 6 | iOS | 规划中 |
