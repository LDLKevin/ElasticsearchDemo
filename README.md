
# 文件管理系統 DMS（Elasticsearch 全文搜尋）

上傳文件 → Tika 抽取內文 → Elasticsearch 索引 → 全文搜尋（含高亮）。
以 **Oracle** 為 metadata 的 source of truth、**儲存層抽象**存放檔案本體（本機磁碟 / FTP 可切換）、**ES 索引可隨時重建**。

## 功能

- 上傳文件（PDF/Word/Excel/txt…），自動抽文字進 ES
- 全文搜尋內文與檔名，`<mark>` 高亮摘要，可依分類/標籤篩選
- 文件列表（分頁）、下載、刪除（軟刪除）
- 使用者自訂分類（可階層）、標籤（可即時新增）
- PDF / 圖片 / 純文字線上預覽
- 版本管理：上傳新版本、下載歷史版本，搜尋永遠對準目前版本
- 登入：查 Oracle 使用者表（開發階段 USER_ID 存在即通過）+ JWT
- `POST /api/admin/reindex` 一鍵重建 ES 索引

## 先決條件

- Windows 10/11
- **Java 17+（建議 21）**：後端用（找不到時見下方常見問題）
- **Node.js 18+**：前端用
- 可連線的 **Oracle**（含使用者表）；ES 由腳本啟動本機單機版

## 啟動步驟

```bat
scripts\start-es.bat        REM 1. 啟動 Elasticsearch（http://localhost:9200）
scripts\run-app.bat         REM 2. 啟動後端 API（http://localhost:8080）
scripts\run-frontend.bat    REM 3. 啟動前端（http://localhost:5173）
```

第一次啟動後端前，需建立本機設定檔 `spring-app/src/main/resources/application-local.yml`（不進版控）：

```yaml
spring:
  datasource:
    url: jdbc:oracle:thin:@<host>:<port>:<SID>
    username: <帳號>
    password: <密碼>
    driver-class-name: oracle.jdbc.OracleDriver
  jpa:
    hibernate:
      ddl-auto: update          # 開發環境自動建 DMS_* 資料表

dms:
  auth:
    user-table: FUI0.FUI0_USER  # 登入查核的使用者表（USER_ID 欄位）
  storage:
    type: local                 # local 或 ftp
    local-root: D:/upload       # type=local 時的根目錄
```

改用 FTP 存檔：`dms.storage.type: ftp` 並設定 `dms.storage.ftp.*`（host/port/username/password/base-dir）。

## 技術棧

| 分類 | 技術 | 版本 | 用途 |
|------|------|------|------|
| 語言 | Java | 21 | 後端開發語言 |
| 後端框架 | Spring Boot（web/data-jpa/security/validation） | 3.3.2 | REST API、ORM、認證 |
| 資料庫 | Oracle（ojdbc11 + orai18n） | 19c | 文件 metadata、版本、分類、標籤（source of truth） |
| 搜尋引擎 | Elasticsearch | 9.1.2 | 全文索引（衍生資料，可重建） |
| ES 客戶端 | elasticsearch-java | 9.1.2 | 官方 Java API Client |
| 文字抽取 | Apache Tika | 2.9.2 | 抽取內文、偵測 MIME |
| 認證 | JWT（jjwt 0.12） | - | 無狀態 API 認證 |
| 檔案傳輸 | commons-net（FTPClient） | 3.11 | FTP 儲存實作 |
| 前端 | Vue 3 + Vite + Element Plus + Pinia + vue-router + axios | - | SPA 管理介面 |

## 專案架構

