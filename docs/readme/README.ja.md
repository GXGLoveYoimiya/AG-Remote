<p align="center"><img src="../../bridge/app-icon.svg" width="96" alt=""></p>

<h1 align="center">AG Remote</h1>

<p align="center">PC 上の Antigravity をスマホのネイティブアプリからリモート操作</p>

<p align="center"><a href="../../README.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文（台灣）</a> · <a href="README.zh-HK.md">繁體中文（香港）</a> · <b>日本語</b> · <a href="README.en.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a> · <a href="README.ru.md">Русский</a> · <a href="README.pt.md">Português</a></p>

> 非公式プロジェクトであり、Google とは無関係です。Antigravity がローカルで提供する非公開の内部 API を利用しているため、Antigravity のアップデートに伴い追従対応が必要になる場合があります。本プロジェクトは、個人のプライベートネットワーク経由で自身の PC にインストールされた正規の Antigravity をリモート操作することのみを目的としており、API のリバースプロキシ、複数人でのアカウント共有、その他いかなる商用利用にも対応せず、許可もしません。

> **メンテナンス状況**：Google から公式の Antigravity モバイルアプリが提供されたため、本プロジェクトは今後更新されない、または予告なくメンテナンスを終了する可能性があります。Antigravity のアップデートで互換性が失われても、修正されるとは限りません。

## スクリーンショット

**会話**

<p><img src="../screenshots/v1.4/home.jpg" width="160" alt="ホーム">
<img src="../screenshots/v1.4/voice-chat.jpg" width="160" alt="音声通話の記録">
<img src="../screenshots/v1.4/live-voice.jpg" width="160" alt="リアルタイム音声">
<img src="../screenshots/v1.4/math.jpg" width="160" alt="数式">
<img src="../screenshots/v1.4/models.jpg" width="160" alt="モデル選択">
<img src="../screenshots/v1.4/orchestrator.jpg" width="160" alt="Orchestrator">
<img src="../screenshots/v1.4/thinking.jpg" width="160" alt="思考レベル"></p>

**入力**

<p><img src="../screenshots/v1.4/attach.jpg" width="160" alt="会話に追加">
<img src="../screenshots/v1.4/slash.jpg" width="160" alt="スラッシュコマンド">
<img src="../screenshots/v1.4/mention.jpg" width="160" alt="メンション"></p>

**サイドバーと自動化**

<p><img src="../screenshots/v1.4/drawer.jpg" width="160" alt="サイドバー">
<img src="../screenshots/v1.4/new-automation.jpg" width="160" alt="新しい自動化"></p>

**ブラウザと PC ライブビュー**

<p><img src="../screenshots/v1.4/browser.jpg" width="160" alt="ブラウザ">
<img src="../screenshots/v1.4/tab-menu.jpg" width="160" alt="タブメニュー">
<img src="../screenshots/v1.4/pc-live.jpg" width="160" alt="PC ライブビュー"></p>

**設定**

<p><img src="../screenshots/v1.4/settings.jpg" width="160" alt="設定">
<img src="../screenshots/v1.4/settings-2.jpg" width="160" alt="設定">
<img src="../screenshots/v1.4/usage.jpg" width="160" alt="使用量">
<img src="../screenshots/v1.4/voice-settings.jpg" width="160" alt="リアルタイム音声の設定">
<img src="../screenshots/v1.4/notifications.jpg" width="160" alt="通知">
<img src="../screenshots/v1.4/sandbox.jpg" width="160" alt="サンドボックスモード">
<img src="../screenshots/v1.4/link-open.jpg" width="160" alt="リンクの開き方">
<img src="../screenshots/v1.4/theme.jpg" width="160" alt="テーマと配色">
<img src="../screenshots/v1.4/font.jpg" width="160" alt="フォント">
<img src="../screenshots/v1.4/language.jpg" width="160" alt="言語"></p>

## 概要

AG Remote を使うと、PC 上の Antigravity をスマホから操作できます。agent の作業を見守り、メッセージを送り、承認を行い、モデルを切り替えるなど、PC の前にいるのと近い感覚で使えます。次の 2 つのコンポーネントで構成されています。

- **Android アプリ**：Web ラッパーではない、ネイティブの Compose UI です。
- **PC サービス**：Antigravity のローカル `language_server` API をスマホ向けに整形する小さな Node.js プログラムです。

