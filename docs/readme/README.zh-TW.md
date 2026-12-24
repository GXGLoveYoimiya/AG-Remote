<p align="center"><img src="../../bridge/app-icon.svg" width="96" alt=""></p>

<h1 align="center">AG Remote</h1>

<p align="center">用手機原生 App 遠端操作電腦上的 Antigravity</p>

<p align="center"><a href="../../README.md">简体中文</a> · <b>繁體中文（台灣）</b> · <a href="README.zh-HK.md">繁體中文（香港）</a> · <a href="README.ja.md">日本語</a> · <a href="README.en.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a> · <a href="README.ru.md">Русский</a> · <a href="README.pt.md">Português</a></p>

> 非官方專案，與 Google 無關。它呼叫的是 Antigravity 在本機提供的內部介面，Antigravity 更新後可能需要跟著調整相容性。本專案僅供個人透過私人網路遠端控制自己電腦上已安裝的正版 Antigravity，不支援也不允許用於 API 反向代理、多人共用帳號或任何商業用途。

> **維護狀態**：Google 已推出官方的 Antigravity 手機 App，本專案日後可能不再更新，也可能隨時停止維護。Antigravity 更新後若出現不相容，不一定會修復。

## 螢幕截圖

**對話**

<p><img src="../screenshots/v1.4/home.jpg" width="160" alt="首頁">
<img src="../screenshots/v1.4/voice-chat.jpg" width="160" alt="語音通話紀錄">
<img src="../screenshots/v1.4/live-voice.jpg" width="160" alt="即時語音">
<img src="../screenshots/v1.4/math.jpg" width="160" alt="數學公式">
<img src="../screenshots/v1.4/models.jpg" width="160" alt="選擇模型">
<img src="../screenshots/v1.4/orchestrator.jpg" width="160" alt="Orchestrator">
<img src="../screenshots/v1.4/thinking.jpg" width="160" alt="思考強度"></p>

**輸入**

<p><img src="../screenshots/v1.4/attach.jpg" width="160" alt="新增至對話">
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
<img src="../screenshots/v1.4/notifications.jpg" width="160" alt="訊息推播">
<img src="../screenshots/v1.4/sandbox.jpg" width="160" alt="沙盒模式">
<img src="../screenshots/v1.4/link-open.jpg" width="160" alt="連結開啟方式">
<img src="../screenshots/v1.4/theme.jpg" width="160" alt="主題風格與配色">
<img src="../screenshots/v1.4/font.jpg" width="160" alt="字型">
<img src="../screenshots/v1.4/language.jpg" width="160" alt="語言"></p>

## 這是什麼

AG Remote 讓你在手機上也能使用電腦裡的 Antigravity：看著 agent 執行任務、傳送訊息、核准操作、切換模型，體驗就像坐在電腦前一樣。它由兩部分組成：

- **Android App**：原生 Compose 介面，不是網頁套殼程式。
- **電腦端服務**：一個輕巧的 Node.js 程式，將 Antigravity 本機 `language_server` 的介面整理成適合手機操作的格式。

