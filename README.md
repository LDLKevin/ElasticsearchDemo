
# Elasticsearch File Search DEMO (Windows, No Docker)

這是一個免 Docker 的快速 DEMO 套裝：
- 以 **Windows** 為主（.bat 腳本）；macOS/Linux 也可參考內容自行啟動。
- 會自動下載並啟動 **Elasticsearch 9.1.2（單機模式、無安全驗證）**
- 帶一個 **Spring Boot** 後端（Java 21），支援：上傳檔案 → Tika 抽文字 → 索引 ES → 搜尋 + 高亮
- 帶一個 **簡單前端** `web/index.html` 供你測試上傳與搜尋

> 注意：本套裝 **不含** Elasticsearch 二進位檔。首次執行 `scripts/start-es.bat` 會嘗試自動下載。
> 若無法下載，請手動將官方 zip 檔放在 `elasticsearch-9.1.2-windows-x86_64.zip`（與 start-es.bat 同層）後再重試。

## 先決條件
- Windows 10/11
- **Java 21（或 Java 17 以上）**（給 Spring Boot 用；Elasticsearch 內含自己的 JDK 會自動使用）
- （建議）有網路，以便首次自動下載 ES 與 Maven 依賴

## 一鍵步驟
1. **啟動 ES**
   ```bat
   scripts\start-es.bat
   ```
   啟動後用瀏覽器開 `http://localhost:9200` 應該能看到版本資訊。

2. **啟動 Spring Boot**
   ```bat
   scripts\run-app.bat
   ```
   第一次會下載 Maven wrapper 與依賴，稍等完成後 API 會在 `http://localhost:8080`。

3. **開前端頁**
   - 直接雙擊 `web\index.html`，或用任何靜態伺服器開啟。
   - 先 **上傳** 一些 txt/pdf/csv，再在搜尋框輸入關鍵字測試。

## 停止
- 關閉 ES 視窗或執行：
  ```bat
  scripts\stop-es.bat
  ```

## 技術棧

| 分類 | 技術 | 版本 | 用途 |
|------|------|------|------|
| 語言 | Java | 21 | 後端開發語言 |
| 後端框架 | Spring Boot（spring-boot-starter-web） | 3.3.2 | REST API、內嵌 Tomcat |
| 搜尋引擎 | Elasticsearch | 9.1.2 | 全文檢索、索引儲存（單機、無安全驗證） |
| ES 客戶端 | elasticsearch-java | 9.1.2 | 官方 Java API Client，與 ES 溝通 |
| 文字抽取 | Apache Tika（core + parsers-standard） | 2.9.2 | 從 txt/pdf/docx/csv 等檔案抽取純文字與偵測 MIME |
| JSON 處理 | Jackson（含 jsr310 模組） | 隨 Spring Boot | 序列化 `Doc`（含 `Instant` 日期）進 ES |
| 建置工具 | Maven（wrapper） | 3.9.9 | 依賴管理與建置 |
| 前端 | 原生 HTML / CSS / JavaScript（fetch API） | - | 單一靜態頁，無任何框架與打包工具 |

## 專案架構

```
dms/
├── scripts/                          啟動/停止腳本 + ES 發行版
│   ├── start-es.bat                  下載（如缺）並啟動 ES 9.1.2，寫入 demo 用設定
│   ├── stop-es.bat                   依視窗標題關閉 ES
│   ├── run-app.bat                   設定 JAVA_HOME 後以 Maven 啟動 Spring Boot
│   └── elasticsearch-9.1.2/          解壓後的 ES（含自帶 JDK）
├── spring-app/                       Spring Boot 專案（Maven）
│   ├── pom.xml
│   └── src/main/
│       ├── java/demo/esfilesearch/
│       │   ├── EsFileSearchApplication.java   啟動類
│       │   ├── config/EsConfig.java           建立 ElasticsearchClient Bean（含 JavaTimeModule）
│       │   ├── controller/ApiController.java  REST 端點：POST /api/upload、GET /api/search
│       │   ├── service/FileService.java       存檔到 uploads/ + Tika 抽文字 → 產生 Doc
│       │   ├── service/EsService.java         建索引（@PostConstruct）、寫入文件、搜尋 + 高亮
│       │   └── model/Doc.java                 文件 record（id/filename/mime/path/text/tags/uploadedAt）
│       └── resources/application.yml          port、uploads 目錄、ES 位址與索引名
└── web/
    └── index.html                    測試頁（上傳 / 搜尋，API 位址寫死 localhost:8080）
```

分層很單純：`Controller → Service → ES Client`，沒有資料庫，檔案本體存在 `spring-app/uploads/`，全文與 metadata 存在 ES 的 `docs` 索引。

## 系統架構

