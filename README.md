# FitMix（搭搭）

FitMix 是一个 AI 穿搭创作与个人衣橱应用。用户可以从脸、服装、姿势和背景素材中选择内容，交给图片模型生成穿搭作品；也可以拍摄自己的衣服，或从人物图片中生成可复用的服装、背景和姿势素材。

## 功能

- **组合生成**：选择脸、服装、姿势和可选背景，生成对应人物图像。
- **拍照存衣**：拍摄或选择已有衣服的照片，保存原图；可调用图片模型生成干净的单件服装素材，确认后加入云端衣橱。
- **图片解析**：上传一张人物图片，使用图片模型分别生成其中的服装素材、无人物背景和无脸人偶姿势图。
- **个人衣橱**：管理上传、生成和收藏的服装，支持多端同步。
- **作品管理**：保存、收藏、重新生成和导出穿搭作品。

## 平台与开发顺序

按以下顺序逐步发布：

1. Web
2. Windows
3. Android
4. 微信小程序
5. macOS
6. iOS

## 技术栈

### 客户端

| 平台 | 技术 |
| --- | --- |
| Web | React + Vite（首期使用轻量 JavaScript 组件，后续按共享类型演进到 TypeScript） |
| Windows、macOS | Tauri，复用 Web 应用 |
| Android、iOS | Capacitor，复用 Web 应用并接入相机、相册和文件系统 |
| 微信小程序 | Taro + React，单独适配页面，复用接口 SDK、类型和业务规则 |

Web、桌面和手机端以复用同一套界面为目标；微信小程序受运行环境限制，不强求复用 UI，只共享接口、数据模型、设计规范和无平台依赖的业务代码。

Web 首期已落地 Photography Darkroom 方向：邮箱验证码登录、图片解析异步任务、结果图展示、拍照存衣/衣橱列表均通过 `/api/v1` 接口访问；本地开发使用 Vite 代理到 Spring Boot API。

### 服务端

- Java + Spring Boot
- Spring Security + JWT，使用邮箱验证码免密码登录
- Spring `RestClient` 调用图片模型 API
- PostgreSQL
- MyBatis-Plus
- Flyway 数据库迁移
- S3 兼容对象存储，生产环境可使用阿里云 OSS 或腾讯云 COS
- OpenAPI 生成 TypeScript 客户端

首期采用**模块化单体**，不拆微服务，不引入 Python、PyTorch 和独立图像处理服务。Redis、消息队列等基础设施只在实际负载需要时增加。

数据访问统一使用 MyBatis-Plus。实体、Mapper、Service 和查询对象按业务模块组织；复杂查询使用显式 SQL 或 XML，不引入 Spring Data JPA，也不同时维护两套 ORM。数据库表结构和基础数据变更统一由 Flyway 管理。

### 图片模型

图片提取、编辑与穿搭生成统一通过图片模型完成，默认使用 OpenAI 的 `gpt-image-2`，同时在代码结构上支持接入其他厂商。模型名称、接口地址和供应商配置保存在服务端，客户端不写死模型，也不保存服务端 API Key。

参考 Mirra，后续可能接入 OpenAI、Google Gemini、火山方舟、xAI、OpenRouter、EveryAPI、阿里云百炼、Azure OpenAI、自建服务和其他 OpenAI 兼容服务。这些厂商并不完全使用同一种协议：请求格式、鉴权方式、参考图片传递方式、模型列表、输出格式和错误结构都可能不同，因此不能只通过修改 `baseUrl` 处理所有厂商。

### 默认素材来源

FitMix 提供 Mirra 默认素材图库的外部入口。图库图片不随仓库发布，前端只展示链接和条款摘要；后续如接入单项素材引用，也必须遵守来源方的单项使用限制。

