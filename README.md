<div align="center">

<img src="apps/web/public/fitmix-logo.svg" alt="FitMix logo" width="96" />

# FitMix

**Bring your wardrobe into a new frame.**

An open-source AI fashion creation and personal wardrobe project. Pick local face, garment and pose references, add a background, then create a new look. Upload an inspiration photo to extract garment, background and pose references.

<p>
  <img src="https://img.shields.io/badge/Web-React%20%2B%20Vite-646CFF?logo=vite&logoColor=white" alt="React and Vite" />
  <img src="https://img.shields.io/badge/API-Java%2021-ED8B00?logo=openjdk&logoColor=white" alt="Java 21" />
  <img src="https://img.shields.io/badge/Backend-Spring%20Boot-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/Languages-4-1D6F91" alt="Four interface languages" />
</p>

[English](README.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md)

[Features](#features) · [Screenshots](#screenshots) · [Architecture](#architecture) · [Quick start](#quick-start) · [Development](#development)

</div>

> **Project status: in development.** The Web client is under active development. Planned platforms, in order: Windows, Android, WeChat Mini Program, macOS and iOS.

## Features

| Feature | Status | Details |
| --- | --- | --- |
| Email-code sign-in | Implemented | Automatically creates an account after email verification; JWT access and refresh tokens |
| Local reference library | Implemented | Face, garment and pose references are served from the repository; upload a custom background |
| Outfit studio | Implemented | Select references, generate an outfit, and track runs or reopen completed works from the studio history |
| Save clothing to wardrobe | Basic flow | Upload clothing photos to a personal wardrobe |
| Image analysis | Implemented | Generate garment, pose and background references in parallel. Reopen past tasks, download results, or save them to the matching personal library in Outfit Studio. |
| Works | Implemented | Open a work to inspect its reference images, prompt, provider/model and generated image metadata |
| Internationalization | Implemented | English, Simplified Chinese, Traditional Chinese and Japanese |

## Screenshots

Screenshots below show the running desktop Web application as full-page captures, including content below the initial viewport. Open any image at full size.

| Sign-in | Image analysis |
| --- | --- |
| ![FitMix sign-in](docs/screenshots/01-sign-in.jpg) | ![FitMix image analysis](docs/screenshots/02-image-analysis.jpg) |

| Outfit studio | Reference picker |
| --- | --- |
| ![FitMix outfit studio](docs/screenshots/03-outfit-studio.jpg) | ![FitMix reference picker](docs/screenshots/04-reference-picker.jpg) |

| Wardrobe | Works |
| --- | --- |
| ![FitMix wardrobe](docs/screenshots/05-wardrobe.jpg) | ![FitMix works](docs/screenshots/06-works.jpg) |

### Additional full-page captures

| Latest works | Latest wardrobe |
| --- | --- |
| ![FitMix works with saved items](docs/screenshots/07-works-current.png) | ![FitMix wardrobe with saved items](docs/screenshots/08-wardrobe-current.png) |

| Latest image analysis | Image analysis history |
| --- | --- |
| ![FitMix image analysis](docs/screenshots/09-image-analysis-current.png) | ![FitMix image analysis history](docs/screenshots/10-image-analysis-history.png) |

## Technology

| Layer | Technology |
| --- | --- |
| Web client | React, Vite |
| API | Java 21, Spring Boot, Spring Security |
| Database and ORM | PostgreSQL or SQLite, MyBatis-Plus, Flyway |
| Image generation | Provider interface and router; OpenAI adapter is currently integrated, with `gpt-image-2` as the default model |
| File storage | Local storage; S3-compatible configuration is supported |

The backend is a modular monolith. Provider-specific authentication and request/response formats stay behind provider adapters so more image model vendors can be added without coupling vendor details to product features.

## Architecture

```mermaid
flowchart LR
  WEB[React Web] --> API[Spring Boot API]
  API --> DB[(PostgreSQL / SQLite)]
  API --> STORE[Local / S3-compatible storage]
  API --> ROUTER[ProviderRouter]
  ROUTER --> MODEL[OpenAI · gpt-image-2]
  WEB --> MATERIALS[Local reference library]
```

## Languages

The interface supports English (`en`), Simplified Chinese (`zh-CN`), Traditional Chinese (`zh-TW`) and Japanese (`ja`). English is the default language. Users can switch languages in the interface; the choice is remembered by the Web client. Locale messages are maintained in [`apps/web/src/i18n.jsx`](apps/web/src/i18n.jsx).

## Quick start

### Requirements

- JDK 21+
- Maven 3.9+
- Node.js 22+
- PostgreSQL 16, or SQLite 3 (no server required)

### 1. Get the source and configure the environment

```bash
git clone https://github.com/linyshdhhcb/FitMix.git
cd FitMix
cp .env.example .env
```

On Windows PowerShell:

```powershell
Copy-Item .env.example .env
```

Edit `.env` and configure the database connection, `AUTH_CODE_PEPPER`, `AUTH_JWT_SECRET` and `AUTH_REFRESH_TOKEN_PEPPER`. Email sign-in needs SMTP settings; for QQ Mail, `MAIL_PASSWORD` is the mailbox authorization code. Image generation needs `OPENAI_ENABLED=true` and `OPENAI_API_KEY`. Keep real secrets out of Git.

### 2. Start the API

SQLite is the default and requires no database server. The first start creates `services/api/fitmix.db` and applies the SQLite migrations. Keep `foreign_keys=on` in the URL so SQLite enforces foreign keys:

```bash
cd services/api
mvn spring-boot:run
```

The API listens on `http://localhost:8856` by default. Flyway applies database migrations at startup.

To use PostgreSQL instead, set these values in `.env` and create the database first:

```bash
DATABASE_URL=jdbc:postgresql://localhost:5432/fitmix
DATABASE_USERNAME=fitmix
DATABASE_PASSWORD=your-password
```

### 3. Start the Web client

In another terminal:

```bash
cd apps/web
npm ci
npm run dev
```

Open `http://localhost:8857`. Vite proxies `/api` requests to port `8856`; set `VITE_BACKEND_URL` to use another API address.

### Build the Web client

```bash
cd apps/web
npm run build
```

Build output is written to `apps/web/dist/`.

## API overview

Protected endpoints use JWT authentication.

| Purpose | Endpoint |
| --- | --- |
| Email code and verification | `POST /api/v1/auth/email/code`, `POST /api/v1/auth/email/verify` |
| Refresh and sign out | `POST /api/v1/auth/token/refresh`, `POST /api/v1/auth/logout` |
| Wardrobe | `/api/v1/wardrobe/items` |
| Image analysis | `POST /api/v1/analysis-tasks`, `GET /api/v1/analysis-tasks?page=0&size=12`, `GET /api/v1/analysis-tasks/{taskId}`, `POST /api/v1/analysis-tasks/{taskId}/rerun` |
| Works and generation details | `/api/v1/works`, `/api/v1/works/{workId}/image`, `/api/v1/works/{workId}/references/{role}/image` |

## Repository layout

```text
FitMix/
├─ apps/web/                 # React + Vite Web client
│  ├─ public/materials/      # Local reference images and catalog manifests
│  └─ src/                   # Views, API client and locale messages
├─ services/api/             # Spring Boot modular monolith
│  └─ src/main/java/com/fitmix/
├─ docs/screenshots/         # Runtime screenshots used in this README
├─ .env.example
├─ AGENTS.md
└─ README.md                 # English is the default documentation
```

The Web client loads library manifests and images from `/materials/` in both development and production builds.

## Development

Run backend checks with:

```bash
cd services/api
mvn test
```

The integration tests run on an in-memory SQLite database, so they need no local database server. They do not cover PostgreSQL-specific behaviour; when you change native SQL or a migration, run the affected endpoints against both databases.

Migrations are kept per dialect in `services/api/src/main/resources/db/migration/postgresql` and `.../sqlite`; Flyway picks the folder that matches the active connection.

Keep commits focused on one feature or fix and follow Conventional Commits, for example:

```text
feat(auth): add email verification login
feat(web): add local reference picker
fix(wardrobe): validate uploaded image type
docs: improve multilingual README
```

See [`AGENTS.md`](AGENTS.md) for repository development conventions.

## Image assets and licensing

Code and image assets may have different licenses. Face, garment and pose references remain subject to their respective source terms. Do not infer permission to redistribute or use an image commercially from the software license.

> Before making the repository public, reconcile [`NOTICE.md`](NOTICE.md) with the assets currently under `apps/web/public/materials/` and verify redistribution rights for every image set. The pose and garment source terms prohibit redistribution of those images.

## Open-source release checklist

This repository currently has no root `LICENSE` file, so its code license has not been declared. The existing `NOTICE.md` also says the image library is not included, while image files are currently present under `apps/web/public/materials/`. Resolve both issues before publishing the repository. In particular, the source terms for pose and garment images prohibit redistributing those images.

## Platform roadmap

| Order | Platform | Status |
| ---: | --- | --- |
| 1 | Web | In development |
| 2 | Windows | Planned |
| 3 | Android | Planned |
| 4 | WeChat Mini Program | Planned |
| 5 | macOS | Planned |
| 6 | iOS | Planned |
