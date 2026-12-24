<p align="center"><img src="bridge/app-icon.svg" width="96" alt=""></p>

<h1 align="center">AG Remote</h1>

<p align="center">用手机原生 App 远程使用电脑上的 Antigravity</p>

<p align="center"><b>简体中文</b> · <a href="docs/readme/README.zh-TW.md">繁體中文（台灣）</a> · <a href="docs/readme/README.zh-HK.md">繁體中文（香港）</a> · <a href="docs/readme/README.ja.md">日本語</a> · <a href="docs/readme/README.en.md">English</a> · <a href="docs/readme/README.ko.md">한국어</a> · <a href="docs/readme/README.es.md">Español</a> · <a href="docs/readme/README.fr.md">Français</a> · <a href="docs/readme/README.de.md">Deutsch</a> · <a href="docs/readme/README.ru.md">Русский</a> · <a href="docs/readme/README.pt.md">Português</a></p>

> 非官方项目，与 Google 无关。它调用的是 Antigravity 在本机提供的内部接口，Antigravity 更新后可能需要跟着适配。本项目仅用于个人通过私人网络远程控制自己电脑上已安装的正版 Antigravity，不支持也不允许用于 API 反代、多人共享账号或任何商业用途。

> **维护状态**：Google 已推出官方的 Antigravity 手机 App，本项目今后可能不再更新，也可能随时停止维护。Antigravity 更新后如果出现不兼容，不一定会修复。

## 截图

**对话**

<p><img src="docs/screenshots/v1.4/home.jpg" width="160" alt="主页">
<img src="docs/screenshots/v1.4/voice-chat.jpg" width="160" alt="语音通话记录">
<img src="docs/screenshots/v1.4/live-voice.jpg" width="160" alt="实时语音">
<img src="docs/screenshots/v1.4/math.jpg" width="160" alt="数学公式">
<img src="docs/screenshots/v1.4/models.jpg" width="160" alt="选择模型">
<img src="docs/screenshots/v1.4/orchestrator.jpg" width="160" alt="Orchestrator">
<img src="docs/screenshots/v1.4/thinking.jpg" width="160" alt="思考强度"></p>

**输入**

<p><img src="docs/screenshots/v1.4/attach.jpg" width="160" alt="添加到会话">
<img src="docs/screenshots/v1.4/slash.jpg" width="160" alt="斜杠指令">
<img src="docs/screenshots/v1.4/mention.jpg" width="160" alt="提及"></p>

**侧边栏与自动化**

<p><img src="docs/screenshots/v1.4/drawer.jpg" width="160" alt="侧边栏">
<img src="docs/screenshots/v1.4/new-automation.jpg" width="160" alt="新建自动化"></p>

**浏览器与电脑实况**

<p><img src="docs/screenshots/v1.4/browser.jpg" width="160" alt="浏览器">
<img src="docs/screenshots/v1.4/tab-menu.jpg" width="160" alt="标签页菜单">
<img src="docs/screenshots/v1.4/pc-live.jpg" width="160" alt="电脑实况"></p>

**设置**

<p><img src="docs/screenshots/v1.4/settings.jpg" width="160" alt="设置">
<img src="docs/screenshots/v1.4/settings-2.jpg" width="160" alt="设置">
<img src="docs/screenshots/v1.4/usage.jpg" width="160" alt="用量">
<img src="docs/screenshots/v1.4/voice-settings.jpg" width="160" alt="实时语音设置">
<img src="docs/screenshots/v1.4/notifications.jpg" width="160" alt="消息推送">
<img src="docs/screenshots/v1.4/sandbox.jpg" width="160" alt="沙盒模式">
<img src="docs/screenshots/v1.4/link-open.jpg" width="160" alt="链接打开方式">
<img src="docs/screenshots/v1.4/theme.jpg" width="160" alt="主题风格与配色">
<img src="docs/screenshots/v1.4/font.jpg" width="160" alt="字体">
<img src="docs/screenshots/v1.4/language.jpg" width="160" alt="语言"></p>