| 槽位 | 图库 | 条款摘要 |
| --- | --- | --- |
| 姿势 | [POSE-DB-01](https://ai-pose-gallery.pages.dev/) | 免费使用（含商用）；禁止再分发、批量下载或使用工具自动下载 |
| 服装 | [COSTUME-DB-01](https://ai-costume-gallery.pages.dev/) | 免费使用（含商用）；禁止再分发、批量下载或使用工具自动下载 |
| 人脸 | [FACE REFERENCE](https://ai-portrait-gallery.pages.dev/) | CC0；请勿用于冒充现实中的具体人物或不当内容 |

完整的第三方内容说明见 [`NOTICE.md`](NOTICE.md)。

## 总体架构

```text
React Web ───────────┐
Tauri Desktop ───────┤
Capacitor Mobile ────┼──► Spring Boot API ──► gpt-image-2
Taro 微信小程序 ─────┘          │
                         ┌──────┴──────┐
                     PostgreSQL    OSS/COS/S3
                      业务数据       图片文件
```

PostgreSQL 保存用户、衣橱、作品、素材引用和任务状态等结构化数据；对象存储保存原图、服装图、背景图、姿势图和生成作品。客户端本地存储只用于缓存和未提交草稿，服务端数据是多端同步的数据源。

## 登录与账号

FitMix 使用**邮箱验证码免密码登录**，不要求用户创建或记忆密码：

```text
输入邮箱
   │
   ├──► 服务端生成一次性验证码
   ├──► 通过邮件服务发送验证码
   ├──► 用户提交邮箱和验证码
   └──► 验证成功，签发 Access Token 和 Refresh Token
```

- 验证码只保存摘要，不以明文写入数据库或日志。
- 验证码设置较短有效期，并且只能成功使用一次。
- 对同一邮箱、IP 和设备限制发送及验证频率，连续失败后临时锁定。
- 请求验证码时统一返回成功提示，避免泄露某个邮箱是否已经注册。
- 首次验证成功时自动创建账号，以后验证成功时登录已有账号。
- Access Token 使用较短有效期；Refresh Token 支持轮换、撤销和设备级退出。
- Web 将 Refresh Token 放在 `HttpOnly`、`Secure` Cookie 中；原生端放在系统安全存储中。
- 邮箱经过规范化并建立唯一索引；更换邮箱时必须重新验证新邮箱。
- 微信小程序后续可以绑定微信身份，但仍以同一个 FitMix 用户账号保存衣橱和作品。

已实现的服务端接口：

```text
POST /api/v1/auth/email/code       # 发送登录验证码
POST /api/v1/auth/email/verify     # 验证并登录
POST /api/v1/auth/token/refresh    # 刷新登录状态
POST /api/v1/auth/logout           # 撤销当前会话
```

当前后端已实现验证码生成、摘要存储、QQ SMTP 发送、发送频率限制、失败次数限制、首次登录自动创建用户、JWT Access Token、Refresh Token 轮换/重放撤销和统一错误响应。查询登录设备及退出指定设备尚未实现。

## 核心流程

### 拍照存衣

```text
拍照或选择图片
    │
    ├──► 保存原始服装照片
    │
    └──► 可选调用 gpt-image-2
             │
             └──► 生成无人穿着的干净服装素材
                         │
                    用户确认后入库
```

生成时要求模型尽量保持服装的颜色、材质、图案和剪裁，移除人物、手、衣架和环境背景。原图始终保留，模型结果需要用户确认，避免生成结果改变服装细节。

### 图片解析

用户上传一张包含主要人物的图片后，服务端创建异步任务，分别调用三次图片模型：

```text
人物原图
 ├──► 生成独立、完整、无人穿着的服装素材图
 ├──► 移除人物并自然补全场景，生成无人物背景图
 └──► 生成保持原姿势、朝向和机位的无脸人偶姿势图
```

首期只处理一名主要人物。三项结果独立保存、独立展示，也可以单独重新生成。这里的“姿势提取”是生成姿势参考图，不进行人体关键点识别。

### 异步任务

图片模型响应时间较长，上传接口不等待最终结果：

```text
POST /api/v1/analysis-tasks
    │
    ├──► 保存原图并创建任务
    ├──► 立即返回 taskId
    ├──► 后台执行模型请求
    └──► 客户端通过查询接口轮询状态
```

任务状态：

```text
PENDING → PROCESSING → COMPLETED
                     → PARTIAL_SUCCESS
                     → FAILED
```

服务端记录每个子任务的状态、尝试次数和稳定错误码；单项失败不会覆盖已经成功的结果。单项重试接口与 SSE 推送属于后续功能。

已实现的素材、解析与作品接口：

```text
GET  /api/v1/material-catalogs/{slot}                    # 实时读取 FACE/GARMENT/POSE 图库目录
POST /api/v1/wardrobe/items                              # 上传服装原图
GET  /api/v1/wardrobe/items                              # 查询个人衣橱
GET  /api/v1/wardrobe/items/{itemId}/original            # 下载服装原图
POST /api/v1/analysis-tasks                              # 上传人物图并创建异步任务
GET  /api/v1/analysis-tasks/{taskId}                     # 查询任务和三个子结果
GET  /api/v1/analysis-tasks/{taskId}/results/{type}/image # 下载生成结果
POST /api/v1/works                                         # 上传四类参考图并生成一套造型
GET  /api/v1/works                                         # 查询当前用户的作品
GET  /api/v1/works/{workId}/image                          # 下载作品图片
```

图库目录接口只读取索引和缩略图元数据；用户点击生成时，服务端才按素材 ID 单项读取对应原图，不批量下载图库内容。

上述接口均按 JWT 中的用户 ID 隔离数据。上传支持 JPEG、PNG 和 WebP，默认限制 10 MB。

## 后端开发

后端位于 `services/api`，要求 JDK 21 和 Maven。执行测试：

```bash
cd services/api
mvn test
```

集成测试运行在 H2 的 PostgreSQL 兼容模式上，不依赖本地数据库，因此 PostgreSQL 专有的类型推断和语法不会被它发现。改动原生 SQL 时，请在本地 PostgreSQL 上实际跑一遍相关接口再提交。

本地开发不需要在 IDE 中逐条设置环境变量：`application.yml` 通过 `spring.config.import` 读取仓库根目录的 `.env`，按 properties 格式解析，文件不存在时忽略。系统环境变量优先级更高，生产环境仍以部署时注入的变量为准。

本地启动前至少需要 PostgreSQL，并配置 `AUTH_CODE_PEPPER`、`AUTH_JWT_SECRET` 和 `AUTH_REFRESH_TOKEN_PEPPER`。邮件默认使用 QQ 邮箱的 `smtp.qq.com:465` SSL SMTP；通过 `MAIL_USERNAME`、`MAIL_FROM` 配置邮箱，通过 `MAIL_PASSWORD` 配置 QQ 邮箱授权码（不是 QQ 密码）。

图片模型默认路由到 `openai/gpt-image-2`。实际调用前设置 `OPENAI_ENABLED=true` 和 `OPENAI_API_KEY`；图片编辑使用 OpenAI Image API，参考图片从对象存储读取。对象存储本地开发默认使用 `local`，生产环境设置 `STORAGE_TYPE=s3` 并提供 S3/OSS/COS 兼容配置。完整环境变量见 `.env.example`，真实授权码、API Key 和对象存储密钥不得提交到仓库。

## 日志

服务端使用 Logback 同时输出到控制台和文件。文件按“日期/类别”分目录，便于按天归档和按模块排障：

```text
logs/<yyyy-MM-dd>/<类别>/<类别>.log
```

类别由 logger 名称自动推断，业务代码只需按类声明 logger，不需要任何额外配置：

```java
private static final Logger log = LoggerFactory.getLogger(WardrobeService.class);
```

| 目录 | 来源 |
| --- | --- |
| `auth`、`user`、`wardrobe`、`analysis`、`provider`、`storage` | `com.fitmix.<模块>` 下的 logger |
| `common` | `com.fitmix.common` 下的 logger |
| `api` | HTTP 访问日志，由 `RequestLoggingFilter` 记录方法、路径、状态码和耗时 |
| `error` | 所有 ERROR 及以上日志的汇总副本，包含堆栈 |
| `app` | 兜底目录，Spring、Hibernate、Tomcat 等框架日志 |

日志根目录由 `fitmix.logging.dir` 控制，默认 `logs`，可用环境变量 `LOG_DIR` 覆盖。单文件达到 50 MB 滚动，按天压缩并保留 30 天，普通日志总上限 3 GB，ERROR 汇总 1 GB。目录按需创建，业务模块开始写日志后才会出现对应类别目录。

访问日志只记录方法、路径、状态码和耗时，不记录请求头、查询串和请求体，`/actuator/health` 不记录。日志中不得出现 API Key、邮箱验证码、Access/Refresh Token、完整 Prompt 和用户图片内容；排查具体请求时通过业务日志中的任务 ID 或用户 ID 关联，而不是记录请求体。

## 服务端模块

```text
services/api/src/main/java/com/fitmix/
├─ auth/              # 邮箱验证码、JWT 与会话
├─ user/              # 用户与账号
├─ wardrobe/          # 个人衣橱与拍照存衣
├─ analysis/          # 图片解析任务
├─ generation/        # 造型生成与作品管理
├─ provider/          # 图片模型统一协议、OpenAI 适配与路由
├─ storage/           # 本地及 S3/OSS/COS 兼容对象存储
└─ common/            # 公共异常、配置和工具
```

作品删除、收藏、重新生成、微信身份绑定和模型调用记录仍在规划中，新增时继续按业务模块建立独立包。

## 多模型厂商设计

业务功能与模型协议必须分层：

```text
图片解析 / 拍照存衣 / 穿搭生成
                │
         业务编排与 Prompt
                │
       ImageGenerationPort
                │
         ProviderRouter
                │
  ┌─────────────┼──────────────┐
OpenAI       Gemini         Seedream ...
Adapter      Adapter         Adapter
```

`analysis` 和 `generation` 模块决定要生成什么、使用哪些参考图以及如何组织 Prompt；`provider` 模块只负责把统一请求转换为各厂商协议，并将响应和错误转换回统一格式。业务代码不得直接拼接厂商 URL、请求头或 JSON。

### 统一生成接口

```java
public interface ImageGenerationPort {
    GenerationResult generate(GenerationCommand command);
}
```

`GenerationCommand` 使用与厂商无关的统一字段：

```text
purpose          业务用途：服装、背景、姿势或穿搭作品
operation        GENERATE 或 EDIT
prompt           最终业务提示词
referenceImages  有顺序的参考图片列表
count            输出数量
size             期望尺寸或宽高比
quality          期望质量
background       AUTO、OPAQUE 或 TRANSPARENT
provider         指定厂商；为空时使用服务端路由
model            指定模型；为空时使用该用途的默认模型
idempotencyKey   业务幂等键
```

### 协议适配器

当前已实现 `OpenAiImageProviderAdapter`，对接 OpenAI Image API 的生成与编辑端点。EveryAPI 等 OpenAI 兼容服务是否可复用该适配器，需要按其鉴权、字段和响应兼容程度验证；后续厂商分别实现适配器，避免在一个类中不断增加 `if/else`：

```text
provider/
├─ application/
│  ├─ ProviderRouter
│  ├─ ProviderService
│  └─ GenerationCallService
├─ domain/
│  ├─ ProviderDefinition
│  ├─ ModelDefinition
│  ├─ ModelCapabilities
│  ├─ GenerationCommand
│  └─ GenerationResult
├─ adapter/
│  ├─ openai/OpenAiImageProviderAdapter
│  ├─ azure/AzureOpenAiAdapter
│  ├─ gemini/GeminiAdapter
│  ├─ seedream/SeedreamAdapter
│  ├─ xai/XaiAdapter
│  ├─ openrouter/OpenRouterAdapter
│  └─ dashscope/DashScopeAdapter
└─ persistence/
   ├─ ProviderMapper
   ├─ ModelMapper
   └─ GenerationCallMapper
```

每个适配器负责：

- 请求地址和鉴权请求头。
- multipart、JSON、Base64、Data URI 或远程 URL 等图片传递方式。
- 厂商特有的尺寸、数量、质量和参考图限制。
- 连接测试与可用模型查询；不支持模型查询的厂商明确返回 `UNSUPPORTED`。
- Base64、图片 URL 等不同响应形式的统一下载和入库。
- 厂商错误转换为统一错误类型。

### 能力声明

每个模型保存能力信息，路由前先检查能力，不把不支持的请求发给厂商：

```text
GENERATE                 文生图
EDIT                     参考图编辑
MULTI_IMAGE_REFERENCE    多参考图
TRANSPARENT_BACKGROUND   透明背景
MULTIPLE_OUTPUTS         一次生成多张
MODEL_DISCOVERY          查询模型列表
CONNECTION_TEST          连接测试
```

模型能力还应包含最大参考图数量、支持的格式、尺寸、宽高比、单图大小和请求超时。能力数据由服务端维护，不交给客户端判断。

### 厂商配置与密钥

后续管理动态厂商配置时，计划由 MyBatis-Plus 管理以下核心表：

```text
ai_provider          厂商、协议、地址、启用状态和优先级
ai_model             模型名称、默认参数和能力声明
ai_provider_route    不同业务用途的主厂商、模型和备用路由
ai_generation_call   每次调用的厂商、模型、耗时、状态和错误分类
```

API Key 不以明文保存在业务表中。数据库只保存密钥引用，真实密钥放在部署环境变量或云密钥管理服务中；日志、异常和接口响应必须对密钥脱敏。

### 路由与错误处理

- 不同业务用途可以选择不同默认模型，例如服装提取与最终穿搭生成使用不同的质量配置。
- 不因一次普通失败就静默切换厂商；只有服务端明确配置备用路由时才允许降级。
- 超时后无法判断厂商是否已经计费时，不自动重试；先根据幂等键和调用记录避免重复扣费。
- 统一错误分类为 `AUTH`、`RATE_LIMIT`、`SAFETY`、`INVALID_REQUEST`、`TIMEOUT`、`UPSTREAM` 和 `NO_IMAGE`。
- 安全策略拒绝单独记录为 `SAFETY`，前端显示合适提示，不暴露厂商原始错误和内部配置。
- 每次调用记录业务任务、厂商、模型、请求用途、耗时、结果数量和错误分类，便于排障与成本统计，但不在普通日志中记录原图和完整 Prompt。

默认路由连接 `gpt-image-2`。以后增加厂商时，新增协议适配器和配置即可，不修改衣橱、图片解析、穿搭生成和作品模块。

## 计划中的项目结构

```text
FitMix/
├─ apps/
│  ├─ web/                 # React Web 主应用
│  ├─ desktop/             # Tauri：Windows、macOS
│  ├─ mobile/              # Capacitor：Android、iOS
│  └─ weapp/               # Taro 微信小程序
├─ packages/
│  ├─ api-sdk/             # OpenAPI 生成的 TypeScript SDK
│  ├─ domain/              # 客户端共享业务类型和规则
│  ├─ design-tokens/       # 颜色、字号、间距等设计变量
│  └─ shared/              # 校验、工具和国际化文案
├─ services/
│  └─ api/                 # Spring Boot 模块化单体
└─ infra/                  # Docker、部署和环境配置
```

## 设计原则

- 图片和作品以云端存储为准，支持所有系统端同步。
- 账号默认使用邮箱验证码免密码登录，验证码和会话必须支持过期、限流与撤销。
- 客户端不保存平台的模型 API Key，所有模型请求由服务端发起。
- 原始图片与模型生成图片分开保存，生成结果必须允许用户确认和重新生成。
- 当前上传经过应用服务器；进入生产优化阶段后改用对象存储预签名地址。
- 模型和对象存储都通过适配层接入，业务功能不得依赖单一供应商协议。
- 模型路由必须先校验能力，所有厂商响应和错误必须归一化后再进入业务模块。
- 所有外部请求设置超时、重试上限和幂等标识，避免重复扣费或生成重复作品。
- 用户可以删除原图、解析素材和作品；服务端同步删除数据库记录及对象存储文件。

## 与 Mirra 的关系

FitMix 参考 Mirra 的素材组合、模型供应商适配、作品管理和多端布局，但不沿用其纯本地存储架构。Mirra 没有账号、数据库和自建服务端；FitMix 使用 Spring Boot、PostgreSQL 和对象存储，为 Web、桌面、手机及微信小程序提供统一账号和跨端数据同步。

## 开源协议

MIT

