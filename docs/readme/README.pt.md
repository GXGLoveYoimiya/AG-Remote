<p align="center"><img src="../../bridge/app-icon.svg" width="96" alt=""></p>

<h1 align="center">AG Remote</h1>

<p align="center">Controle o Antigravity no seu PC remotamente com um app Android nativo</p>

<p align="center"><a href="../../README.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文（台灣）</a> · <a href="README.zh-HK.md">繁體中文（香港）</a> · <a href="README.ja.md">日本語</a> · <a href="README.en.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.es.md">Español</a> · <a href="README.fr.md">Français</a> · <a href="README.de.md">Deutsch</a> · <a href="README.ru.md">Русский</a> · <b>Português</b></p>

> Projeto não oficial, sem vínculo com o Google. Ele se comunica com a interface interna local oferecida pelo Antigravity, que pode exigir adaptações após atualizações do Antigravity. Este projeto destina-se exclusivamente ao controle remoto pessoal de uma cópia oficial do Antigravity instalada no seu próprio PC em uma rede privada; não oferece suporte nem permite proxy reverso de API, compartilhamento de conta entre várias pessoas ou qualquer uso comercial.

> **Status de manutenção:** o Google agora oferece um app móvel oficial do Antigravity, então este projeto pode não receber mais atualizações e deixar de ser mantido a qualquer momento. Se uma atualização do Antigravity quebrar a compatibilidade, ela pode não ser corrigida.

## Capturas de tela

**Conversa**

<p><img src="../screenshots/v1.4/home.jpg" width="160" alt="Início">
<img src="../screenshots/v1.4/voice-chat.jpg" width="160" alt="Conversa com chamada de voz">
<img src="../screenshots/v1.4/live-voice.jpg" width="160" alt="Voz em tempo real">
<img src="../screenshots/v1.4/math.jpg" width="160" alt="Fórmulas">
<img src="../screenshots/v1.4/models.jpg" width="160" alt="Seletor de modelo">
<img src="../screenshots/v1.4/orchestrator.jpg" width="160" alt="Orchestrator">
<img src="../screenshots/v1.4/thinking.jpg" width="160" alt="Nível de raciocínio"></p>

**Entrada**

<p><img src="../screenshots/v1.4/attach.jpg" width="160" alt="Adicionar à conversa">
<img src="../screenshots/v1.4/slash.jpg" width="160" alt="Comandos de barra">
<img src="../screenshots/v1.4/mention.jpg" width="160" alt="Menções"></p>

**Barra lateral e automações**

<p><img src="../screenshots/v1.4/drawer.jpg" width="160" alt="Barra lateral">
<img src="../screenshots/v1.4/new-automation.jpg" width="160" alt="Nova automação"></p>

**Navegador e visualização ao vivo do PC**

<p><img src="../screenshots/v1.4/browser.jpg" width="160" alt="Navegador">
<img src="../screenshots/v1.4/tab-menu.jpg" width="160" alt="Menu da aba">
<img src="../screenshots/v1.4/pc-live.jpg" width="160" alt="Visualização ao vivo do PC"></p>

**Configurações**

<p><img src="../screenshots/v1.4/settings.jpg" width="160" alt="Configurações">
<img src="../screenshots/v1.4/settings-2.jpg" width="160" alt="Configurações">
<img src="../screenshots/v1.4/usage.jpg" width="160" alt="Uso">
<img src="../screenshots/v1.4/voice-settings.jpg" width="160" alt="Configurações de voz">
<img src="../screenshots/v1.4/notifications.jpg" width="160" alt="Notificações">
<img src="../screenshots/v1.4/sandbox.jpg" width="160" alt="Modo sandbox">
<img src="../screenshots/v1.4/link-open.jpg" width="160" alt="Abrir links com">
<img src="../screenshots/v1.4/theme.jpg" width="160" alt="Tema e cores">
<img src="../screenshots/v1.4/font.jpg" width="160" alt="Fonte">
<img src="../screenshots/v1.4/language.jpg" width="160" alt="Idioma"></p>

## O que é

O AG Remote permite usar o Antigravity do seu PC direto no celular: acompanhar o trabalho do agent, enviar mensagens, aprovar ações e trocar de modelo quase como se estivesse na frente do computador. Ele é dividido em duas partes:

