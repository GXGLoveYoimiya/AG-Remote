<p align="center"><img src="../../bridge/app-icon.svg" width="96" alt=""></p>

<h1 align="center">AG Remote</h1>

<p align="center">PC의 Antigravity를 스마트폰 네이티브 앱으로 원격 사용</p>

<p align="center"><a href="../../README.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文（台灣）</a> · <a href="README.zh-HK.md">繁體中文（香港）</a> · <a href="README.ja.md">日本語</a> · <a href="README.en.md">English</a> · <b>한국어</b> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a> · <a href="README.ru.md">Русский</a> · <a href="README.pt.md">Português</a></p>

> 비공식 프로젝트이며 Google과 무관합니다. Antigravity가 로컬에서 제공하는 내부 비공개 API를 호출하므로 Antigravity 업데이트에 따라 함께 수정이 필요할 수 있습니다. 본 프로젝트는 개인 네트워크를 통해 본인 PC에 설치된 정품 Antigravity를 개인적으로 원격 제어하는 용도로만 사용할 수 있으며, API 리버스 프록시, 다중 계정 공유 또는 어떠한 상업적 용도도 지원하거나 허용하지 않습니다.

> **유지 관리 상태**: Google에서 공식 Antigravity 모바일 앱을 내놓았기 때문에, 이 프로젝트는 앞으로 업데이트되지 않거나 언제든 유지 관리가 중단될 수 있습니다. Antigravity 업데이트로 호환성 문제가 생겨도 수정되지 않을 수 있습니다.

## 스크린샷

**대화**

<p><img src="../screenshots/v1.4/home.jpg" width="160" alt="홈">
<img src="../screenshots/v1.4/voice-chat.jpg" width="160" alt="음성 통화 기록">
<img src="../screenshots/v1.4/live-voice.jpg" width="160" alt="실시간 음성">
<img src="../screenshots/v1.4/math.jpg" width="160" alt="수식">
<img src="../screenshots/v1.4/models.jpg" width="160" alt="모델 선택">
<img src="../screenshots/v1.4/orchestrator.jpg" width="160" alt="Orchestrator">
<img src="../screenshots/v1.4/thinking.jpg" width="160" alt="사고 수준"></p>

**입력**

<p><img src="../screenshots/v1.4/attach.jpg" width="160" alt="대화에 추가">
<img src="../screenshots/v1.4/slash.jpg" width="160" alt="슬래시 명령">
<img src="../screenshots/v1.4/mention.jpg" width="160" alt="멘션"></p>

**사이드바와 자동화**

<p><img src="../screenshots/v1.4/drawer.jpg" width="160" alt="사이드바">
<img src="../screenshots/v1.4/new-automation.jpg" width="160" alt="새 자동화"></p>

**브라우저와 PC 실시간 화면**

<p><img src="../screenshots/v1.4/browser.jpg" width="160" alt="브라우저">
<img src="../screenshots/v1.4/tab-menu.jpg" width="160" alt="탭 메뉴">
<img src="../screenshots/v1.4/pc-live.jpg" width="160" alt="PC 실시간 화면"></p>

**설정**

<p><img src="../screenshots/v1.4/settings.jpg" width="160" alt="설정">
<img src="../screenshots/v1.4/settings-2.jpg" width="160" alt="설정">
<img src="../screenshots/v1.4/usage.jpg" width="160" alt="사용량">
<img src="../screenshots/v1.4/voice-settings.jpg" width="160" alt="실시간 음성 설정">
<img src="../screenshots/v1.4/notifications.jpg" width="160" alt="알림">
<img src="../screenshots/v1.4/sandbox.jpg" width="160" alt="샌드박스 모드">
<img src="../screenshots/v1.4/link-open.jpg" width="160" alt="링크 열기 방식">
<img src="../screenshots/v1.4/theme.jpg" width="160" alt="테마와 색상">
<img src="../screenshots/v1.4/font.jpg" width="160" alt="글꼴">
<img src="../screenshots/v1.4/language.jpg" width="160" alt="언어"></p>

