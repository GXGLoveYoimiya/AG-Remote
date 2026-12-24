<p align="center"><img src="../../bridge/app-icon.svg" width="96" alt=""></p>

<h1 align="center">AG Remote</h1>

<p align="center">Controla Antigravity en tu PC de forma remota con una app nativa para Android</p>

<p align="center"><a href="../../README.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文（台灣）</a> · <a href="README.zh-HK.md">繁體中文（香港）</a> · <a href="README.ja.md">日本語</a> · <a href="README.en.md">English</a> · <a href="README.ko.md">한국어</a> · <b>Español</b> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a> · <a href="README.ru.md">Русский</a> · <a href="README.pt.md">Português</a></p>

> Proyecto no oficial, sin afiliación con Google. Utiliza la API interna y local que ofrece Antigravity, por lo que podría requerir adaptaciones tras actualizaciones de Antigravity. Este proyecto está pensado únicamente para el control remoto personal de una instalación oficial de Antigravity en tu propio PC a través de una red privada; no admite ni permite su uso como proxy inverso de API, para compartir cuentas entre varias personas ni para ningún fin comercial.

> **Estado del mantenimiento:** Google ya ofrece una app móvil oficial de Antigravity, por lo que este proyecto podría no recibir más actualizaciones y dejar de mantenerse en cualquier momento. Si una actualización de Antigravity rompe la compatibilidad, es posible que no se corrija.

## Capturas de pantalla

**Chat**

<p><img src="../screenshots/v1.4/home.jpg" width="160" alt="Inicio">
<img src="../screenshots/v1.4/voice-chat.jpg" width="160" alt="Chat con llamada de voz">
<img src="../screenshots/v1.4/live-voice.jpg" width="160" alt="Voz en tiempo real">
<img src="../screenshots/v1.4/math.jpg" width="160" alt="Fórmulas">
<img src="../screenshots/v1.4/models.jpg" width="160" alt="Selector de modelo">
<img src="../screenshots/v1.4/orchestrator.jpg" width="160" alt="Orchestrator">
<img src="../screenshots/v1.4/thinking.jpg" width="160" alt="Nivel de razonamiento"></p>

**Entrada**

<p><img src="../screenshots/v1.4/attach.jpg" width="160" alt="Añadir al chat">
<img src="../screenshots/v1.4/slash.jpg" width="160" alt="Comandos de barra">
<img src="../screenshots/v1.4/mention.jpg" width="160" alt="Menciones"></p>

**Barra lateral y automatizaciones**

<p><img src="../screenshots/v1.4/drawer.jpg" width="160" alt="Barra lateral">
<img src="../screenshots/v1.4/new-automation.jpg" width="160" alt="Nueva automatización"></p>

**Navegador y vista en vivo del PC**

<p><img src="../screenshots/v1.4/browser.jpg" width="160" alt="Navegador">
<img src="../screenshots/v1.4/tab-menu.jpg" width="160" alt="Menú de pestaña">
<img src="../screenshots/v1.4/pc-live.jpg" width="160" alt="Vista en vivo del PC"></p>

**Ajustes**

<p><img src="../screenshots/v1.4/settings.jpg" width="160" alt="Ajustes">
<img src="../screenshots/v1.4/settings-2.jpg" width="160" alt="Ajustes">
<img src="../screenshots/v1.4/usage.jpg" width="160" alt="Uso">
<img src="../screenshots/v1.4/voice-settings.jpg" width="160" alt="Ajustes de voz en tiempo real">
<img src="../screenshots/v1.4/notifications.jpg" width="160" alt="Notificaciones">
<img src="../screenshots/v1.4/sandbox.jpg" width="160" alt="Modo sandbox">
<img src="../screenshots/v1.4/link-open.jpg" width="160" alt="Abrir enlaces con">
<img src="../screenshots/v1.4/theme.jpg" width="160" alt="Tema y colores">
<img src="../screenshots/v1.4/font.jpg" width="160" alt="Fuente">
<img src="../screenshots/v1.4/language.jpg" width="160" alt="Idioma"></p>

## Qué es

AG Remote te permite usar Antigravity desde tu teléfono como si estuvieras frente al PC: seguir el trabajo del agent, enviar mensajes, aprobar acciones y cambiar de modelo. Consta de dos partes:

- **App para Android**: interfaz nativa en Compose, sin envoltorios web.
- **Servicio de PC**: un pequeño programa en Node.js que adapta la interfaz local `language_server` de Antigravity para usarla cómodamente en el móvil.

