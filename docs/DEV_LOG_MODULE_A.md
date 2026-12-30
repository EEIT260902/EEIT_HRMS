# 模組 A（人事組織、帳號權限與共用版型）開發日誌

- **分支**：`dev-hr`
- **範圍**：`com.eeit.hrms.common`、`com.eeit.hrms.employee`、`com.eeit.hrms.security`、`templates/common`、`templates/auth`、`templates/employee`、`templates/admin`、`templates/index.html`、`static/`

---

## 2026-12-30｜介面精簡、組織架構圖、權限收斂與資料庫整合

### 1. 員工編號、帳號開通與欄位規範
- **17 碼純數字時間戳員工編號**：統一改為 `yyyyMMddHHmmssSSS` 純數字格式（資料表新增 `CK_employees_no_numeric` 約束），跨部門職務調動不受舊部門英文前綴影響。
- **預設帳號與隨機初始密碼寄送**：新增員工或批次匯入開通帳號時，登入帳號固定為員工編號，系統自動產生隨機初始密碼寄送至員工電子郵件（支援 SMTP 與本機開發信件備援），並透過 `must_change_password` 於首次登入引導變更密碼。
- **人事欄位編輯邊界**：
  - 員工編號建檔後永久鎖定唯讀。
  - 到職日期僅新增或「待報到（`PENDING_ONBOARD`）」狀態可調整，正式報到後鎖定。
  - 基本資料編輯與「職務調動（部門／職位／直屬主管異動並寫入歷程）」分離。
  - 新增 `gender`（`MALE` / `FEMALE`）欄位與檢核約束。
- **頭像權限收斂**：移除管理端代改他人頭像 API，僅保留本人頭像裁切上傳（`/api/common/avatar/me`），點擊他人頭像改為唯讀檢視視窗。

### 2. 首頁、導覽列與組織架構圖（v61 版型規範）
- **首頁精簡與跨模組預留插槽**：
  - 移除頂部重複的工作台切換列，保留個人名片與「自訂捷徑」。
  - 拆開純「在職年資」卡片與跨模組預留插槽：`#sharedShiftSlot`（個人班別）、`#sharedLeaveSummarySlot`（個人剩餘假別，支援展開／收合）、`#sharedCalendarSlot`（行事曆專區）、`#sharedTodoSlot`（待辦事項專區）。
- **導覽列入口收斂**：
  - 登出按鈕僅保留左側邊欄左下角（`.hrms-sidebar-footer`），移除右上角下拉選單重複登出項。
  - 一般員工右上角選單整合為「個人資料維護」與「變更登入密碼」；僅未綁定員工之系統管理員保留右上角「編輯個人頭像」。
- **樹狀組織架構圖（Org Chart）**：
  - 團隊／組織分頁改為由上而下階層節點卡片與連線，支援各層展開／收合與即時關鍵字搜尋（自動展開上層主管路徑、高亮節點並捲動聚焦）。
- **角色權限收斂**：
  - 新增 `HR_ANALYTICS_READ` 權限（預設授予 `HR_MANAGER`、`GENERAL_MANAGER`），一般人資專員隱藏全公司人力統計圖表。
  - 部門管理（`DEPT_MANAGE`）與職位管理（`POSITION_MANAGE`）操作按鈕、欄位與彈窗嚴格依權限渲染。

### 3. 資安與技術修補（Code Review）
- `WebMvcConfig`：靜態資源僅開放 `/uploads/avatars/**`，避免其他上傳目錄未授權存取。
- `EmployeeService` / `ResignationService`：修正 `DataScope.ASSIGNED` 僅限所屬部門／管轄範圍，不等同 `DataScope.ALL`。
- `CK_employees_term_req`：強制 `TERMINATED` 與 `RETIRED` 狀態皆須填寫 `termination_date`。
- `application.properties`：更新為 Spring Boot 4.2.1 正式屬性鍵名（`spring.servlet.encoding.*`、`spring.web.error.include-*`）。
- 全面清除程式碼、模板與設定檔非必要註解，並精簡全站介面與回應訊息用語。
- 彙整完整 `HRMSDB` 資料庫建置與預設資料 SQL 腳本交付團隊共用（含 14 張資料表、約束、11 組角色、21 項權限、5 個部門、10 項職位、10 位示範員工與 12 組預設帳號）。

### 4. 跨模組對接介面一覽
- **前端預留容器（`templates/index.html`）**：`#sharedShiftSlot`、`#sharedLeaveSummarySlot`、`#sharedCalendarSlot`、`#sharedTodoSlot`
- **後端擴充與查詢介面**：
  - `LeaveBalanceSummaryProvider`（首頁動態假別額度）
  - `NotificationCenterProvider`（右上角通知中心聚合）
  - `EmployeeQueryService`（員工、部門、職位、同部門代理人與三層主管簽核鏈查詢）
  - `EmployeeOnboardingService`（招募錄取轉正式建檔與開通帳號）

---

## 2026-12-28｜模組 A 初版建置與共用版型整合
- 建立雙主題介面（員工端暖色玻璃擬態／管理端深岩黑曜）、可收縮側邊欄與統一 `ApiResponse`／例外處理。
- 實作雙入口隔離登入（`/login`、`/admin/login`）、防爆破鎖定、互斥角色防呆（`SYS_ADMIN` 與 `PAYROLL`）與 `SessionVersionFilter` 即時踢除機制。
- 實作 RBAC 角色資料範圍矩陣、個人限期客製權限、90 秒一次性動態金鑰驗證、敏感權限雙人覆核（四眼原則）與安全稽核日誌。
- 完成部門／職位 CRUD、員工名冊與 CSV 批次匯入、職務調動歷程與兩段式離職原子停權。