```
┌──────────────────┐         ┌─────────────────────────────┐         ┌──────────────────────┐
│   瀏覽器          │  HTTP   │   Spring Boot (port 8080)   │  HTTP   │ Elasticsearch (9200) │
│  web/index.html  │ ──────► │                             │ ──────► │  單機、無安全驗證      │
│  （fetch API）    │ ◄────── │  ApiController (@CrossOrigin)│ ◄────── │  索引：docs           │
└──────────────────┘  JSON   │       │                     │  JSON   └──────────────────────┘
                             │       ├─ FileService ──► spring-app/uploads/（檔案本體）
                             │       │      └─ Apache Tika（抽文字、偵測 MIME）
                             │       └─ EsService ───► elasticsearch-java client
                             └─────────────────────────────┘
```

**上傳流程**（`POST /api/upload`）
1. 前端以 multipart form 上傳檔案
2. `FileService` 將檔案以 `{UUID}_{原檔名}` 存到 `uploads/`
3. Tika 偵測 MIME 並抽取純文字，組成 `Doc` record
4. `EsService` 將 `Doc` 索引進 ES 的 `docs` 索引並立即 refresh（上傳完馬上可搜）

**搜尋流程**（`GET /api/search?q=...`）
1. `EsService` 以 bool/should 的 multi-match 同時比對 `text` 與 `filename` 欄位
2. ES 回傳命中結果與 `text` 欄位的 `<mark>` 高亮片段
3. Controller 攤平成 `{id, score, filename, path, mime, snippet}` 給前端渲染

**索引 mapping**：應用啟動時 `EsService.ensureIndex()` 檢查 `docs` 索引是否存在，不存在才依內嵌 JSON 建立（`text` 為 text 型別、其餘為 keyword/date）。**修改 mapping 後需刪除索引重建**，只重啟應用不會生效。

## 進階：中文分詞（IK）
- 本 DEMO 使用預設 analyzer 也可運作；若要更好的中文切詞：
  1) 啟動後安裝 IK 插件（版本需對應 ES 版本）：
     ```bat
     cd elasticsearch-9.1.2\bin
     elasticsearch-plugin.bat install https://release.infinilabs.com/analysis-ik/stable/elasticsearch-analysis-ik-9.1.2.zip
     ```
  2) 重啟 ES，並調整 Spring 啟動時建立 mapping 的 analyzer（見 `EsService.ensureIndex`）。

## 常見問題
- **系統預設 Java 不是 17+**：`run-app.bat` 會依序找 `APP_JAVA_HOME` 環境變數 → `scripts\java-home.local.txt`（第一行寫 JDK 路徑，此檔不進版控）→ 系統 `JAVA_HOME` → PATH 上的 java，版本低於 17 會擋下並提示。用前兩種方式即可指定 JDK，不必改系統設定。
- **ES 佔用太多記憶體**：修改 `elasticsearch-9.1.2\config\jvm.options`，將 `-Xms`/`-Xmx` 調為 `512m`。
- **無法自動下載 ES**：手動下載官方 zip 置於 `scripts` 目錄，檔名 `elasticsearch-9.1.2-windows-x86_64.zip`，再跑 `start-es.bat`。
- **8080/9200 被佔用**：自行修改 `application.yml` 或 `start-es.bat` 中的設定/參數。

1. scripts\start-es.bat — 已對齊到 9.1.2，因為 scripts\elasticsearch-9.1.2\ 已解壓存在，不會再重新下載，直接啟動。
2. scripts\run-app.bat — 我已在裡面加了 JAVA_HOME 指向你 STS 內建的 JDK 21，所以即使你系統預設 java 是 1.8 也能正常啟動。Maven 依賴這次也都下載好了，之後啟動會快很多。

順序照舊：先跑 start-es.bat 等 http://localhost:9200 有回應，再跑 run-app.bat。

手動關閉的步驟

- Elasticsearch：
  - 最簡單：直接關掉 ES 的主控台視窗（start-es.bat 會開一個標題是 elasticsearch-9.1.2 的視窗）。
  - 或執行 scripts\stop-es.bat（它就是依視窗標題去 taskkill）。
- Spring Boot：
  - 如果是用 run-app.bat 啟動的，在那個視窗按 Ctrl+C（或直接關閉視窗）即可。
  - 腳本沒有對應的 stop 檔，若找不到視窗，可以用埠號找 PID 強制結束：
  netstat -ano | findstr :8080
  taskkill /PID <查到的PID> /F
  - 同樣的方法把 :8080 換成 :9200 也可以用來關 ES。

要注意的一點：ES 的資料（docs 索引，包含我剛才測試上傳的那筆文件）存在 scripts\elasticsearch-9.1.2\data\，關閉服務不會清掉，下次啟動資料還在。如果想要乾淨的環境，把該 data 目錄刪掉再啟動即可。
