# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A document management system (DMS): upload → Tika text extraction → Elasticsearch indexing → full-text search with highlighting. Three parts:

- `spring-app/` — Spring Boot 3.3 (Java 21) backend on port 8080; Oracle for metadata (source of truth), pluggable file storage (local disk or FTP), ES for the search index (derived, rebuildable)
- `frontend/` — Vue 3 + Vite + Element Plus SPA on port 5173 (dev proxy forwards `/api` to 8080)
- `scripts/` — .bat launchers plus the extracted ES 9.1.2 distribution (vendored binaries — do not edit or search `scripts/elasticsearch-*/`)

Docs and UI text are in Traditional Chinese.

## Commands

```bat
scripts\start-es.bat        REM Elasticsearch 9.1.2 on :9200
scripts\run-app.bat         REM backend on :8080 (resolves JDK, see below)
scripts\run-frontend.bat    REM Vite dev server on :5173
```

Backend directly (from `spring-app/`): `mvnw.cmd spring-boot:run`, `mvnw.cmd test -Dtest=Class#method`. After changing pom compiler flags run `mvnw.cmd clean` — incremental compile won't pick them up.
Frontend (from `frontend/`): `npm run dev`, `npm run build`.

There is no lint setup and currently no test code.

## Machine-local files (gitignored, required to run)

- `spring-app/src/main/resources/application-local.yml` — Oracle datasource credentials, `dms.auth.user-table`, storage root (currently `D:/upload`). The app defaults to profile `local` and fails at startup without it.
- `scripts/java-home.local.txt` — path to a JDK 17+ (this machine's default java is 1.8). `run-app.bat` resolves: `APP_JAVA_HOME` env → this file → `JAVA_HOME` → PATH, and rejects < 17.

## Architecture

Backend packages under `demo.dms`: `controller` → `service` → (`repository` for Oracle, `search/EsService` for ES, `storage/StorageService` for files). Key flows:

- **Upload** (`DocumentService.upload`): Oracle rows (Document + DocumentVersion, `@Transactional`) → `StorageService.store` at `{docId}/v{n}_{filename}` → Tika extract → ES index. ES failure doesn't fail the upload; the doc gets `indexStatus=PENDING` and `POST /api/admin/reindex` repairs it.
- **Search** (`SearchService`): ES query (multi-match on text+filename, keyword filters for category/tags, HTML-encoded highlight) then joins hits back to Oracle metadata; deleted docs are filtered out.
- **Versioning**: only the current version's text lives in ES; old versions remain downloadable via `DocumentVersion.storagePath`.
- **Delete** is a soft delete (status=DELETED) plus ES doc removal; files stay in storage.
- **Auth**: `AuthService` interface; the dev impl (`UserIdOnlyAuthService`) checks USER_ID existence via JdbcTemplate (no password check) and issues a JWT (`JwtService`, HS256). `JwtAuthFilter` + `SecurityConfig` protect everything except `/api/auth/**`. `Authentication#getName()` is the user id in controllers.
- ES index `dms-docs` is created once at startup (`EsService.ensureIndex`); mapping changes require `POST /api/admin/reindex` (drops and rebuilds from Oracle + storage).
- Frontend: JWT lives in Pinia + localStorage; `api/http.js` attaches it and redirects to login on 401. Preview/download fetch blobs via axios (iframes can't carry the Authorization header) and use object URLs.

## Gotchas that cost time before

- **MUI0USER is a PUBLIC SYNONYM** for `FUI0.FUI0_USER`. Never map it as a JPA entity: `ddl-auto=update` will create an empty local table in the connected schema that shadows the synonym (this happened; auth queries the real table via `dms.auth.user-table` and JdbcTemplate instead).
- The Oracle DB charset is ZHT16MSWIN950 — the `orai18n` dependency is required or connections fail with ORA-17056.
- This project uses the Spring Boot BOM, **not** `spring-boot-starter-parent`, so `-parameters` is enabled manually in maven-compiler-plugin (Spring 6.1 needs it for `@RequestParam` name inference) and the spring-boot-maven-plugin version must stay pinned.
- Keep .bat files ASCII-only with CRLF line endings — cmd parses them in the system codepage (CP950 here), so UTF-8 Chinese text corrupts the script.
- When testing APIs from Git Bash, pass Chinese JSON via `--data-binary @file.json` (UTF-8 file), not inline `-d` — the shell mangles it to CP950.
- This machine sets `NoDefaultCurrentDirectoryInExePath=1` system-wide: cmd will NOT find executables via the current directory, so .bat scripts must call sibling scripts with an explicit path (`call .\mvnw.cmd`, not `call mvnw.cmd`) or they fail with "is not recognized".
- No direct internet access: Maven wrapper / ES downloads time out. Maven must resolve from the local cache (`~/.m2/wrapper/dists`, `~/.m2/repository`); if `maven-wrapper.properties` points at an uncached version, copy an existing extracted dist into the hash dir the wrapper creates.
- The backend fails at startup if Elasticsearch isn't running (EsService.ensureIndex is an init method) — start ES first.