- **App Android**: interface nativa em Compose, sem empacotamento de página web.
- **Serviço no PC**: um pequeno programa em Node.js que organiza a interface local `language_server` do Antigravity para ficar prática no celular.

Celular e PC se conectam via [Tailscale](https://tailscale.com/), sem passar por nenhum servidor de terceiros.

## Recursos

### Conversas
- Veja, crie e retome conversas com progresso em tempo real; etapas de raciocínio e chamadas de ferramentas ficam recolhidas no bloco expansível “Raciocínio”.
- Suporte a Markdown, blocos de código (com visualização em tela cheia), tabelas (rolagem lateral) e fórmulas matemáticas (quebra de linha automática em modo retrato).
- **Aprovações**: aprove ou recuse comandos e pedidos de permissão do agent, responda às perguntas dele e prossiga com um plano proposto em um toque.
- **Reverter**: desfaça sua própria mensagem, podendo reverter também as alterações de arquivos.
- **Pergunta paralela**: faça outra pergunta usando o contexto da conversa atual, sem interromper o chat principal.
- **Subagentes**: acompanhe pela Visão geral, abra como uma conversa completa ou pare um de cada vez ou todos juntos.
- **Revisão**: veja linha a linha, antes e depois, cada arquivo alterado na conversa (ative "Mostrar alterações completas" nas configurações).

### Entrada
- Câmera, fotos e anexos de arquivos; menção a plugins com `@`; com "Mencionar arquivos com @" ativado nas configurações, também dá para buscar e mencionar arquivos do PC, ou digitar um caminho para navegar pelas pastas.
- Menu de barra `/`: comandos nativos do Antigravity (como `/plan` e `/goal`), além das habilidades e regras sincronizadas com Customizations do PC, com o ícone de cada plugin.
- Entrada por voz (usando o reconhecimento de voz do próprio Antigravity) e **conversas por voz em tempo real** com o Antigravity.
- Mensagens enviadas enquanto o agent está rodando entram na fila e são enviadas assim que a rodada atual termina.

### Modelos e permissões
- Troque de modelo (incluindo combinações do Orchestrator), nível de raciocínio e predefinição de permissões, com sincronização nos dois sentidos com o PC.
- Um anel ao lado do campo de texto mostra quanto da cota foi usado; toque para ver o uso por grupo de modelos.

### Barra lateral e gerenciamento
- Mesmo layout do PC: seções recolhíveis de Fixadas, Projetos e Conversas.
- A ordem das conversas fixadas (inclusive personalizada) e o status de não lida sincronizam nos dois sentidos com o PC.
- **Projetos**: crie, renomeie e exclua; as configurações do projeto incluem pastas, predefinição de permissões e regras, modo sandbox, habilidades, plugins e consumo de tokens das extensões.
- **Automações** (tarefas agendadas): crie, edite, execute na hora e consulte o histórico de execuções.
- Arquivar (com opção de desfazer), renomear, marcar como não lida, agrupar e filtrar por status.
- **Extensões**: loja, plugins instalados, habilidades, regras e servidores MCP (com botão individual por ferramenta).

### Navegador integrado
- Múltiplas abas: troca em formato de cartões, deslize para o lado para fechar (com desfazer); pressione e segure uma aba para copiar URL, compartilhar, fixar, silenciar o site, fechar outras abas e mais.
- Digite um endereço para abrir direto ou pesquise qualquer termo no buscador escolhido (Google, Bing, Baidu, DuckDuckGo, Yahoo, Yandex).
- Traduza páginas para o idioma atual do app; escolha navegar pela rede do PC ou pela rede do celular.
- Copie de uma só vez todas as abas abertas no Antigravity do PC.

### PC ao vivo
- Veja o navegador do Antigravity no PC em fluxo contínuo de vídeo, com quatro níveis de qualidade e controle por mouse virtual.

### Outros
- **Notificações**: avisos quando o agent termina ou precisa da sua confirmação, ativáveis separadamente. Dá para responder direto na notificação e ocultar o conteúdo na tela de bloqueio.
- **Bloqueio do app**: após 1 minuto fora, abrir o app pede a digital ou o bloqueio de tela.
- **Aparência**: visual padrão estilo Claude, além de Material You e Miuix; cor de destaque personalizada e importação de fontes.
- **Atualização automática**: o app verifica novas versões ao abrir e instala em um toque; o serviço no PC pode ser atualizado em um clique pela página de pareamento.
- **11 idiomas**: 简体中文, 繁體中文（台灣）, 繁體中文（香港）, 日本語, English, 한국어, Español, Français, Deutsch, Русский, Português.

## Requisitos

- Windows 10/11 com o Antigravity instalado e aberto.
- Android 10 ou superior.
  Até agora, só foi testado em um Xiaomi 15 Pro. Se tiver problemas em outros aparelhos, abra uma [Issue](https://github.com/GXGLoveYoimiya/AG-Remote/issues).
- Tailscale instalado no PC e no celular, conectado à mesma conta.

## Instalação

1. Baixe `AGRemote-PC-x.y.zip` em [Releases](https://github.com/GXGLoveYoimiya/AG-Remote/releases), extraia e dê um duplo clique em `install.cmd`.
   - Instala em `%LOCALAPPDATA%\AGRemote`, sem exigir privilégios de administrador.
   - Pede elevação apenas uma vez para criar a regra de firewall liberando somente endereços do Tailscale.
   - Já inclui o Node.js; não precisa instalar à parte.
2. Ao concluir, a página de pareamento abre automaticamente. Depois, você pode abri-la pelo menu Iniciar ou pelo atalho “AG Remote” na área de trabalho.
3. Instale `AGRemote-x.y.apk` no celular — pelos Releases ou abrindo no navegador do celular o link de download exibido na página de pareamento.
4. Abra o app e informe o endereço do PC e o código de pareamento de 6 dígitos mostrados na página.

**Atualização**: o app avisa quando sai uma nova versão; no PC, clique em “Verificar atualizações” na página de pareamento.

**Desinstalação**: execute `%LOCALAPPDATA%\AGRemote\uninstall.cmd`. Adicione `-Purge` para apagar também os dados de pareamento.

## Segurança

- **Quem pode se conectar**: o serviço aceita conexões apenas locais e de endereços Tailscale (`100.64.0.0/10`); o celular primeiro troca o código de pareamento por um token e precisa enviá-lo em toda requisição.
- **Página de pareamento**: abre somente localmente no PC. Confere o endereço de origem e o cabeçalho `Host` (contra DNS rebinding), e alterações ainda exigem cabeçalho personalizado e `Origin` de mesma origem (contra CSRF).
- **Proxy web** (usado quando o navegador integrado acessa sites pelo PC): restrito a dispositivos pareados (endereços autenticados recentemente com token) e bloqueia acesso ao próprio serviço.
- **Leitura do token CSRF do Antigravity**: o serviço no PC lê esse token no arquivo local `~/.gemini/antigravity/daemon/hub_<port>.json` salvo pelo Antigravity (ou nos argumentos do processo em versões antigas) para chamar a API local. Tudo ocorre apenas no próprio PC.

## Solução de problemas

- **O app não conecta ao PC ou o celular não abre `http://100.x.x.x:5100/dl`**: se houver outro app de proxy ou VPN rodando no celular, ele pode estar desviando os endereços do Tailscale. Adicione uma regra direta para `100.64.0.0/10` nesse app.
- **A página de pareamento diz que não conectou ao Antigravity**: verifique se o Antigravity está aberto no PC. A página mostra o motivo exato e permite copiar diagnósticos (sem dados sensíveis).
- **Não recebo notificações**: permita as notificações do AG Remote nas configurações do sistema, defina o uso da bateria como “Sem restrições” e libere o início automático.

## Compilar do código-fonte

| Parte | Comando | Observações |
|---|---|---|
| App Android | `android/build.sh` | Requer JDK 17+ e Gradle 9. A configuração de assinatura é informada pela variável de ambiente `SIGN_PROPS` (veja `android/app/build.gradle`); sem ela, usa a chave de debug. |
| Pacote do PC | `tools/build-pc-package.ps1` | Requer Node.js 22.13+. O componente de controle `wincap.exe` é compilado com o compilador .NET Framework integrado ao Windows. |
| Ícone | `tools/make-icon.ps1` | Gera `app.ico` a partir de `bridge/app-icon.svg`, a mesma arte do ícone do Android. |

## Créditos

Liderado por GXGLoveYoimiya, com código escrito com o auxílio de Claude (Anthropic) e Gemini (Google, via Antigravity; creditado no GitHub como `gemini-code-assist[bot]`).

## Licença

[GPL-3.0](../../LICENSE)