スマホと PC の間は [Tailscale](https://tailscale.com/) 経由で直接接続され、第三者のサーバーを経由しません。

## 機能

### 会話
- 会話の閲覧・新規作成・再開に対応し、進捗をリアルタイム表示します。思考やツール呼び出しは折りたたみ可能な「思考プロセス」ブロックにまとめられます。
- Markdown、コードブロック（全画面表示対応）、表（横スクロール対応）、数式（縦向き画面で長い数式を自動折り返し）に対応。
- **承認**：agent のコマンド実行や権限リクエストを承認・拒否したり、質問に答えたりできます。agent が計画を提示した後はワンタップで続行できます。
- **取り消す**：自分のメッセージを取り消し、必要に応じてファイルの変更も元に戻せます。
- **サイドクエスチョン**：現在の会話の文脈を保ったまま、メインの会話を中断せずに別の質問ができます。
- **サブエージェント**：概要からサブエージェントを確認し、通常の会話画面として開いたり、個別または一括で停止したりできます。
- **レビュー**：会話で変更された各ファイルの変更前後を行ごとに確認できます（設定で「変更をすべて表示」をオン）。

### 入力
- カメラ・写真・ファイルの添付、`@` によるプラグインのメンションに対応。設定で「@ でファイルを指定」をオンにすると、PC 上のファイルを検索して指定したり、パスを入力して階層をたどったりできます。
- `/` スラッシュメニュー：Antigravity 組み込みコマンド（`/plan`、`/goal` など）に加え、PC 側の Customizations と一致するスキルとルールを表示。アイコンも各プラグインに連動します。
- 音声入力（Antigravity 本体の音声認識を使用）と、Antigravity との**リアルタイム音声通話**。
- agent の動作中に送信したメッセージはキューに入り、現在のターンが終わると送信されます。

### モデルと権限
- モデル（Orchestrator の組み合わせを含む）、思考レベル、権限プリセットを切り替えでき、PC 側と双方向で同期されます。
- 入力欄横のリングで現在のクォータ使用状況を確認でき、タップするとモデルグループごとの使用量を見られます。

### サイドバーと管理
- PC と同じレイアウト：ピン留めした会話、プロジェクト、会話の 3 セクションで、それぞれ折りたたみ可能。
- ピン留めの並び順（カスタム順を含む）や未読状態も PC と双方向同期されます。
- **プロジェクト**：作成・名前変更・削除。プロジェクト設定ではフォルダ、権限プリセットとルール、サンドボックスモード、スキル、プラグイン、拡張機能のトークン使用量を管理できます。
- **オートメーション**（定期実行タスク）：作成・編集・今すぐ実行・実行履歴の確認。
- アーカイブ（元に戻す対応）、名前変更、未読にする、グループ分け、状態による絞り込み。
- **拡張機能**：ストア、導入済みプラグイン、スキル、ルール、MCPサーバー（ツールごとのオン/オフ切り替え対応）。

### 内蔵ブラウザ
- マルチタブ：カード形式で切り替え、左右スワイプで閉じる（元に戻す対応）。タブの長押しで URL をコピー、共有、固定、サイトをミュート、他のタブを閉じるなどが可能。
- アドレスバーに URL を入力すると直接開き、それ以外のキーワードは選択中の検索エンジン（Google、Bing、Baidu、DuckDuckGo、Yahoo、Yandex）で検索します。
- ページを現在のアプリ言語に翻訳可能。PC のネットワーク経由かスマホのネットワーク経由かを選べます。
- PC の Antigravity で開いているタブをまとめてコピーできます。

### PC実況
- PC 上の Antigravity のブラウザを連続動画ストリームとして表示（4 段階の画質選択）し、仮想マウスで操作できます。

### その他
- **通知**：agent の完了時や確認待ち時にプッシュ通知を送信。それぞれ個別にオン/オフできます。通知から直接返信でき、ロック画面では会話の内容を隠せます。
- **アプリロック**：1 分以上離れてから開くと、指紋または画面ロックの認証が必要です。
- **外観**：デフォルトは Claude スタイルで、Material You や Miuix も選択可能。アクセントカラーのカスタマイズやフォントファイルの読み込みに対応。
- **自動アップデート**：アプリ起動時に新バージョンを確認し、ワンタップでダウンロードしてインストール。PC サービスもペアリングページからワンクリックで更新できます。
- **11 言語対応**：简体中文、繁體中文（台灣）、繁體中文（香港）、日本語、English、한국어、Español、Français、Deutsch、Русский、Português。

## 動作要件

- Windows 10/11（Antigravity がインストール済みで起動していること）。
- Android 10 以降。
  現在、実機での動作確認は Xiaomi 15 Pro のみです。ほかの機種で問題があれば [Issue](https://github.com/GXGLoveYoimiya/AG-Remote/issues) でお知らせください。
- PC とスマホの両方に Tailscale をインストールし、同じアカウントでサインインしていること。

## インストール

1. [Releases](https://github.com/GXGLoveYoimiya/AG-Remote/releases) から `AGRemote-PC-x.y.zip` をダウンロードして展開し、`install.cmd` をダブルクリックします。
   - `%LOCALAPPDATA%\AGRemote` にインストールされ、管理者権限は不要です。
   - Tailscale のアドレスのみを許可するファイアウォール規則を追加するときだけ、権限確認が 1 回表示されます。
   - Node.js が同梱されているため、別途インストールする必要はありません。
2. セットアップ完了後にペアリングページが自動で開きます。以降はスタートメニューまたはデスクトップの「AG Remote」から開けます。
3. スマホに `AGRemote-x.y.apk` をインストールします。Releases からダウンロードするか、ペアリングページに表示されるダウンロードリンクをスマホのブラウザで開いてください。
4. アプリを開き、ペアリングページに表示されている PC のアドレスと 6 桁のペアリングコードを入力します。

**アップデート**：アプリに新バージョンがあると自動で案内が表示されます。PC サービスはペアリングページの「アップデートを確認」からワンクリックで更新できます。

**アンインストール**：`%LOCALAPPDATA%\AGRemote\uninstall.cmd` を実行します。`-Purge` を付けるとペアリングデータもあわせて削除されます。

## セキュリティ設計

- **接続元制限**：サービスはローカルホストおよび Tailscale アドレス（`100.64.0.0/10`）からの接続のみを受け付けます。スマホは最初にペアリングコードをトークンと交換し、以降すべてのリクエストにそのトークンを含める必要があります。
- **ペアリングページ**：PC ローカルからのみ開けます。接続元アドレスと `Host` ヘッダーを検証し（DNS リバインディング対策）、変更操作にはカスタムヘッダーと同一オリジンの `Origin` も必須としています（CSRF 対策）。
- **Web プロキシ**（内蔵ブラウザで PC のネットワークを使う場合）：ペアリング済みの端末（直近でトークン付きリクエストを行ったアドレス）のみ利用でき、サービス自身へのアクセスには使えません。
- **Antigravity の CSRF トークン読み取り**：PC サービスは Antigravity がローカルに書き出す `~/.gemini/antigravity/daemon/hub_<port>.json` からトークンを読み取り（旧バージョンではプロセスの起動引数から取得）、ローカル API の呼び出しに使用します。この処理はすべて PC 内で完結します。

## トラブルシューティング

- **アプリが PC に接続できない、またはスマホで `http://100.x.x.x:5100/dl` を開けない**：スマホで別のプロキシや VPN アプリが動いている場合、Tailscale のアドレスまでそちらに転送されている可能性があります。そのアプリ側で `100.64.0.0/10` を直接接続（バイパス）するルールを追加してください。
- **ペアリングページに「Antigravity に接続できません」と表示される**：PC 上で Antigravity が起動しているか確認してください。ペアリングページに原因が表示され、診断情報（機密情報を除いたもの）をコピーできます。
- **通知が届かない**：システム設定で AG Remote の通知を許可し、バッテリー制限を「制限なし」に設定して自動起動を許可してください。

## ソースからのビルド

| 対象 | コマンド | 備考 |
|---|---|---|
| Android アプリ | `android/build.sh` | JDK 17+ と Gradle 9 が必要です。署名設定は環境変数 `SIGN_PROPS` で指定します（`android/app/build.gradle` を参照）。未設定時はデバッグ鍵で署名されます。 |
| PC 版パッケージ | `tools/build-pc-package.ps1` | Node.js 22.13+ が必要です。操作用コンポーネント `wincap.exe` は Windows 標準搭載の .NET Framework コンパイラでビルドされます。 |
| アイコン | `tools/make-icon.ps1` | `bridge/app-icon.svg` から `app.ico` を生成します（Android アイコンと共通のアートワーク）。 |

## クレジット

GXGLoveYoimiya が主導し、Claude（Anthropic）および Gemini（Google、Antigravity 経由。GitHub 上では `gemini-code-assist[bot]` としてクレジット）の支援を受けて開発されました。

## ライセンス

[GPL-3.0](../../LICENSE)
