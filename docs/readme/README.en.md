<p align="center"><img src="../../bridge/app-icon.svg" width="96" alt=""></p>

<h1 align="center">AG Remote</h1>

<p align="center">A native Android remote for Antigravity on your PC</p>

<p align="center"><a href="../../README.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文（台灣）</a> · <a href="README.zh-HK.md">繁體中文（香港）</a> · <a href="README.ja.md">日本語</a> · <b>English</b> · <a href="README.ko.md">한국어</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a> · <a href="README.ru.md">Русский</a> · <a href="README.pt.md">Português</a></p>

> Unofficial project, not affiliated with Google. It talks to Antigravity's local, undocumented API, which may change between versions. It is intended solely for personal remote control of an official Antigravity installation on your own PC over a private network — not for API reverse proxying, account sharing, or any commercial use.

> **Maintenance status:** Google now offers an official Antigravity mobile app, so this project may not receive further updates and may stop being maintained at any time. If an Antigravity update breaks compatibility, it may not be fixed.

## Screenshots

**Chat**

<p><img src="../screenshots/v1.4/home.jpg" width="160" alt="Home">
<img src="../screenshots/v1.4/voice-chat.jpg" width="160" alt="Chat with a voice call">
<img src="../screenshots/v1.4/live-voice.jpg" width="160" alt="Live voice">
<img src="../screenshots/v1.4/math.jpg" width="160" alt="Math">
<img src="../screenshots/v1.4/models.jpg" width="160" alt="Model picker">
<img src="../screenshots/v1.4/orchestrator.jpg" width="160" alt="Orchestrator">
<img src="../screenshots/v1.4/thinking.jpg" width="160" alt="Thinking level"></p>

**Input**

<p><img src="../screenshots/v1.4/attach.jpg" width="160" alt="Add to chat">
<img src="../screenshots/v1.4/slash.jpg" width="160" alt="Slash commands">
<img src="../screenshots/v1.4/mention.jpg" width="160" alt="Mentions"></p>

**Sidebar and automations**

<p><img src="../screenshots/v1.4/drawer.jpg" width="160" alt="Sidebar">
<img src="../screenshots/v1.4/new-automation.jpg" width="160" alt="New automation"></p>

**Browser and PC live view**

<p><img src="../screenshots/v1.4/browser.jpg" width="160" alt="Browser">
<img src="../screenshots/v1.4/tab-menu.jpg" width="160" alt="Tab menu">
<img src="../screenshots/v1.4/pc-live.jpg" width="160" alt="PC live view"></p>

**Settings**

<p><img src="../screenshots/v1.4/settings.jpg" width="160" alt="Settings">
<img src="../screenshots/v1.4/settings-2.jpg" width="160" alt="Settings">
<img src="../screenshots/v1.4/usage.jpg" width="160" alt="Usage">
<img src="../screenshots/v1.4/voice-settings.jpg" width="160" alt="Live voice settings">
<img src="../screenshots/v1.4/notifications.jpg" width="160" alt="Notifications">
<img src="../screenshots/v1.4/sandbox.jpg" width="160" alt="Sandbox mode">
<img src="../screenshots/v1.4/link-open.jpg" width="160" alt="Open links with">
<img src="../screenshots/v1.4/theme.jpg" width="160" alt="Theme and colors">
<img src="../screenshots/v1.4/font.jpg" width="160" alt="Font">
<img src="../screenshots/v1.4/language.jpg" width="160" alt="Language"></p>

## What it is

AG Remote lets you use Antigravity on your PC from your phone: watch the agent work, send messages, approve actions and switch models, much as if you were at your desk. It has two parts:

- **An Android app**: a native Compose UI, not a web view wrapper.
- **A PC service**: a small Node.js program that turns Antigravity's local `language_server` API into something phone-friendly.

