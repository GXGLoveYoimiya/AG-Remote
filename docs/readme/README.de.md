<p align="center"><img src="../../bridge/app-icon.svg" width="96" alt=""></p>

<h1 align="center">AG Remote</h1>

<p align="center">Antigravity auf dem PC per nativer Android-App fernsteuern</p>

<p align="center"><a href="../../README.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文（台灣）</a> · <a href="README.zh-HK.md">繁體中文（香港）</a> · <a href="README.ja.md">日本語</a> · <a href="README.en.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <b>Deutsch</b> · <a href="README.ru.md">Русский</a> · <a href="README.pt.md">Português</a></p>

> Inoffizielles Projekt, nicht mit Google verbunden. Es nutzt die lokale, interne Schnittstelle von Antigravity, weshalb nach Antigravity-Updates Anpassungen nötig sein können. Dieses Projekt dient ausschließlich der persönlichen Fernsteuerung einer regulär auf deinem eigenen PC installierten Antigravity-Instanz über ein privates Netzwerk – API-Reverse-Proxying, Account-Sharing oder jegliche kommerzielle Nutzung werden weder unterstützt noch erlaubt.

> **Wartungsstatus:** Google bietet inzwischen eine offizielle Antigravity-App für Mobilgeräte an. Dieses Projekt erhält daher möglicherweise keine Updates mehr und kann jederzeit eingestellt werden. Bricht ein Antigravity-Update die Kompatibilität, wird das nicht unbedingt behoben.

## Screenshots

**Chat**

<p><img src="../screenshots/v1.4/home.jpg" width="160" alt="Startseite">
<img src="../screenshots/v1.4/voice-chat.jpg" width="160" alt="Chat mit Sprachanruf">
<img src="../screenshots/v1.4/live-voice.jpg" width="160" alt="Live-Sprache">
<img src="../screenshots/v1.4/math.jpg" width="160" alt="Formeln">
<img src="../screenshots/v1.4/models.jpg" width="160" alt="Modellauswahl">
<img src="../screenshots/v1.4/orchestrator.jpg" width="160" alt="Orchestrator">
<img src="../screenshots/v1.4/thinking.jpg" width="160" alt="Denkstufe"></p>

**Eingabe**

<p><img src="../screenshots/v1.4/attach.jpg" width="160" alt="Zum Chat hinzufügen">
<img src="../screenshots/v1.4/slash.jpg" width="160" alt="Slash-Befehle">
<img src="../screenshots/v1.4/mention.jpg" width="160" alt="Erwähnungen"></p>

**Seitenleiste und Automatisierungen**

<p><img src="../screenshots/v1.4/drawer.jpg" width="160" alt="Seitenleiste">
<img src="../screenshots/v1.4/new-automation.jpg" width="160" alt="Neue Automatisierung"></p>

**Browser und PC-Liveansicht**

<p><img src="../screenshots/v1.4/browser.jpg" width="160" alt="Browser">
<img src="../screenshots/v1.4/tab-menu.jpg" width="160" alt="Tab-Menü">
<img src="../screenshots/v1.4/pc-live.jpg" width="160" alt="PC-Liveansicht"></p>

**Einstellungen**

<p><img src="../screenshots/v1.4/settings.jpg" width="160" alt="Einstellungen">
<img src="../screenshots/v1.4/settings-2.jpg" width="160" alt="Einstellungen">
<img src="../screenshots/v1.4/usage.jpg" width="160" alt="Nutzung">
<img src="../screenshots/v1.4/voice-settings.jpg" width="160" alt="Live-Sprache-Einstellungen">
<img src="../screenshots/v1.4/notifications.jpg" width="160" alt="Benachrichtigungen">
<img src="../screenshots/v1.4/sandbox.jpg" width="160" alt="Sandbox-Modus">
<img src="../screenshots/v1.4/link-open.jpg" width="160" alt="Links öffnen mit">
<img src="../screenshots/v1.4/theme.jpg" width="160" alt="Design und Farben">
<img src="../screenshots/v1.4/font.jpg" width="160" alt="Schriftart">
<img src="../screenshots/v1.4/language.jpg" width="160" alt="Sprache"></p>

## Was es ist

Mit AG Remote bedienst du Antigravity auf deinem PC bequem vom Handy aus: dem Agenten bei der Arbeit zusehen, Nachrichten senden, Aktionen freigeben und Modelle wechseln – fast so, als säßest du direkt am Rechner. Es besteht aus zwei Teilen:

- **Android-App**: Eine native Compose-Oberfläche, kein Web-Wrapper.
- **PC-Dienst**: Ein kleines Node.js-Programm, das die lokale `language_server`-Schnittstelle von Antigravity für das Smartphone aufbereitet.