```
dms/
├── scripts/                     啟動腳本 + ES 發行版
│   ├── start-es.bat / stop-es.bat
│   ├── run-app.bat              後端（自動找 Java 17+，見 java-home.local.txt）
│   └── run-frontend.bat         前端 dev server
├── spring-app/                  Spring Boot 後端
│   └── src/main/
│       ├── java/demo/dms/
│       │   ├── auth/            AuthService（可抽換）、JwtService、AuthController
│       │   ├── config/          SecurityConfig、JwtAuthFilter、EsConfig
│       │   ├── controller/      Document / Category / Tag / Search / Admin
│       │   ├── domain/          Document、DocumentVersion、Category、Tag（JPA）
│       │   ├── repository/      Spring Data JPA
│       │   ├── search/          EsService（索引/搜尋/高亮）、EsDoc
│       │   ├── service/         DocumentService、SearchService、ReindexService、TextExtractionService
│       │   └── storage/         StorageService → LocalStorageService / FtpStorageService
│       └── resources/
│           ├── application.yml          共用設定（無機敏資訊）
│           ├── application-local.yml    本機設定（DB 連線等，gitignore）
│           └── schema-oracle.sql        DMS_* 資料表參考 DDL
└── frontend/                    Vue 3 SPA
    └── src/
        ├── api/                 axios 封裝（JWT 攔截器）+ API 函式
        ├── stores/auth.js       登入狀態（Pinia + localStorage）
        ├── views/               LoginView、DocumentsView、SearchView
        └── components/          UploadDialog、VersionsDialog、PdfPreview
```

## 系統架構

```
Vue 3 SPA (5173)
   │ axios + JWT（dev 由 Vite proxy 轉 8080）
   ▼
Spring Boot API (8080)
   ├── Oracle ──── DMS_DOCUMENTS / DMS_DOCUMENT_VERSIONS / DMS_CATEGORIES / DMS_TAGS
   │               （metadata source of truth；登入查使用者表）
   ├── Storage ─── 本機磁碟或 FTP，路徑 {docId}/v{版本}_{檔名}
   └── ES (9200) ─ dms-docs 索引（內文 + 篩選欄位，衍生資料）
```

- **上傳**：存 Oracle（交易）→ 存檔案 → Tika 抽文字 → 索引 ES。ES 失敗不擋上傳，標記 `PENDING` 由 reindex 補。
- **搜尋**：ES multi-match（內文+檔名）+ 分類/標籤 filter + 分頁；高亮做 HTML encode 防 XSS；命中後以 Oracle metadata 為準。
- **刪除**：Oracle 軟刪除 + 移除 ES 文件；檔案保留可日後清理。
- **重建索引**：`POST /api/admin/reindex` 掃 Oracle ACTIVE 文件從儲存層重抽重索引。

## API 一覽

```
POST   /api/auth/login                          登入（回 JWT）
GET    /api/documents                           列表（page/size/categoryId/tag/filename）
POST   /api/documents                           上傳（multipart file + categoryId + tags）
GET    /api/documents/{id}                      明細 + 版本清單
GET    /api/documents/{id}/download?version=    下載（可指定版本）
GET    /api/documents/{id}/preview              inline 預覽
POST   /api/documents/{id}/versions             上傳新版本
DELETE /api/documents/{id}                      刪除（軟刪除）
GET    /api/search?q=&page=&size=&categoryId=&tags=   全文搜尋
GET/POST/PUT/DELETE /api/categories             分類 CRUD
GET    /api/tags                                標籤清單
POST   /api/admin/reindex                       重建 ES 索引
```

除 `/api/auth/**` 外皆需 `Authorization: Bearer <token>`。

## 常見問題

- **系統預設 Java 不是 17+**：`run-app.bat` 會依序找 `APP_JAVA_HOME` 環境變數 → `scripts\java-home.local.txt`（第一行寫 JDK 路徑，不進版控）→ 系統 `JAVA_HOME` → PATH，版本低於 17 會擋下並提示。
- **登入顯示帳號不存在**：確認 `dms.auth.user-table` 指到正確的使用者表。注意若該表是 PUBLIC SYNONYM，Hibernate 誤建的同名空表會遮蔽它，建議直接指定 `SCHEMA.TABLE` 本尊。
- **改了 ES mapping 沒生效**：索引只在不存在時建立；呼叫 `POST /api/admin/reindex` 重建。
- **ES 佔用太多記憶體**：修改 `scripts\elasticsearch-9.1.2\config\jvm.options` 的 `-Xms/-Xmx`。
- **無法自動下載 ES**：手動下載官方 zip 置於 `scripts` 目錄（檔名 `elasticsearch-9.1.2-windows-x86_64.zip`）再跑 `start-es.bat`。
- **中文斷詞**：預設 analyzer 中文效果一般，可安裝 IK 插件後調整 `EsService` 的 mapping analyzer 並 reindex：
  `elasticsearch-plugin.bat install https://release.infinilabs.com/analysis-ik/stable/elasticsearch-analysis-ik-9.1.2.zip`
