<p align="center"><img src="../../bridge/app-icon.svg" width="96" alt=""></p>

<h1 align="center">AG Remote</h1>

<p align="center">用手機原生 App 遙距使用電腦上的 Antigravity</p>

<p align="center"><a href="../../README.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文（台灣）</a> · <b>繁體中文（香港）</b> · <a href="README.ja.md">日本語</a> · <a href="README.en.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a> · <a href="README.ru.md">Русский</a> · <a href="README.pt.md">Português</a></p>

> 非官方項目，與 Google 無關。它調用的是 Antigravity 在本機提供的內部介面，Antigravity 更新後可能需要跟進適配。本項目僅供個人透過私人網絡遙距控制自己電腦上已安裝的正版 Antigravity，不支援亦不允許用於 API 反向代理、多人共享帳號或任何商業用途。

> **維護狀態**：Google 已推出官方的 Antigravity 手機 App，本項目日後可能不再更新，亦可能隨時停止維護。Antigravity 更新後如出現不兼容，不一定會修復。

## 截圖

**對話**

<p><img src="../screenshots/v1.4/home.jpg" width="160" alt="主頁">
<img src="../screenshots/v1.4/voice-chat.jpg" width="160" alt="語音通話記錄">
<img src="../screenshots/v1.4/live-voice.jpg" width="160" alt="即時語音">
<img src="../screenshots/v1.4/math.jpg" width="160" alt="數學公式">
<img src="../screenshots/v1.4/models.jpg" width="160" alt="選擇模型">
<img src="../screenshots/v1.4/orchestrator.jpg" width="160" alt="Orchestrator">
<img src="../screenshots/v1.4/thinking.jpg" width="160" alt="思考強度"></p>

**輸入**

<p><img src="../screenshots/v1.4/attach.jpg" width="160" alt="加入對話">
<img src="../screenshots/v1.4/slash.jpg" width="160" alt="斜線指令">
<img src="../screenshots/v1.4/mention.jpg" width="160" alt="提及"></p>

**側邊欄與自動化**

<p><img src="../screenshots/v1.4/drawer.jpg" width="160" alt="側邊欄">
<img src="../screenshots/v1.4/new-automation.jpg" width="160" alt="新增自動化"></p>

**瀏覽器與電腦實況**

<p><img src="../screenshots/v1.4/browser.jpg" width="160" alt="瀏覽器">
<img src="../screenshots/v1.4/tab-menu.jpg" width="160" alt="分頁選單">
<img src="../screenshots/v1.4/pc-live.jpg" width="160" alt="電腦實況"></p>

**設定**

<p><img src="../screenshots/v1.4/settings.jpg" width="160" alt="設定">
<img src="../screenshots/v1.4/settings-2.jpg" width="160" alt="設定">
<img src="../screenshots/v1.4/usage.jpg" width="160" alt="用量">
<img src="../screenshots/v1.4/voice-settings.jpg" width="160" alt="即時語音設定">
<img src="../screenshots/v1.4/notifications.jpg" width="160" alt="訊息推送">
<img src="../screenshots/v1.4/sandbox.jpg" width="160" alt="沙盒模式">
<img src="../screenshots/v1.4/link-open.jpg" width="160" alt="連結開啟方式">
<img src="../screenshots/v1.4/theme.jpg" width="160" alt="主題風格與配色">
<img src="../screenshots/v1.4/font.jpg" width="160" alt="字體">
<img src="../screenshots/v1.4/language.jpg" width="160" alt="語言"></p>

## 這是甚麼

AG Remote 讓你在手機上遙距使用電腦內的 Antigravity：查看 agent 工作進度、發送訊息、審批操作、切換模型，體驗與坐在電腦前相若。它由兩部分組成：

- **Android App**：原生 Compose 介面，並非網頁套殼軟件。
- **電腦端服務**：一個輕巧的 Node.js 程式，將 Antigravity 本機 `language_server` 的介面整理成適合手機操作的格式。