## 这是什么

AG Remote 让你在手机上使用电脑里的 Antigravity：看 agent 干活、发消息、审批、切模型，和坐在电脑前差不多。它由两部分组成：

- **安卓 App**：原生 Compose 界面，不是网页套壳。
- **电脑端服务**：一个很小的 Node.js 程序，把 Antigravity 本机 `language_server` 的接口整理成手机好用的形式。

手机和电脑之间通过 [Tailscale](https://tailscale.com/) 连接，不经过任何第三方服务器。

## 功能

### 对话
- 查看、新建、继续对话，实时显示进度；思考过程和工具调用收在可折叠的“思考过程”里。
- Markdown、代码块（可全屏查看）、表格（可左右滑动）、数学公式（长公式在竖屏下自动换行）。
- **审批**：批准或拒绝 agent 的命令和权限请求，回答它的提问；agent 给出计划后可一键继续执行。
- **撤回**：撤回自己的消息，可选同时还原文件改动。
- **侧问**：带着当前对话的上下文另外问一个问题，不打断主对话。
- **子代理**：在概览里查看子代理，进入完整聊天页，单独或一键停止。
- **审查**：逐行查看对话改过的每个文件改动前后的内容（在设置里打开“显示完整改动”）。

### 输入
- 相机、相册、文件附件；`@` 提及插件；在设置里打开“@ 提及文件”后，也能搜索并提及电脑上的文件，或输入路径逐级选择。
- `/` 斜杠菜单：Antigravity 自带的指令（如 `/plan`、`/goal`），加上和电脑端 Customizations 一致的技能与规则；图标跟随所属插件。
- 语音输入（使用 Antigravity 自己的语音识别），以及和 Antigravity **实时语音通话**。
- agent 运行时发的消息会排队，等这一轮结束后发出。

### 模型与权限
- 切换模型（包括 Orchestrator 组合）和思考强度、切换权限预设，和电脑端双向同步。
- 输入框旁的圆环显示当前额度用了多少，点开查看各模型组的用量。

### 侧边栏与管理
- 布局和电脑端一致：置顶会话、项目、会话三个区，可折叠。
- 置顶排序（含自定义顺序）和未读状态与电脑双向同步。
- **项目**：新建、改名、删除；项目设置包括文件夹、权限预设与规则、沙盒模式、技能库、插件、自定义扩展 Token 占用。
- **自动化**（定时任务）：新建、编辑、立即运行、查看运行记录。
- 归档（可撤销）、重命名、标记未读、分组、按状态筛选。
- **自定义扩展**：插件市场、已安装插件、技能、规则、MCP 服务（可逐个开关工具）。

### 内置浏览器
- 多标签页：卡片式切换、左右滑动关闭（可撤销）；长按标签页可复制网址、分享、固定、静音网站、关闭其他标签页等。
- 地址栏输入网址直接打开，其他内容用所选搜索引擎搜索（Google、Bing、百度、DuckDuckGo、Yahoo、Yandex）。
- 网页可翻译成当前界面语言；可选择走电脑的网络还是手机自己的网络。
- 可一次性把电脑上 Antigravity 打开的标签页复制过来。

### 电脑实况
- 以连续视频流查看电脑上 Antigravity 的浏览器，四档画质可选，用虚拟鼠标操控。

### 其他
- **通知**：agent 完成或需要你确认时推送，可分别开关；可在通知里直接回复，锁屏时可隐藏对话内容。
- **应用锁**：离开超过 1 分钟后再打开，要先验证指纹或锁屏密码。
- **外观**：默认 Claude 风格，也可选 Material You、Miuix；自定义强调色；可导入字体。
- **自动更新**：App 启动时检查新版本，一键下载安装；电脑端可在配对页一键升级。
- **11 种语言**：简体中文、繁體中文（台灣）、繁體中文（香港）、日本語、English、한국어、Español、Français、Deutsch、Русский、Português。

## 需要什么

- Windows 10/11，已安装并打开 Antigravity。
- Android 10 或更高版本。
  目前只在 Xiaomi 15 Pro 上实际测试过，其他机型如有问题，欢迎提 [Issue](https://github.com/GXGLoveYoimiya/AG-Remote/issues)。
- 电脑和手机都装好 Tailscale，并登录同一个账号。

## 安装

1. 从 [Releases](https://github.com/GXGLoveYoimiya/AG-Remote/releases) 下载 `AGRemote-PC-x.y.zip`，解压后双击 `install.cmd`。
   - 会安装到 `%LOCALAPPDATA%\AGRemote`，不需要管理员权限。
   - 只为添加防火墙规则弹一次授权，规则只放行 Tailscale 地址。
   - 自带 Node.js，不用另外安装。
2. 安装完会自动打开配对页。以后可以从开始菜单或桌面上的“AG Remote”打开。
3. 手机安装 `AGRemote-x.y.apk`。可以从 Releases 下载，也可以用手机浏览器打开配对页上显示的下载链接。
4. 打开 App，填入配对页上的电脑地址和 6 位配对码。

**更新**：App 有新版本时会自动提示；电脑端在配对页点“检查更新”即可一键升级。

**卸载**：运行 `%LOCALAPPDATA%\AGRemote\uninstall.cmd`。加上 `-Purge` 会连配对数据一起删除。

## 安全设计

- **谁能连**：服务只接受本机和 Tailscale 地址（`100.64.0.0/10`）的连接；手机必须先用配对码换取令牌，之后每个请求都要带上。
- **配对页**：只能在电脑本机打开。会检查来源地址和 Host（防 DNS 重绑定），修改操作还要求自定义请求头和同源 Origin（防跨站请求）。
- **网页代理**（内置浏览器走电脑网络时用）：只给已配对的设备使用（最近带令牌访问过的地址），不能借道访问服务自己。
- **读取 Antigravity 的 CSRF 令牌**：电脑端服务从 Antigravity 在本机写下的 `~/.gemini/antigravity/daemon/hub_<端口>.json` 读出这个令牌（旧版本则从进程启动参数读），用来调用它的本地接口。整个过程只在本机进行。

## 常见问题

- **App 连不上电脑，或手机打不开 `http://100.x.x.x:5100/dl`**：如果手机上还开着别的代理或 VPN 类 App，它可能把 Tailscale 地址也转发走了。在那个 App 里给 `100.64.0.0/10` 加一条直连规则。
- **配对页显示“没连上 Antigravity”**：确认电脑上的 Antigravity 已经打开；配对页会显示具体原因，并可复制诊断信息（已去掉敏感内容）。
- **收不到通知**：在系统设置里允许 AG Remote 的通知，并把它的省电策略设为“无限制”、允许自启动。

## 从源码构建

| 部分 | 命令 | 说明 |
|---|---|---|
| 安卓 App | `android/build.sh` | 需要 JDK 17+ 和 Gradle 9。签名配置通过环境变量 `SIGN_PROPS` 指定（见 `android/app/build.gradle`）；没有配置时用 debug 密钥签名。 |
| 电脑端安装包 | `tools/build-pc-package.ps1` | 需要 Node.js 22.13+；控制组件 `wincap.exe` 用 Windows 自带的 .NET Framework 编译器生成。 |
| 图标 | `tools/make-icon.ps1` | 由 `bridge/app-icon.svg` 生成 `app.ico`，和安卓图标同一份图形。 |

## 致谢

本项目由 GXGLoveYoimiya 主导，代码在 Claude（Anthropic）和 Gemini（Google，通过 Antigravity，GitHub 上以 `gemini-code-assist[bot]` 署名）的协助下完成。

## 许可证

[GPL-3.0](LICENSE)
