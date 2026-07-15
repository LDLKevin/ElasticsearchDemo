# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A no-Docker Windows demo of file search on Elasticsearch: upload a file → Apache Tika extracts text → index into ES → search with highlighting. Three parts:

- `spring-app/` — Spring Boot 3.3 (Java 21) Maven backend, REST API on port 8080
- `web/index.html` — single static test page (open directly in a browser; calls `http://localhost:8080/api`)
- `scripts/` — .bat scripts to download/start/stop a local single-node Elasticsearch 9.1.2 (security disabled) on port 9200, plus extracted ES distributions (`elasticsearch-9.1.2/`, and a leftover `elasticsearch-8.13.4/` — vendored binaries, do not edit or search these)

Docs and UI text are in Traditional Chinese.

## Commands

Run Elasticsearch first, then the app (both from repo root):

```bat
scripts\start-es.bat     REM downloads ES if missing, disables security, starts it
scripts\run-app.bat      REM cd spring-app && mvnw spring-boot:run
scripts\stop-es.bat      REM kills the ES console window by title
```

Direct Maven usage (from `spring-app/`):

```bat
mvnw.cmd spring-boot:run
mvnw.cmd test
mvnw.cmd test -Dtest=ClassName#methodName   REM single test
mvnw.cmd package
```

There is no lint setup and currently no test code.

On this machine the default `java`/`JAVA_HOME` is 1.8; the app needs Java 21. `run-app.bat` sets `JAVA_HOME` to the STS-bundled JDK 21 (`D:\IDE\sts-4.30.0.RELEASE\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_21.0.6.v20250130-0529\jre`) — do the same when invoking Maven directly.

## ES version

Everything is aligned on Elasticsearch **9.1.2**: the version in `scripts/start-es.bat`/`stop-es.bat`, the extracted distribution in `scripts/`, and the `elasticsearch-java` client in `spring-app/pom.xml`. When bumping the ES version, update all three together (the stop script matches the ES console window by a version-containing title).

## Architecture

All backend code is in `spring-app/src/main/java/demo/esfilesearch/` (~6 small files). The flow:

1. `ApiController` (`/api/upload`, `/api/search`, `@CrossOrigin`) →
2. `FileService.saveAndExtract` — saves the upload to `./uploads` (relative to where the app runs) as `{uuid}_{originalName}`, detects MIME and extracts text with Tika, returns a `Doc` record →
3. `EsService.indexDoc` — indexes into the `docs` index and force-refreshes so results are immediately searchable.

Key behaviors that span files:

- `EsService.ensureIndex` (`@PostConstruct`) creates the `docs` index with an inline JSON mapping **only if it doesn't exist** — changing the mapping requires deleting the index or reindexing; restarting the app is not enough. This is also where the README says to switch the analyzer if the IK Chinese-tokenizer plugin is installed.
- Search is a bool/should multi-match over `text` and `filename` with `<mark>` highlighting on `text`; the controller flattens hits into `{id, score, filename, path, mime, snippet}` for the frontend.
- Configuration lives in `application.yml` (`elasticsearch.hosts`, `elasticsearch.index`, `app.upload-dir`, server port). The ES client is a plain `ElasticsearchClient` bean built in `EsConfig` — no Spring Data.
- The frontend has the API base URL hardcoded as `http://localhost:8080/api`; changing the server port means updating `web/index.html` too.