Handy und PC verbinden sich direkt über [Tailscale](https://tailscale.com/), ohne Umweg über fremde Server.

## Funktionen

### Chats
- Unterhaltungen ansehen, neu starten und fortführen – mit Live-Fortschritt; Denkschritte und Tool-Aufrufe stecken übersichtlich im einklappbaren Bereich „Denkprozess“.
- Markdown, Codeblöcke (inklusive Vollbildansicht), Tabellen (horizontal scrollbar) und mathematische Formeln (lange Formeln brechen im Hochformat automatisch um).
- **Freigaben**: Befehle und Berechtigungsanfragen des Agenten genehmigen oder ablehnen, Rückfragen beantworten und einen vorgeschlagenen Plan mit einem Tipp fortsetzen.
- **Zurücksetzen**: Eigene Nachrichten zurückziehen und auf Wunsch auch die Dateiänderungen rückgängig machen.
- **Nebenfrage**: Mit dem aktuellen Chat als Kontext eine Frage nebenbei stellen, ohne den Hauptchat zu unterbrechen.
- **Subagenten**: In der Übersicht ansehen, als vollständigen Chat öffnen oder einzeln bzw. alle auf einmal stoppen.
- **Prüfen**: Jede im Chat geänderte Datei zeilenweise vorher und nachher ansehen („Vollständige Änderungen anzeigen“ in den Einstellungen einschalten).

### Eingabe
- Kamera, Fotos und Dateien anhängen; Plugins mit `@` erwähnen; mit „Dateien mit @ erwähnen“ in den Einstellungen lassen sich auch Dateien auf dem PC suchen und erwähnen oder per Pfadeingabe Ordner für Ordner durchsuchen.
- `/` Slash-Menü: Integrierte Befehle von Antigravity (wie `/plan` und `/goal`) sowie Skills und Regeln passend zu Customizations auf dem PC, jeweils mit Plugin-Icon.
- Spracheingabe (mit der Spracherkennung von Antigravity) und **Live-Sprachgespräche** mit Antigravity.
- Nachrichten, die während eines laufenden Durchgangs gesendet werden, landen in der Warteschlange und gehen direkt danach raus.

### Modelle und Berechtigungen
- Modell (inklusive Orchestrator-Kombinationen), Denkstufe und Berechtigungsvorlage wechseln – in beide Richtungen mit dem PC synchronisiert.
- Ein Ring neben dem Eingabefeld zeigt das verbrauchte Kontingent; ein Tipp öffnet die Nutzung pro Modellgruppe.

### Seitenleiste und Verwaltung
- Gleiches Layout wie am PC: Angeheftet, Projekte und Chats, jeweils einklappbar.
- Reihenfolge angehefteter Chats (auch benutzerdefiniert) und Ungelesen-Status bleiben beidseitig mit dem PC synchron.
- **Projekte**: Anlegen, umbenennen und löschen; Projekteinstellungen umfassen Ordner, Berechtigungsvorlage und Regeln, Sandbox-Modus, Skills, Plugins sowie den Token-Verbrauch von Erweiterungen.
- **Automatisierungen** (zeitgesteuerte Aufgaben): Erstellen, bearbeiten, jetzt ausführen und Ausführungsverlauf prüfen.
- Archivieren (rückgängig machbar), umbenennen, als ungelesen markieren, gruppieren und nach Status filtern.
- **Erweiterungen**: Marktplatz, installierte Plugins, Skills, Regeln und MCP-Server (Werkzeuge einzeln schaltbar).

### Integrierter Browser
- Mehrere Tabs: Kartenansicht, zum Schließen seitlich wischen (rückgängig machbar); Tab gedrückt halten, um die URL zu kopieren, zu teilen, anzupinnen, die Website stummzuschalten, andere Tabs zu schließen usw.
- URL direkt öffnen oder beliebige Begriffe mit der gewählten Suchmaschine suchen (Google, Bing, Baidu, DuckDuckGo, Yahoo, Yandex).
- Webseiten in die App-Sprache übersetzen; wahlweise über den PC oder das Handynetz surfen.
- Alle in Antigravity auf dem PC offenen Tabs auf einmal übernehmen.

### PC-Liveansicht
- Den Browser von Antigravity am PC als fortlaufenden Videostream in vier Qualitätsstufen ansehen und per virtueller Maus steuern.

### Weitere Funktionen
- **Benachrichtigungen**: Push-Hinweise, wenn der Agent fertig ist oder deine Bestätigung benötigt, einzeln umschaltbar. Antworten direkt aus der Benachrichtigung und Inhalte auf dem Sperrbildschirm ausblenden.
- **App-Sperre**: Nach 1 Minute Abwesenheit verlangt die App beim Öffnen Fingerabdruck oder Displaysperre.
- **Darstellung**: Standardmäßig im Claude-Stil, alternativ Material You oder Miuix; eigene Akzentfarbe und Schriftarten-Import.
- **Auto-Update**: Die App prüft beim Start auf neue Versionen und installiert sie mit einem Tipp; der PC-Dienst aktualisiert sich per Klick auf der Kopplungsseite.
- **11 Sprachen**: 简体中文, 繁體中文（台灣）, 繁體中文（香港）, 日本語, English, 한국어, Español, Français, Deutsch, Русский, Português.

## Voraussetzungen

- Windows 10/11 mit installiertem und geöffnetem Antigravity.
- Android 10 oder neuer.
  Bisher nur auf einem Xiaomi 15 Pro getestet. Wenn es auf anderen Geräten Probleme gibt, eröffne bitte ein [Issue](https://github.com/GXGLoveYoimiya/AG-Remote/issues).
- Tailscale auf PC und Handy installiert und mit demselben Konto angemeldet.

## Installation

1. Lade `AGRemote-PC-x.y.zip` aus den [Releases](https://github.com/GXGLoveYoimiya/AG-Remote/releases) herunter, entpacke das Archiv und klicke doppelt auf `install.cmd`.
   - Installiert nach `%LOCALAPPDATA%\AGRemote`, ohne Administratorrechte.
   - Fragt nur einmal nach höheren Rechten, um eine Firewall-Regel anzulegen, die ausschließlich Tailscale-Adressen zulässt.
   - Node.js ist bereits enthalten und muss nicht separat installiert werden.
2. Nach dem Setup öffnet sich automatisch die Kopplungsseite. Später erreichst du sie über „AG Remote“ im Startmenü oder auf dem Desktop.
3. Installiere `AGRemote-x.y.apk` auf dem Handy – entweder aus den Releases oder über den Download-Link auf der Kopplungsseite.
4. Öffne die App und gib die PC-Adresse sowie den 6-stelligen Kopplungscode von der Kopplungsseite ein.

**Updates**: Die App meldet neue Versionen automatisch; beim PC-Dienst genügt ein Klick auf „Nach Updates suchen“ auf der Kopplungsseite.

**Deinstallation**: Führe `%LOCALAPPDATA%\AGRemote\uninstall.cmd` aus. Mit `-Purge` werden auch die Kopplungsdaten entfernt.

## Sicherheitskonzept

- **Wer sich verbinden darf**: Der Dienst akzeptiert nur Verbindungen vom lokalen PC und von Tailscale-Adressen (`100.64.0.0/10`); das Handy tauscht zunächst den Kopplungscode gegen ein Token ein, das danach bei jeder Anfrage mitgeschickt werden muss.
- **Kopplungsseite**: Lässt sich nur lokal am PC öffnen. Quelladresse und `Host`-Header werden geprüft (Schutz vor DNS-Rebinding); Änderungen erfordern zusätzlich einen eigenen Request-Header und gleichen `Origin` (Schutz vor CSRF).
- **Web-Proxy** (wenn der integrierte Browser über den PC surft): Nur für gekoppelte Geräte nutzbar (zuletzt per Token authentifizierte Adressen) und ohne Zugriff auf den Dienst selbst.
- **Antigravitys CSRF-Token lesen**: Der PC-Dienst liest dieses Token aus der lokal von Antigravity geschriebenen Datei `~/.gemini/antigravity/daemon/hub_<port>.json` (bei älteren Versionen aus den Startparametern des Prozesses), um die lokale API aufzurufen. Alles bleibt lokal auf dem PC.

## Fehlerbehebung

- **Die App verbindet sich nicht oder `http://100.x.x.x:5100/dl` öffnet am Handy nicht**: Läuft auf dem Handy ein weiterer Proxy oder ein VPN, leitet dieser eventuell auch Tailscale-Adressen um. Richte in dieser App eine direkte Regel für `100.64.0.0/10` ein.
- **Die Kopplungsseite meldet „Antigravity nicht erreichbar“**: Prüfe, ob Antigravity auf dem PC läuft. Die Seite zeigt den genauen Grund und lässt dich Diagnosedaten (ohne sensible Angaben) kopieren.
- **Keine Benachrichtigungen**: Erlaube Benachrichtigungen für AG Remote in den Systemeinstellungen, stelle die Akkunutzung auf „Uneingeschränkt“ und erlaube den Autostart.

## Aus dem Quellcode bauen

| Teil | Befehl | Hinweise |
|---|---|---|
| Android-App | `android/build.sh` | Benötigt JDK 17+ und Gradle 9. Die Signaturkonfiguration wird über die Umgebungsvariable `SIGN_PROPS` angegeben (siehe `android/app/build.gradle`); ohne Angabe wird mit dem Debug-Schlüssel signiert. |
| PC-Paket | `tools/build-pc-package.ps1` | Benötigt Node.js 22.13+. Die Steuerungskomponente `wincap.exe` wird mit dem in Windows enthaltenen .NET-Framework-Compiler erstellt. |
| Icon | `tools/make-icon.ps1` | Erzeugt `app.ico` aus `bridge/app-icon.svg` – derselben Vorlage wie das Android-Icon. |

## Danksagung

Geleitet von GXGLoveYoimiya, programmiert mit Unterstützung von Claude (Anthropic) und Gemini (Google, über Antigravity; auf GitHub als `gemini-code-assist[bot]` aufgeführt).

## Lizenz

[GPL-3.0](../../LICENSE)