El móvil y el PC se conectan mediante [Tailscale](https://tailscale.com/), sin pasar por ningún servidor de terceros.

## Funciones

### Chats
- Consulta, crea y continúa conversaciones con progreso en tiempo real; los pasos de razonamiento y llamadas a herramientas se agrupan en el bloque desplegable «Proceso de razonamiento».
- Compatible con Markdown, bloques de código (con vista en pantalla completa), tablas (con desplazamiento horizontal) y fórmulas matemáticas (ajuste automático de línea en pantalla vertical).
- **Aprobaciones**: aprueba o rechaza los comandos y solicitudes de permisos del agent y responde a sus preguntas; cuando proponga un plan, puedes continuar con un solo toque.
- **Revertir**: retira tus propios mensajes, con opción de revertir también los cambios en archivos.
- **Pregunta lateral**: haz una consulta aparte usando el contexto del chat actual, sin interrumpir la conversación principal.
- **Subagentes**: míralos en el resumen, ábrelos como chat completo o detén uno o todos de golpe.
- **Revisión**: consulta línea por línea, antes y después, cada archivo que cambió la conversación (activa "Mostrar cambios completos" en Ajustes).

### Entrada
- Cámara, fotos y archivos adjuntos; menciona plugins con `@`; con "Mencionar archivos con @" activado en Ajustes, también puedes buscar y mencionar archivos del PC, o escribir una ruta para recorrer las carpetas.
- Menú de barra `/`: incluye los comandos integrados de Antigravity (como `/plan` y `/goal`), además de las habilidades y reglas sincronizadas con Customizations del PC, con el icono de cada plugin.
- Entrada por voz (con el reconocimiento de voz propio de Antigravity) y **conversaciones de voz en vivo** con Antigravity.
- Los mensajes enviados mientras el agent está trabajando se ponen en cola y se envían al terminar el turno actual.

### Modelos y permisos
- Cambia de modelo (incluidas combinaciones de Orchestrator), nivel de razonamiento y preajuste de permisos, con sincronización bidireccional con el PC.
- El anillo junto al cuadro de texto muestra cuánta cuota llevas usada; tócalo para ver el consumo por grupo de modelos.

### Barra lateral y gestión
- Mismo diseño que en el PC: secciones plegables de Fijados, Proyectos y Chats.
- El orden de chats fijados (incluido el orden personalizado) y el estado de no leído se sincronizan en ambos sentidos con el PC.
- **Proyectos**: crea, renombra y elimina proyectos; sus ajustes abarcan carpetas, preajuste de permisos y reglas, modo sandbox, habilidades, plugins y consumo de tokens de extensiones.
- **Automatizaciones** (tareas programadas): crea, edita, ejecuta al instante y consulta el historial de ejecuciones.
- Archivar (con opción de deshacer), renombrar, marcar como no leído, agrupar y filtrar por estado.
- **Extensiones**: tienda, plugins instalados, habilidades, reglas y servidores MCP (con interruptores individuales por herramienta).

### Navegador integrado
- Varias pestañas: vista en tarjetas, desliza hacia los lados para cerrar (con deshacer) y mantén pulsada una pestaña para copiar la URL, compartir, fijar, silenciar el sitio, cerrar otras pestañas y más.
- Escribe una URL para abrirla directamente o busca cualquier texto con el buscador que elijas (Google, Bing, Baidu, DuckDuckGo, Yahoo, Yandex).
- Traduce páginas al idioma actual de la app y elige si navegar a través del PC o con la red del móvil.
- Importa de una vez las pestañas abiertas en Antigravity en el PC.

### Vista en vivo del PC
- Visualiza el navegador de Antigravity en el PC como un flujo de vídeo continuo, con cuatro niveles de calidad y control mediante ratón virtual.

### Más
- **Notificaciones**: avisos cuando el agent termina o necesita tu aprobación, activables por separado. Puedes responder desde la propia notificación y ocultar el contenido en la pantalla de bloqueo.
- **Bloqueo de la app**: tras 1 minuto fuera, al abrir la app se pide la huella o el bloqueo de pantalla.
- **Apariencia**: estilo Claude por defecto, además de Material You y Miuix; color de acento personalizable e importación de fuentes.
- **Actualización automática**: la app busca nuevas versiones al iniciarse y las instala con un toque; el servicio del PC se actualiza con un clic desde la página de vinculación.
- **11 idiomas**: 简体中文, 繁體中文（台灣）, 繁體中文（香港）, 日本語, English, 한국어, Español, Français, Deutsch, Русский, Português.

## Requisitos

- Windows 10/11 con Antigravity instalado y abierto.
- Android 10 o superior.
  Por ahora solo se ha probado en un Xiaomi 15 Pro. Si tienes problemas en otros dispositivos, abre un [Issue](https://github.com/GXGLoveYoimiya/AG-Remote/issues).
- Tailscale instalado tanto en el PC como en el móvil, con sesión iniciada en la misma cuenta.

## Instalación

1. Descarga `AGRemote-PC-x.y.zip` desde [Releases](https://github.com/GXGLoveYoimiya/AG-Remote/releases), descomprímelo y haz doble clic en `install.cmd`.
   - Se instala en `%LOCALAPPDATA%\AGRemote` sin necesidad de permisos de administrador.
   - Solo pide elevación una vez para añadir una regla de firewall que permita únicamente direcciones de Tailscale.
   - Incluye Node.js integrado; no hace falta instalarlo aparte.
2. Al terminar se abrirá automáticamente la página de vinculación. Más adelante puedes abrirla desde «AG Remote» en el menú Inicio o en el escritorio.
3. Instala `AGRemote-x.y.apk` en el móvil desde Releases o abriendo en el navegador del móvil el enlace de descarga que aparece en la página de vinculación.
4. Abre la app e introduce la dirección del PC y el código de vinculación de 6 dígitos que muestra la página.

**Actualización**: la app te avisará cuando haya una nueva versión; para el servicio del PC, pulsa «Buscar actualizaciones» en la página de vinculación.

**Desinstalación**: ejecuta `%LOCALAPPDATA%\AGRemote\uninstall.cmd`. Añade `-Purge` si quieres borrar también los datos de vinculación.

## Diseño de seguridad

- **Quién puede conectarse**: el servicio solo acepta conexiones locales y de direcciones Tailscale (`100.64.0.0/10`); el móvil debe canjear primero el código de vinculación por un token y enviarlo en cada petición.
- **Página de vinculación**: solo se puede abrir localmente en el PC. Comprueba la dirección de origen y la cabecera `Host` (protección contra DNS rebinding), y los cambios exigen además una cabecera personalizada y `Origin` del mismo origen (protección CSRF).
- **Proxy web** (cuando el navegador integrado navega a través del PC): solo accesible para dispositivos vinculados (direcciones autenticadas recientemente con token) y bloquea el acceso al propio servicio.
- **Lectura del token CSRF de Antigravity**: el servicio del PC lee este token del archivo local `~/.gemini/antigravity/daemon/hub_<port>.json` que escribe Antigravity (o de los parámetros de arranque del proceso en versiones antiguas) para llamar a su API local. Todo ocurre únicamente en el PC.

## Solución de problemas

- **La app no conecta con el PC o el móvil no abre `http://100.x.x.x:5100/dl`**: si tienes otra app de proxy o VPN activa en el móvil, puede estar desviando también las direcciones de Tailscale. Añade una regla directa para `100.64.0.0/10` en esa app.
- **La página de vinculación indica que no conecta con Antigravity**: asegúrate de que Antigravity esté abierto en el PC. La página muestra el motivo exacto y permite copiar información de diagnóstico (sin datos sensibles).
- **No llegan las notificaciones**: permite las notificaciones de AG Remote en los ajustes del sistema, pon el uso de batería en «Sin restricciones» y permite el inicio automático.

## Compilar desde el código fuente

| Componente | Comando | Notas |
|---|---|---|
| App de Android | `android/build.sh` | Requiere JDK 17+ y Gradle 9. La configuración de firma se indica mediante la variable de entorno `SIGN_PROPS` (consulta `android/app/build.gradle`); si no se define, se firma con la clave de debug. |
| Paquete de PC | `tools/build-pc-package.ps1` | Requiere Node.js 22.13+. El componente de control `wincap.exe` se compila con el compilador de .NET Framework incluido en Windows. |
| Icono | `tools/make-icon.ps1` | Genera `app.ico` a partir de `bridge/app-icon.svg`, el mismo diseño que el icono de Android. |

## Créditos

Dirigido por GXGLoveYoimiya, con código desarrollado con la ayuda de Claude (Anthropic) y Gemini (Google, mediante Antigravity; acreditado en GitHub como `gemini-code-assist[bot]`).

## Licencia

[GPL-3.0](../../LICENSE)