手機與電腦之間透過 [Tailscale](https://tailscale.com/) 連接，不會經由任何第三方伺服器。

## 功能

### 對話
- 瀏覽、新建及繼續對話，實時顯示進度；思考步驟與工具調用收合於可展開的「思考過程」區塊內。
- 支援 Markdown、程式碼區塊（可全螢幕檢視）、表格（可左右滑動）、數學公式（直屏下長公式自動換行）。
- **審批**：批准或拒絕 agent 的命令與權限請求，並回答其提問；agent 給出計劃後可一鍵繼續執行。
- **撤回**：撤回自己發送的訊息，並可選同時還原檔案變更。
- **側問**：帶着當前對話的上下文另外發問，不會打斷主對話進行。
- **子代理**：在概覽內查看子代理，點入完整對話頁面，可單獨或一鍵全部停止。
- **審查**：逐行檢視對話改過的每個檔案變更前後的內容（在設定中開啟「顯示完整變更」）。

### 輸入
- 相機、相簿及檔案附件；支援 `@` 提及插件；在設定中開啟「@ 提及檔案」後，亦可搜尋並提及電腦上的檔案，或輸入路徑逐層選取。
- `/` 斜線選單：包含 Antigravity 內置指令（例如 `/plan`、`/goal`），以及與電腦端 Customizations 一致的技能與規則；圖示對應所屬插件。
- 語音輸入（使用 Antigravity 本身的語音辨識），以及與 Antigravity 進行**即時語音通話**。
- 在 agent 運行期間發送的訊息會先排隊，待這一輪結束後自動發出。

### 模型與權限
- 切換模型（包括 Orchestrator 組合）與思考強度、切換權限預設，並與電腦端雙向同步。
- 輸入框旁的圓環顯示當前額度的使用比例，點開可查看各模型分組的用量。

### 側邊欄與管理
- 佈局與電腦端一致：置頂對話、項目、對話三個區域，均可摺疊。
- 置頂排序（包括自訂順序）及未讀狀態與電腦端雙向同步。
- **項目**：建立、重新命名及刪除；項目設定包括資料夾、權限預設與規則、沙盒模式、技能庫、插件及自訂擴充 Token 佔用。
- **自動化**（定時任務）：建立、編輯、立即執行及查看執行記錄。
- 封存（可撤銷）、重新命名、標為未讀、分組及按狀態篩選。
- **自訂擴充**：插件市場、已安裝插件、技能、規則及 MCP 服務（可逐項開關工具）。

### 內建瀏覽器
- 多分頁：卡片式切換、左右滑動關閉（可還原）；長按分頁可複製網址、分享、固定、將網站靜音、關閉其他分頁等。
- 在網址列輸入網址即可直接開啟，其餘內容會使用所選搜尋引擎搜尋（Google、Bing、百度、DuckDuckGo、Yahoo、Yandex）。
- 網頁可翻譯為當前介面語言；可選擇經由電腦的網絡或手機本身的網絡瀏覽。
- 可一次過將電腦上 Antigravity 已開啟的分頁複製過來。

### 電腦實況
- 以連續影片串流查看電腦上 Antigravity 的瀏覽器畫面，提供四檔畫質選擇，並可用虛擬滑鼠操控。

### 其他
- **通知**：當 agent 完成任務或需要你確認時發送訊息推送，可分別開關；可直接在通知中回覆，鎖定畫面時可隱藏對話內容。
- **應用程式鎖**：離開超過 1 分鐘後再次開啟，須先驗證指紋或螢幕鎖定密碼。
- **外觀**：預設為 Claude 風格，亦可選用 Material You 或 Miuix；支援自訂強調色及匯入字型。
- **自動更新**：App 啟動時會自動檢查新版本，一鍵下載安裝；電腦端可在配對頁一鍵升級。
- **11 種語言**：简体中文、繁體中文（台灣）、繁體中文（香港）、日本語、English、한국어、Español、Français、Deutsch、Русский、Português。

## 系統要求

- Windows 10/11，已安裝並開啟 Antigravity。
- Android 10 或更高版本。
  目前只在 Xiaomi 15 Pro 上實際測試過，其他機型如有問題，歡迎提出 [Issue](https://github.com/GXGLoveYoimiya/AG-Remote/issues)。
- 電腦和手機均已安裝 Tailscale，並登入同一個帳號。

## 安裝

1. 從 [Releases](https://github.com/GXGLoveYoimiya/AG-Remote/releases) 下載 `AGRemote-PC-x.y.zip`，解壓後雙擊 `install.cmd`。
   - 會安裝至 `%LOCALAPPDATA%\AGRemote`，無需系統管理員權限。
   - 僅於新增防火牆規則時彈出一次授權提示，規則只放行 Tailscale 位址。
   - 內置 Node.js，無須另行安裝。
2. 安裝完成後會自動開啟配對頁。日後可從「開始」功能表或桌面上的「AG Remote」再次開啟。
3. 在手機安裝 `AGRemote-x.y.apk`。可從 Releases 下載，或用手機瀏覽器開啟配對頁上顯示的下載連結。
4. 開啟 App，輸入配對頁上的電腦位址與 6 位數配對碼。

**更新**：App 有新版本時會自動提示；電腦端於配對頁點擊「檢查更新」即可一鍵升級。

**解除安裝**：執行 `%LOCALAPPDATA%\AGRemote\uninstall.cmd`。加上 `-Purge` 會連同配對數據一併刪除。

## 安全設計

- **誰能連接**：服務只接受本機及 Tailscale 位址（`100.64.0.0/10`）的連接；手機必須先用配對碼換取權杖，之後每個請求都必須附帶該權杖。
- **配對頁**：只能在電腦本機開啟。會檢查來源位址與 Host（防止 DNS 重新綁定），修改操作亦要求自訂請求標頭及同源 Origin（防止跨站請求）。
- **網頁代理**（內建瀏覽器經由電腦網絡瀏覽時使用）：僅供已配對的裝置使用（近期曾帶權杖存取的位址），不能藉此存取服務本身。
- **讀取 Antigravity 的 CSRF 權杖**：電腦端服務會從 Antigravity 寫於本機的 `~/.gemini/antigravity/daemon/hub_<埠>.json` 讀出該權杖（舊版本則從進程啟動參數讀取），用作調用其本機介面。整個過程僅於本機進行。

## 常見問題

- **App 無法連接電腦，或手機打不開 `http://100.x.x.x:5100/dl`**：如手機同時開啟了其他代理或 VPN 類 App，它可能會把 Tailscale 位址的流量也轉發走。請在該 App 內為 `100.64.0.0/10` 加入直連規則。
- **配對頁顯示「未能連接 Antigravity」**：請確認電腦上的 Antigravity 已經開啟；配對頁會顯示具體原因，並可一鍵複製診斷資料（已移除敏感內容）。
- **收不到通知**：請在系統設定內允許 AG Remote 發送通知，並將其省電策略設為「無限制」及允許自動啟動。

## 從源碼構建

| 部分 | 命令 | 說明 |
|---|---|---|
| Android App | `android/build.sh` | 需要 JDK 17+ 及 Gradle 9。簽署設定透過環境變數 `SIGN_PROPS` 指定（見 `android/app/build.gradle`）；未設定時會以 debug 密鑰簽署。 |
| 電腦端安裝包 | `tools/build-pc-package.ps1` | 需要 Node.js 22.13+；控制組件 `wincap.exe` 使用 Windows 內置的 .NET Framework 編譯器編譯。 |
| 圖示 | `tools/make-icon.ps1` | 由 `bridge/app-icon.svg` 生成 `app.ico`，與 Android 圖示共用同一份圖形。 |

## 致謝

本項目由 GXGLoveYoimiya 主導，程式碼在 Claude（Anthropic）及 Gemini（Google，透過 Antigravity，於 GitHub 上以 `gemini-code-assist[bot]` 署名）協助下完成。

## 授權條款

[GPL-3.0](../../LICENSE)