The phone and the PC connect over [Tailscale](https://tailscale.com/); nothing goes through a third-party server.

## Features

### Chat
- Browse, start and continue conversations with live progress. Thinking and tool steps are folded into a collapsible "thinking" block.
- Markdown, code blocks (with a full-screen view), tables (scroll sideways) and math (long formulas wrap in portrait).
- **Approvals**: approve or deny the agent's command and permission requests and answer its questions; continue a proposed plan with one tap.
- **Undo**: take back your own message, optionally reverting the file changes too.
- **Side questions**: ask something on the side, with the current chat as context, without interrupting it.
- **Sub-agents**: see them in the overview, open one as a full chat, stop one or all of them.
- **Review**: see every file the conversation changed, line by line before and after (turn on "Show full changes" in Settings).

### Input
- Camera, photo and file attachments; `@`-mention plugins; with "Mention files with @" on in Settings, you can also search for and mention files on your PC, or type a path to browse folder by folder.
- `/` slash menu: Antigravity's built-in commands (such as `/plan` and `/goal`) plus skills and rules exactly as in the PC's Customizations, with icons from their plugin.
- Voice input (using Antigravity's own speech recognition) and **live voice conversations** with Antigravity.
- Messages sent while the agent is running are queued and go out when the current turn ends.

### Models and permissions
- Switch model (including Orchestrator combos), thinking level and permission preset, kept in sync with the PC both ways.
- A ring next to the input shows how much of your quota is used; tap it for usage per model group.

### Sidebar and management
- Same layout as the PC: Pinned, Projects and Conversations, each collapsible.
- Pinned order (including a custom order) and unread state sync with the PC both ways.
- **Projects**: create, rename and delete; project settings cover folders, permission preset and rules, sandbox mode, skills, plugins and customization token usage.
- **Automations** (scheduled tasks): create, edit, run now and view run history.
- Archive (with undo), rename, mark unread, group and filter by status.
- **Customizations**: plugin marketplace, installed plugins, skills, rules and MCP servers (with per-tool toggles).

### Built-in browser
- Tabs in a card grid; swipe a card to close it (with undo); long-press a tab to copy its URL, share, pin, mute the site, close other tabs and more.
- Type a URL to open it; anything else is searched with your chosen engine (Google, Bing, Baidu, DuckDuckGo, Yahoo, Yandex).
- Translate pages into the app's language; browse through the PC's network or the phone's own.
- Copy over the tabs open in Antigravity on the PC in one go.

### PC live view
- Watch Antigravity's browser on the PC as a continuous video stream with four quality levels, and control it with a virtual mouse.

### More
- **Notifications** when the agent finishes or needs your approval, each with its own switch. You can reply right from the notification, and hide chat content on the lock screen.
- **App lock**: after 1 minute away, opening the app asks for your fingerprint or screen lock.
- **Appearance**: a Claude-style default theme, plus Material You and Miuix; custom accent color; import your own font.
- **Auto update**: the app checks for new versions on launch and installs them in one tap; the PC service updates from its pairing page.
- **11 languages**: 简体中文, 繁體中文（台灣）, 繁體中文（香港）, 日本語, English, 한국어, Español, Français, Deutsch, Русский, Português.

## Requirements

- Windows 10/11 with Antigravity installed and running.
- Android 10 or later.
  So far it has only been tested on a Xiaomi 15 Pro. If you run into problems on other devices, please open an [Issue](https://github.com/GXGLoveYoimiya/AG-Remote/issues).
- Tailscale on both the PC and the phone, signed in to the same account.

## Install

1. Download `AGRemote-PC-x.y.zip` from [Releases](https://github.com/GXGLoveYoimiya/AG-Remote/releases), unzip it and double-click `install.cmd`.
   - It installs to `%LOCALAPPDATA%\AGRemote`, with no admin rights needed.
   - It asks for elevation once, only to add a firewall rule that admits Tailscale addresses.
   - Node.js is bundled; you don't need to install it.
2. The pairing page opens when setup finishes. Open it again later from "AG Remote" in the Start menu or on the desktop.
3. Install `AGRemote-x.y.apk` on the phone, either from Releases or from the download link shown on the pairing page.
4. Open the app and enter the PC address and the 6-digit pairing code shown on the pairing page.

**Updating**: the app tells you when a new version is out; for the PC service, click "Check for updates" on the pairing page.

**Uninstalling**: run `%LOCALAPPDATA%\AGRemote\uninstall.cmd`. Add `-Purge` to also delete the pairing data.

## Security model

- **Who can connect**: the service only accepts connections from localhost and Tailscale addresses (`100.64.0.0/10`). A phone first exchanges the pairing code for a token, and every request after that must carry it.
- **Pairing page**: it only opens on the PC itself. Requests are checked for a loopback source and a localhost `Host` header (against DNS rebinding); changes also require a custom header and a same-origin `Origin` (against CSRF).
- **Web proxy** (used when the built-in browser goes through the PC's network): only paired devices can use it (addresses that recently made an authenticated request), and it can't be used to reach the service itself.
- **Antigravity's CSRF token**: the PC service reads this token from the file Antigravity writes locally, `~/.gemini/antigravity/daemon/hub_<port>.json` (older versions: from the process's command line), to call its local API. This all happens on the PC.

## Troubleshooting

- **The app can't connect, or the phone can't open `http://100.x.x.x:5100/dl`**: if another proxy or VPN app is running on the phone, it may be routing Tailscale addresses away. Add a direct rule for `100.64.0.0/10` in that app.
- **The pairing page says it can't reach Antigravity**: make sure Antigravity is open on the PC. The page shows the reason and lets you copy diagnostics (with sensitive data removed).
- **No notifications**: allow notifications for AG Remote in system settings, set its battery usage to unrestricted and allow it to auto-start.

## Build from source

| Part | Command | Notes |
|---|---|---|
| Android app | `android/build.sh` | Needs JDK 17+ and Gradle 9. Point `SIGN_PROPS` at your signing config (see `android/app/build.gradle`); without one, the debug key is used. |
| PC package | `tools/build-pc-package.ps1` | Needs Node.js 22.13+. The control helper `wincap.exe` is compiled with the .NET Framework compiler built into Windows. |
| Icon | `tools/make-icon.ps1` | Renders `app.ico` from `bridge/app-icon.svg`, the same artwork as the Android icon. |

## Credits

Led by GXGLoveYoimiya, written with help from Claude (Anthropic) and Gemini (Google, via Antigravity; credited on GitHub as `gemini-code-assist[bot]`).

## License

[GPL-3.0](../../LICENSE)
