# FitMix repository instructions

These instructions apply to the entire repository.

## Product and architecture

- Treat `README.md` as the product and architecture source of truth. Update it when an implementation decision changes.
- Build the product in this order: Web, Windows, Android, WeChat Mini Program, macOS, iOS.
- Keep the backend as a modular monolith until measured load or operational needs justify another process.
- Keep image-analysis business flows separate from image-provider protocols. Business modules call `ImageGenerationPort`; only provider adapters know vendor URLs, headers, payloads, and response formats.

## Repository layout

- Put deployable applications in `apps/`.
- Put shared TypeScript packages in `packages/`.
- Put the Java backend in `services/api/`.
- Put deployment and local infrastructure in `infra/`.
- Do not copy code from `mirra-main`; it is a reference project outside this repository. Reimplement only the behavior FitMix needs and preserve all applicable license and asset restrictions.

## Java backend

- Use Java 21, Maven, Spring Boot, MyBatis-Plus, PostgreSQL or SQLite, and Flyway.
- Use package-by-feature under `com.fitmix`; do not create repository-wide `controller`, `service`, or `mapper` dumping-ground packages.
- Keep controllers thin. Put orchestration in application services and external protocols behind interfaces.
- Use MyBatis-Plus for persistence. Use explicit SQL or mapper XML for complex queries. Do not add Spring Data JPA or a second ORM.
- Keep SQL portable across PostgreSQL and SQLite where practical. Maintain dialect-specific Flyway migrations under `db/migration/postgresql` and `db/migration/sqlite`, and test both dialects when changing migrations or native SQL.
- Change database structure only through a new Flyway migration. Never edit an already released migration.
- Validate every external request at the API boundary and return a stable error code through the common error response.
- Use UTC `Instant` for persisted timestamps and UUIDs for externally visible identifiers.
- Never log API keys, email verification codes, access tokens, refresh tokens, complete prompts, or user image contents.
- Keep provider credentials in environment variables or a secret manager. Database rows may contain only secret references.
- Do not retry a possibly billable image request after an ambiguous timeout unless the provider offers a verified idempotency mechanism.

## Authentication

- Login is passwordless email verification-code login.
- Store only a one-way digest of each verification code, enforce expiry, one-time use, rate limits, and attempt limits.
- Do not reveal whether an email address is already registered.
- Keep access tokens short lived. Rotate and revoke refresh-token sessions.
- Use secure `HttpOnly` cookies for browser refresh tokens and platform secure storage for native clients.

## Tests and verification

- Add or update tests with every behavior change.
- Prefer focused unit tests for domain and application logic and integration tests for Flyway, MyBatis-Plus, security, and provider HTTP adapters.
- Provider adapters must be tested against a local fake HTTP server; tests must not call paid or live model APIs.
- From `services/api`, run `mvn test` before committing backend changes.
- Do not claim native behavior is verified from browser-only tests.

## Git and commits

- Make one focused commit per functional change. Do not accumulate unrelated features into a single commit.
- Use Conventional Commits, for example:
  - `docs: add repository development guidelines`
  - `chore(api): bootstrap Spring Boot service`
  - `feat(auth): add email verification challenge`
  - `feat(provider): add OpenAI-compatible image adapter`
  - `fix(auth): reject consumed verification codes`
- Keep formatting-only changes separate from behavior changes.
- Do not mix refactoring with a feature unless the refactoring is required for that feature and stays within the same module.
- Before each commit, inspect `git diff --staged` and run the smallest relevant verification command.
- Never commit IDE state, local environment files, credentials, generated secrets, build output, or user images.
- Do not amend, squash, rebase, or rewrite commits unless the user explicitly requests it.

## Documentation

- Keep documentation concise and consistent with the code that exists now; label planned functionality as planned.
- Record required environment variables without committing their values.
- When adding a provider, document its protocol, capabilities, required secret reference, limits, and test strategy.
