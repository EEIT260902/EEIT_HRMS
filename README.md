# EEIT_HRMS 人力資源管理系統

專題開發空白基礎架構，採用 **Spring Boot 3 + Thymeleaf + RESTful API + AJAX** 架構設計。

## 技術棧
- **Java**: 17
- **Framework**: Spring Boot 3.3.5 (Spring Web MVC / RESTful API, Spring Data JPA, Bean Validation)
- **View & Frontend**: Thymeleaf + 原生 JavaScript (`fetch` / AJAX) + CSS
- **Database**: Microsoft SQL Server（本機開發亦支援 H2 記憶體資料庫快速啟動）
- **Build Tool**: Maven

## 專案目錄結構

```text
EEIT_HRMS/
├── database/                              # SQL Schema 腳本與 ER Diagram 存放區
├── src/
│   ├── main/
│   │   ├── java/com/eeit/hrms/
│   │   │   ├── EeitHrmsApplication.java   # Spring Boot 啟動主程式
│   │   │   ├── common/                    # 共用設定、統一回應格式、全域例外處理、工具類
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── exception/
│   │   │   │   └── util/
│   │   │   ├── security/                  # 登入驗證與權限控管設定
│   │   │   ├── employee/                  # 組織與人事管理模組
│   │   │   ├── attendance/                # 考勤打卡與請假加班模組
│   │   │   ├── payroll/                   # 薪資計算與薪資單模組
│   │   │   ├── recruitment/               # 招募與面試任用模組
│   │   │   └── performance/               # 績效考核模組
│   │   │       ├── controller/            # Page Controller (@Controller) 與 REST API (@RestController)
│   │   │       ├── dto/                   # 前端 AJAX 請求 / 回應資料傳輸物件
│   │   │       ├── entity/                # JPA Entity 資料表映射實體
│   │   │       ├── repository/            # Spring Data JPA Repository
│   │   │       └── service/               # 商業邏輯層
│   │   └── resources/
│   │       ├── static/                    # 前端靜態資源
│   │       │   ├── css/                   # 樣式表
│   │       │   ├── js/                    # 前端互動腳本
│   │       │   │   └── api/               # 封裝呼叫後端 RESTful API 的 AJAX / fetch 模組
│   │       │   └── images/                # 圖片資源
│   │       ├── templates/                 # Thymeleaf HTML 頁面模板
│   │       │   ├── fragments/             # 共用版型區塊（Navbar、Sidebar、Footer）
│   │       │   ├── employee/
│   │       │   ├── attendance/
│   │       │   ├── payroll/
│   │       │   ├── recruitment/
│   │       │   └── performance/
│   │       ├── application.properties
│   │       ├── application-dev.properties
│   │       └── application-local.properties.example
│   └── test/
│       └── java/com/eeit/hrms/
│           └── EeitHrmsApplicationTests.java
└── pom.xml
```

## Thymeleaf + RESTful API & AJAX 開發約定
1. **頁面路由 (`@Controller`)**：負責回傳 Thymeleaf 視圖名稱（例如 `GET /employees` 回傳 `"employee/list"`）。
2. **資料介面 (`@RestController`)**：統一以 `/api/...` 為前綴提供 RESTful JSON API（例如 `GET /api/employees`、`POST /api/employees`、`PUT /api/employees/{id}`、`DELETE /api/employees/{id}`），供前端頁面透過 AJAX (`fetch`) 非同步呼叫與局部更新 DOM。
3. **DTO 隔離**：AJAX 請求與回應請透過各模組 `dto/` 傳遞，避免直接暴露 JPA `Entity` 造成雙向關聯無限遞迴或敏感欄位外洩。

## 快速啟動說明

### 1. 匯入 IDE (Eclipse / Spring Tool Suite / IntelliJ)
- **Eclipse / STS**: `File` -> `Import...` -> `Maven` -> `Existing Maven Projects` -> 選擇 `EEIT_HRMS` 資料夾。
- 預設啟用 `dev` Profile（內建 H2 記憶體資料庫），匯入後直接執行 `EeitHrmsApplication.java` 即可於 `http://localhost:8080` 啟動。

### 2. 切換連線本機 SQL Server
1. 複製 `src/main/resources/application-local.properties.example` 為 `src/main/resources/application-local.properties`（此檔案已在 `.gitignore` 忽略，不會誤推個人密碼）。
2. 填入本機 SQL Server 的資料庫名稱（如 `EEIT_HRMS`）與帳密。
3. 以 `local` Profile 啟動（修改啟動參數 `--spring.profiles.active=local` 或本機切換設定）。