手機與電腦之間透過 [Tailscale](https://tailscale.com/) 連線，不經過任何第三方伺服器。

## 功能

### 對話
- 瀏覽、建立、接續對話，即時顯示執行進度；思考步驟與工具呼叫會收合在可展開的「思考過程」區塊中。
- 支援 Markdown、程式碼區塊（可全螢幕檢視）、表格（可左右滑動）、數學公式（直式螢幕下長公式自動換行）。
- **審核**：批准或拒絕 agent 的命令與權限請求，回答它的提問；agent 提出計畫後可一鍵繼續執行。
- **撤回**：撤回自己發出的訊息，可選擇同時還原檔案變更。
- **側問**：帶著目前對話的上下文另外提出問題，不會打斷主對話的進行。
- **子代理**：在概覽中檢視子代理，點進完整對話頁面，可單獨或一鍵全部停止。
- **審查**：逐行檢視對話改過的每個檔案變更前後的內容（在設定中開啟「顯示完整變更」）。

### 輸入
- 相機、相簿與檔案附件；支援 `@` 提及外掛；在設定中開啟「@ 提及檔案」後，也能搜尋並提及電腦上的檔案，或輸入路徑逐層選取。
- `/` 斜線選單：包含 Antigravity 內建指令（如 `/plan`、`/goal`），以及與電腦端 Customizations 同步的技能與規則；圖示對應所屬外掛。
- 語音輸入（使用 Antigravity 內建的語音辨識），以及與 Antigravity 進行**即時語音通話**。
- 在 agent 執行期間傳送的訊息會先排隊，待這一輪結束後自動送出。

### 模型與權限
- 切換模型（包含 Orchestrator 組合）與思考強度、切換權限預設，並與電腦端雙向同步。
- 輸入框旁的圓環顯示目前額度的使用比例，點開即可檢視各模型群組的用量。

### 側邊欄與管理
- 版面配置與電腦端一致：置頂對話、專案、對話三個區塊，皆可收合。
- 置頂排序（含自訂順序）與未讀狀態會與電腦端雙向同步。
- **專案**：建立、重新命名與刪除；專案設定涵蓋資料夾、權限預設與規則、沙盒模式、技能庫、外掛與自訂擴充功能 Token 占用。
- **自動化**（排程任務）：建立、編輯、立即執行與檢視執行記錄。
- 封存（可復原）、重新命名、標為未讀、分組、依狀態篩選。
- **自訂擴充功能**：外掛市集、已安裝外掛、技能、規則與 MCP 服務（可逐一開關工具）。

### 內建瀏覽器
- 多分頁：卡片式切換、左右滑動關閉（可復原）；長按分頁可複製網址、分享、固定、將網站靜音、關閉其他分頁等。
- 在網址列輸入網址即可直接開啟，其餘內容會使用所選的搜尋引擎搜尋（Google、Bing、百度、DuckDuckGo、Yahoo、Yandex）。
- 網頁可翻譯成目前介面語言；可選擇透過電腦的網路或手機本身的網路連線。
- 可一次把電腦上 Antigravity 已開啟的分頁複製過來。

### 電腦實況
- 以連續視訊串流檢視電腦上 Antigravity 的瀏覽器畫面，提供四種畫質選項，並可用虛擬滑鼠操控。

### 其他
- **通知**：agent 完成任務或需要你確認時發送推播，可分別開關；可直接在通知中回覆，鎖定畫面時可隱藏對話內容。
- **應用程式鎖**：離開超過 1 分鐘後再次開啟，須先驗證指紋或螢幕鎖定密碼。
- **外觀**：預設為 Claude 風格，亦可切換為 Material You 或 Miuix；支援自訂強調色與匯入字型。
- **自動更新**：App 啟動時自動檢查新版本，一鍵下載安裝；電腦端可在配對頁一鍵升級。
- **11 種語言**：简体中文、繁體中文（台灣）、繁體中文（香港）、日本語、English、한국어、Español、Français、Deutsch、Русский、Português。

## 系統需求

- Windows 10/11，已安裝並開啟 Antigravity。
- Android 10 或更高版本。
  目前僅在 Xiaomi 15 Pro 上實際測試過，其他機型若遇到問題，歡迎提出 [Issue](https://github.com/GXGLoveYoimiya/AG-Remote/issues)。
- 電腦與手機皆已安裝 Tailscale，並登入同一個帳號。

## 安裝

1. 從 [Releases](https://github.com/GXGLoveYoimiya/AG-Remote/releases) 下載 `AGRemote-PC-x.y.zip`，解壓縮後雙擊 `install.cmd`。
   - 程式會安裝至 `%LOCALAPPDATA%\AGRemote`，不需要系統管理員權限。
   - 僅在新增防火牆規則時會彈出一次權限視窗，規則只放行 Tailscale 位址。
   - 內建 Node.js，無須另外安裝。
2. 安裝完成後會自動開啟配對頁。日後可從「開始」功能表或桌面上的「AG Remote」再次開啟。
3. 在手機上安裝 `AGRemote-x.y.apk`。可從 Releases 下載，或用手機瀏覽器開啟配對頁顯示的下載連結。
4. 開啟 App，輸入配對頁上的電腦位址與 6 位數配對碼。

**更新**：App 有新版本時會自動提示；電腦端只要在配對頁點選「檢查更新」即可一鍵升級。

**解除安裝**：執行 `%LOCALAPPDATA%\AGRemote\uninstall.cmd`。加上 `-Purge` 參數會連同配對資料一併刪除。

## 安全設計

- **誰能連線**：服務僅接受本機與 Tailscale 位址（`100.64.0.0/10`）的連線；手機必須先以配對碼換取權杖，之後每次請求都必須附上該權杖。
- **配對頁**：僅限在電腦本機開啟。會檢查來源位址與 Host（防止 DNS 重新綁定攻擊），變更設定的操作還需要自訂標頭與同源 Origin（防止跨站請求偽造）。
- **網頁代理**（內建瀏覽器透過電腦網路連線時使用）：僅供已配對的裝置使用（近期帶權杖存取過的位址），無法藉此連線至服務本身。
- **讀取 Antigravity 的 CSRF 權杖**：電腦端服務會從 Antigravity 寫在本機的 `~/.gemini/antigravity/daemon/hub_<連接埠>.json` 讀取此權杖（舊版本則從處理程序啟動參數讀取），用來呼叫它的本機介面。整個過程僅在本機進行。

## 常見問題

- **App 連不上電腦，或手機打不開 `http://100.x.x.x:5100/dl`**：如果手機上同時開啟了其他代理或 VPN 類 App，可能會把 Tailscale 位址的流量一併轉發出去。請在該 App 中為 `100.64.0.0/10` 加入直連規則。
- **配對頁顯示「未連上 Antigravity」**：請確認電腦上的 Antigravity 已經開啟；配對頁會顯示具體原因，也可一鍵複製診斷資訊（已移除敏感資料）。
- **收不到通知**：請在系統設定中允許 AG Remote 發送通知，並將其省電策略設為「無限制」、允許自動啟動。

## 從原始碼建置

| 項目 | 指令 | 說明 |
|---|---|---|
| Android App | `android/build.sh` | 需要 JDK 17+ 與 Gradle 9。簽章設定透過環境變數 `SIGN_PROPS` 指定（見 `android/app/build.gradle`）；未設定時會使用 debug 金鑰簽章。 |
| 電腦端安裝包 | `tools/build-pc-package.ps1` | 需要 Node.js 22.13+；控制元件 `wincap.exe` 使用 Windows 內建的 .NET Framework 編譯器編譯。 |
| 圖示 | `tools/make-icon.ps1` | 由 `bridge/app-icon.svg` 產生 `app.ico`，與 Android 圖示共用同一份圖形。 |

## 致謝

本專案由 GXGLoveYoimiya 主導，程式碼在 Claude（Anthropic）與 Gemini（Google，透過 Antigravity，於 GitHub 上以 `gemini-code-assist[bot]` 署名）的協助下完成。

## 授權條款

[GPL-3.0](../../LICENSE)