## 소개

AG Remote를 사용하면 스마트폰에서 PC의 Antigravity를 쓸 수 있습니다. agent가 작업하는 모습을 보고, 메시지를 보내고, 작업을 승인하고, 모델을 전환하는 등 컴퓨터 앞에 앉아 있는 것과 비슷하게 사용할 수 있습니다. 다음 두 부분으로 구성됩니다.

- **Android 앱**: 웹뷰 래퍼가 아닌 네이티브 Compose UI입니다.
- **PC 서비스**: Antigravity의 로컬 `language_server` 인터페이스를 스마트폰에서 쓰기 편한 형태로 다듬어 주는 작은 Node.js 프로그램입니다.

스마트폰과 PC는 [Tailscale](https://tailscale.com/)을 통해 직접 연결되며, 제3자 서버를 거치지 않습니다.

## 기능

### 대화
- 대화를 조회하고 새로 시작하거나 이어갈 수 있으며 진행 상황이 실시간으로 표시됩니다. 생각 단계와 도구 호출은 접을 수 있는 ‘생각 과정’ 영역에 정리됩니다.
- Markdown, 코드 블록(전체 화면 보기 지원), 표(좌우 스크롤), 수식(세로 화면에서 긴 수식 자동 줄바꿈)을 지원합니다.
- **승인**: agent의 명령과 권한 요청을 승인하거나 거부하고 질문에 답할 수 있으며, agent가 계획을 제시한 뒤 탭 한 번으로 계속 진행할 수 있습니다.
- **되돌리기**: 내가 보낸 메시지를 취소하고, 필요하면 파일 변경 사항도 함께 되돌릴 수 있습니다.
- **사이드 질문**: 현재 대화의 맥락을 유지한 채 메인 대화를 방해하지 않고 별도로 질문할 수 있습니다.
- **서브에이전트**: 개요에서 서브에이전트를 확인하고 전체 대화 화면으로 들어가거나, 개별 또는 한 번에 모두 중지할 수 있습니다.
- **검토**: 대화에서 바뀐 각 파일의 변경 전후를 줄 단위로 볼 수 있습니다(설정에서 "전체 변경 내용 표시"를 켜기).

### 입력
- 카메라, 사진 및 파일 첨부, `@`로 플러그인 멘션 지원. 설정에서 "@로 파일 언급"을 켜면 PC의 파일을 검색해 언급하거나 경로를 입력해 폴더를 차례로 찾아갈 수 있습니다.
- `/` 슬래시 메뉴: Antigravity 기본 명령어(`/plan`, `/goal` 등)는 물론 PC의 Customizations와 동일한 스킬 및 규칙을 제공하며, 아이콘도 해당 플러그인을 따릅니다.
- 음성 입력(Antigravity 자체 음성 인식 사용) 및 Antigravity와의 **실시간 음성 통화**.
- agent가 실행 중일 때 보낸 메시지는 대기열에 들어갔다가 현재 턴이 끝나면 전송됩니다.

### 모델 및 권한
- 모델(Orchestrator 조합 포함), 생각 수준, 권한 프리셋을 전환할 수 있으며 PC와 양방향으로 동기화됩니다.
- 입력창 옆의 링으로 현재 할당량 사용 비율을 확인하고, 탭하면 모델 그룹별 사용량을 볼 수 있습니다.

### 사이드바 및 관리
- PC와 동일한 레이아웃: 고정된 대화, 프로젝트, 대화 세 영역으로 나뉘며 각각 접을 수 있습니다.
- 고정 순서(사용자 지정 순서 포함)와 읽지 않음 상태가 PC와 양방향 동기화됩니다.
- **프로젝트**: 생성, 이름 바꾸기, 삭제. 프로젝트 설정에서는 폴더, 권한 프리셋과 규칙, 샌드박스 모드, 스킬, 플러그인 및 확장 기능 토큰 사용량을 관리할 수 있습니다.
- **자동화**(예약 작업): 생성, 편집, 지금 실행, 실행 기록 확인.
- 보관(실행 취소 가능), 이름 바꾸기, 읽지 않음으로 표시, 그룹화, 상태별 필터링.
- **확장 기능**: 마켓플레이스, 설치된 플러그인, 스킬, 규칙 및 MCP 서버(도구별 개별 켜기/끄기 지원).

### 브라우저
- 멀티 탭: 카드 형태로 전환하고 좌우로 스와이프해 닫기(실행 취소 가능). 탭을 길게 눌러 URL 복사, 공유, 고정, 사이트 음소거, 다른 탭 닫기 등을 사용할 수 있습니다.
- 주소창에 URL을 입력하면 바로 열리고, 그 외 내용은 선택한 검색 엔진(Google, Bing, Baidu, DuckDuckGo, Yahoo, Yandex)으로 검색합니다.
- 웹페이지를 현재 앱 언어로 번역할 수 있으며, PC 네트워크와 휴대폰 네트워크 중 선택해 탐색할 수 있습니다.
- PC의 Antigravity에 열려 있는 탭을 한 번에 가져올 수 있습니다.

### PC 라이브
- PC의 Antigravity 브라우저 화면을 연속 영상 스트림으로 보며(4단계 화질 선택) 가상 마우스로 조작할 수 있습니다.

### 기타
- **알림**: agent가 작업을 마치거나 확인이 필요할 때 푸시 알림을 보내며, 각각 켜고 끌 수 있습니다. 알림에서 바로 답장할 수 있고, 잠금 화면에서는 대화 내용을 숨길 수 있습니다.
- **앱 잠금**: 1분 이상 떠났다가 다시 열면 지문 또는 화면 잠금 인증이 필요합니다.
- **모양**: 기본 Claude 스타일 외에 Material You, Miuix 테마를 선택할 수 있고, 강조 색상 사용자 지정 및 글꼴 파일 가져오기를 지원합니다.
- **자동 업데이트**: 앱 시작 시 새 버전을 확인해 탭 한 번으로 다운로드 및 설치하며, PC 서비스는 페어링 페이지에서 한 번에 업그레이드할 수 있습니다.
- **11개 언어**: 简体中文, 繁體中文（台灣）, 繁體中文（香港）, 日本語, English, 한국어, Español, Français, Deutsch, Русский, Português.

## 요구 사항

- Windows 10/11(Antigravity가 설치되어 실행 중이어야 함).
- Android 10 이상.
  현재 실제 기기 테스트는 Xiaomi 15 Pro에서만 했습니다. 다른 기기에서 문제가 있으면 [Issue](https://github.com/GXGLoveYoimiya/AG-Remote/issues)로 알려 주세요.
- PC와 스마트폰 모두 Tailscale이 설치되어 있고 같은 계정으로 로그인되어 있어야 함.

## 설치

1. [Releases](https://github.com/GXGLoveYoimiya/AG-Remote/releases)에서 `AGRemote-PC-x.y.zip`을 다운로드해 압축을 풀고 `install.cmd`를 두 번 클릭합니다.
   - `%LOCALAPPDATA%\AGRemote`에 설치되며 관리자 권한이 필요하지 않습니다.
   - Tailscale 주소만 허용하는 방화벽 규칙을 추가할 때만 권한 확인 창이 한 번 뜹니다.
   - Node.js가 내장되어 있어 별도로 설치할 필요가 없습니다.
2. 설치가 끝나면 페어링 페이지가 자동으로 열립니다. 이후에는 시작 메뉴나 바탕화면의 ‘AG Remote’로 다시 열 수 있습니다.
3. 스마트폰에 `AGRemote-x.y.apk`를 설치합니다. Releases에서 받거나 페어링 페이지에 표시된 다운로드 링크를 스마트폰 브라우저로 여세요.
4. 앱을 열고 페어링 페이지에 나온 PC 주소와 6자리 페어링 코드를 입력합니다.

**업데이트**: 앱에 새 버전이 나오면 자동으로 알려주며, PC 서비스는 페어링 페이지에서 ‘업데이트 확인’을 누르면 바로 업그레이드됩니다.

**제거**: `%LOCALAPPDATA%\AGRemote\uninstall.cmd`를 실행하세요. `-Purge`를 붙이면 페어링 데이터도 함께 삭제됩니다.

## 보안 설계

- **연결 허용 대상**: 서비스는 로컬호스트와 Tailscale 주소(`100.64.0.0/10`)의 연결만 허용합니다. 스마트폰은 먼저 페어링 코드로 토큰을 발급받아야 하며, 이후 모든 요청에 이 토큰을 포함해야 합니다.
- **페어링 페이지**: PC 로컬에서만 열 수 있습니다. 요청의 출발지 주소와 `Host` 헤더를 검사하며(DNS 리바인딩 방지), 설정 변경 요청에는 사용자 지정 헤더와 동일 출처 `Origin`도 함께 요구합니다(CSRF 방지).
- **웹 프록시**(내장 브라우저가 PC 네트워크를 사용할 때 적용): 페어링된 기기(최근 인증 토큰으로 요청한 주소)만 사용할 수 있으며, 이를 통해 서비스 자체에 접근할 수는 없습니다.
- **Antigravity CSRF 토큰 읽기**: PC 서비스는 Antigravity가 로컬에 기록한 `~/.gemini/antigravity/daemon/hub_<port>.json`에서 이 토큰을 읽어(구버전은 프로세스 실행 인자에서 읽음) 로컬 API를 호출합니다. 전체 과정은 PC 내부에서만 이루어집니다.

## 문제 해결

- **앱이 PC에 연결되지 않거나 스마트폰에서 `http://100.x.x.x:5100/dl`이 열리지 않는 경우**: 스마트폰에서 다른 프록시나 VPN 앱이 실행 중이라면 Tailscale 주소까지 해당 앱으로 우회되고 있을 수 있습니다. 그 앱에서 `100.64.0.0/10` 대역에 직접 연결 규칙을 추가하세요.
- **페어링 페이지에 ‘Antigravity에 연결되지 않음’이 표시되는 경우**: PC에서 Antigravity가 실행 중인지 확인하세요. 페어링 페이지에 구체적인 원인이 표시되며, 민감한 정보가 제거된 진단 정보를 복사할 수 있습니다.
- **알림이 오지 않는 경우**: 시스템 설정에서 AG Remote의 알림을 허용하고 배터리 사용을 ‘제한 없음’으로 설정한 뒤 자동 실행을 허용하세요.

## 소스에서 빌드

| 구성 요소 | 명령어 | 설명 |
|---|---|---|
| Android 앱 | `android/build.sh` | JDK 17+ 및 Gradle 9가 필요합니다. 서명 설정은 환경 변수 `SIGN_PROPS`로 지정하며(`android/app/build.gradle` 참고), 지정하지 않으면 debug 키로 서명됩니다. |
| PC 설치 패키지 | `tools/build-pc-package.ps1` | Node.js 22.13+가 필요합니다. 제어 구성 요소 `wincap.exe`는 Windows에 기본 포함된 .NET Framework 컴파일러로 빌드됩니다. |
| 아이콘 | `tools/make-icon.ps1` | `bridge/app-icon.svg`에서 `app.ico`를 생성하며 Android 아이콘과 동일한 그래픽을 사용합니다. |

## 만든 이 및 감사의 글

GXGLoveYoimiya가 주도하고 Claude(Anthropic) 및 Gemini(Google, Antigravity 경유, GitHub에는 `gemini-code-assist[bot]`로 표기)의 도움을 받아 작성되었습니다.

## 라이선스

[GPL-3.0](../../LICENSE)
