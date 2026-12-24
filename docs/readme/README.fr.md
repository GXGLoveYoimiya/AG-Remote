<p align="center"><img src="../../bridge/app-icon.svg" width="96" alt=""></p>

<h1 align="center">AG Remote</h1>

<p align="center">Pilotez Antigravity sur votre PC à distance depuis une application Android native</p>

<p align="center"><a href="../../README.md">简体中文</a> · <a href="README.zh-TW.md">繁體中文（台灣）</a> · <a href="README.zh-HK.md">繁體中文（香港）</a> · <a href="README.ja.md">日本語</a> · <a href="README.en.md">English</a> · <a href="README.ko.md">한국어</a> · <a href="README.es.md">Español</a> · <b>Français</b> · <a href="README.de.md">Deutsch</a> · <a href="README.ru.md">Русский</a> · <a href="README.pt.md">Português</a></p>

> Projet non officiel, sans lien avec Google. Il s'appuie sur l'API locale interne fournie par Antigravity, qui peut nécessiter des adaptations après une mise à jour d'Antigravity. Ce projet est uniquement destiné au contrôle à distance personnel d'une installation officielle d'Antigravity sur votre propre PC via un réseau privé ; il ne prend pas en charge et n'autorise pas le proxy inverse d'API, le partage de compte ou tout usage commercial.

> **État de la maintenance :** Google propose désormais une application mobile officielle d’Antigravity ; ce projet pourrait donc ne plus être mis à jour et cesser d’être maintenu à tout moment. Si une mise à jour d’Antigravity casse la compatibilité, elle ne sera pas forcément corrigée.

## Captures d'écran

**Discussion**

<p><img src="../screenshots/v1.4/home.jpg" width="160" alt="Accueil">
<img src="../screenshots/v1.4/voice-chat.jpg" width="160" alt="Discussion avec appel vocal">
<img src="../screenshots/v1.4/live-voice.jpg" width="160" alt="Voix en temps réel">
<img src="../screenshots/v1.4/math.jpg" width="160" alt="Formules">
<img src="../screenshots/v1.4/models.jpg" width="160" alt="Choix du modèle">
<img src="../screenshots/v1.4/orchestrator.jpg" width="160" alt="Orchestrator">
<img src="../screenshots/v1.4/thinking.jpg" width="160" alt="Niveau de réflexion"></p>

**Saisie**

<p><img src="../screenshots/v1.4/attach.jpg" width="160" alt="Ajouter à la discussion">
<img src="../screenshots/v1.4/slash.jpg" width="160" alt="Commandes slash">
<img src="../screenshots/v1.4/mention.jpg" width="160" alt="Mentions"></p>

**Barre latérale et automatisations**

<p><img src="../screenshots/v1.4/drawer.jpg" width="160" alt="Barre latérale">
<img src="../screenshots/v1.4/new-automation.jpg" width="160" alt="Nouvelle automatisation"></p>

**Navigateur et vue en direct du PC**

<p><img src="../screenshots/v1.4/browser.jpg" width="160" alt="Navigateur">
<img src="../screenshots/v1.4/tab-menu.jpg" width="160" alt="Menu d'onglet">
<img src="../screenshots/v1.4/pc-live.jpg" width="160" alt="Vue en direct du PC"></p>

**Paramètres**

<p><img src="../screenshots/v1.4/settings.jpg" width="160" alt="Paramètres">
<img src="../screenshots/v1.4/settings-2.jpg" width="160" alt="Paramètres">
<img src="../screenshots/v1.4/usage.jpg" width="160" alt="Utilisation">
<img src="../screenshots/v1.4/voice-settings.jpg" width="160" alt="Réglages de la voix en temps réel">
<img src="../screenshots/v1.4/notifications.jpg" width="160" alt="Notifications">
<img src="../screenshots/v1.4/sandbox.jpg" width="160" alt="Mode sandbox">
<img src="../screenshots/v1.4/link-open.jpg" width="160" alt="Ouvrir les liens avec">
<img src="../screenshots/v1.4/theme.jpg" width="160" alt="Thème et couleurs">
<img src="../screenshots/v1.4/font.jpg" width="160" alt="Police">
<img src="../screenshots/v1.4/language.jpg" width="160" alt="Langue"></p>

## Présentation

AG Remote vous permet d'utiliser Antigravity depuis votre téléphone comme si vous étiez devant votre PC : suivre le travail de l'agent, envoyer des messages, approuver des actions et changer de modèle. Il comprend deux composants :

- **Application Android** : interface native Compose, sans encapsulage web.
- **Service PC** : un léger programme Node.js qui adapte l'API locale `language_server` d'Antigravity pour un usage mobile fluide.

Le téléphone et le PC communiquent via [Tailscale](https://tailscale.com/), sans passer par aucun serveur tiers.

## Fonctionnalités

### Discussions
- Parcourez, créez et poursuivez vos discussions avec suivi en temps réel ; les étapes de réflexion et appels d'outils sont regroupés dans un bloc dépliable « Raisonnement ».
- Prise en charge de Markdown, blocs de code (vue plein écran), tableaux (défilement horizontal) et formules mathématiques (retour à la ligne automatique en mode portrait).
- **Approbations** : approuvez ou refusez les commandes et demandes d'autorisation de l'agent, répondez à ses questions et poursuivez un plan proposé d'un simple toucher.
- **Rétablir** : retirez votre propre message, avec la possibilité d'annuler aussi les modifications de fichiers.
- **Question annexe** : posez une question en parallèle avec le contexte de la discussion en cours, sans interrompre le fil principal.
- **Sous-agents** : consultez-les dans l'aperçu, ouvrez-en un en discussion complète, ou arrêtez-les un par un ou tous ensemble.
- **Revue** : consultez ligne par ligne, avant et après, chaque fichier modifié par la discussion (activez « Afficher toutes les modifications » dans les réglages).

### Saisie
- Appareil photo, photos et pièces jointes ; mentionnez des plugins avec `@` ; avec « Mentionner des fichiers avec @ » activé dans les réglages, vous pouvez aussi rechercher et mentionner des fichiers du PC, ou saisir un chemin pour parcourir les dossiers.
- Menu slash `/` : commandes intégrées d'Antigravity (comme `/plan` et `/goal`), ainsi que les compétences et règles synchronisées avec Customizations sur PC, avec l'icône de leur plugin.
- Saisie vocale (via la reconnaissance vocale d'Antigravity) et **appels vocaux en direct** avec Antigravity.
- Les messages envoyés pendant que l'agent travaille sont mis en file d'attente et transmis dès la fin du tour en cours.

### Modèles et autorisations
- Changez de modèle (y compris les combinaisons Orchestrator), le niveau de réflexion et le préréglage d'autorisations, en synchronisation bidirectionnelle avec le PC.
- Un anneau près du champ de saisie indique la part de quota utilisée ; touchez-le pour voir l'utilisation par groupe de modèles.

### Barre latérale et gestion
- Même organisation que sur PC : Épinglés, Projets et Discussions, chaque section étant repliable.
- L'ordre des discussions épinglées (y compris personnalisé) et l'état non lu sont synchronisés dans les deux sens avec le PC.
- **Projets** : créer, renommer et supprimer ; les paramètres du projet couvrent les dossiers, le préréglage d'autorisations et règles, le mode bac à sable, les compétences, les plugins et l'utilisation de tokens des extensions.
- **Automatisations** (tâches planifiées) : créer, modifier, exécuter maintenant et consulter l'historique des exécutions.
- Archiver (annulable), renommer, marquer comme non lu, grouper et filtrer par statut.
- **Extensions** : boutique, plugins installés, compétences, règles et serveurs MCP (activables outil par outil).

### Navigateur intégré
- Multi-onglets : affichage en cartes, glisser latéralement pour fermer (annulable) ; appui long sur un onglet pour copier l'URL, partager, épingler, couper le son du site, fermer les autres onglets, etc.
- Saisissez une URL pour l'ouvrir directement ou effectuez une recherche avec le moteur de votre choix (Google, Bing, Baidu, DuckDuckGo, Yahoo, Yandex).
- Traduisez les pages dans la langue de l'application ; choisissez de naviguer via le PC ou le réseau du téléphone.
- Copiez en une fois les onglets ouverts dans Antigravity sur le PC.

### Vue en direct du PC
- Affichez le navigateur d'Antigravity sur PC en flux vidéo continu, avec quatre niveaux de qualité et une souris virtuelle pour le contrôler.

### Autres
- **Notifications** : alertes lorsque l'agent a terminé ou attend votre approbation, configurables séparément. Vous pouvez répondre directement depuis la notification et masquer le contenu sur l’écran verrouillé.
- **Verrouillage de l’appli** : après 1 minute d’absence, l’ouverture demande l’empreinte ou le verrouillage de l’écran.
- **Apparence** : style Claude par défaut, ou Material You et Miuix ; couleur d'accentuation personnalisée et import de polices.
- **Mises à jour automatiques** : l'app vérifie les nouvelles versions au lancement et les installe d'un geste ; le service PC se met à jour en un clic depuis la page d'association.
- **11 langues** : 简体中文, 繁體中文（台灣）, 繁體中文（香港）, 日本語, English, 한국어, Español, Français, Deutsch, Русский, Português.

## Prérequis

- Windows 10/11 avec Antigravity installé et ouvert.
- Android 10 ou version ultérieure.
  Pour l'instant, l'application n'a été testée que sur un Xiaomi 15 Pro. En cas de problème sur un autre appareil, n'hésitez pas à ouvrir une [Issue](https://github.com/GXGLoveYoimiya/AG-Remote/issues).
- Tailscale installé sur le PC et le téléphone, connecté au même compte.

## Installation

1. Téléchargez `AGRemote-PC-x.y.zip` depuis [Releases](https://github.com/GXGLoveYoimiya/AG-Remote/releases), extrayez-le puis double-cliquez sur `install.cmd`.
   - S'installe dans `%LOCALAPPDATA%\AGRemote`, sans droits d'administrateur.
   - Demande une élévation une seule fois pour ajouter une règle de pare-feu n'autorisant que les adresses Tailscale.
   - Node.js est inclus : aucune installation séparée n'est requise.
2. La page d'association s'ouvre automatiquement à la fin. Vous pourrez la rouvrir depuis « AG Remote » dans le menu Démarrer ou sur le bureau.
3. Installez `AGRemote-x.y.apk` sur votre téléphone, depuis Releases ou en ouvrant le lien de téléchargement affiché sur la page d'association.
4. Ouvrez l'application et saisissez l'adresse du PC ainsi que le code d'association à 6 chiffres.

**Mise à jour** : l'app vous avertit dès qu'une nouvelle version est disponible ; côté PC, cliquez sur « Rechercher des mises à jour » sur la page d'association.

**Désinstallation** : exécutez `%LOCALAPPDATA%\AGRemote\uninstall.cmd`. Ajoutez `-Purge` pour supprimer également les données d'association.

## Sécurité

- **Qui peut se connecter** : le service n'accepte que les connexions locales et depuis les adresses Tailscale (`100.64.0.0/10`) ; le téléphone doit d'abord échanger le code d'association contre un jeton, requis à chaque requête.
- **Page d'association** : accessible uniquement en local sur le PC. Elle vérifie l'adresse source et l'en-tête `Host` (contre le rebinding DNS) ; toute modification exige en plus un en-tête personnalisé et un `Origin` de même origine (protection CSRF).
- **Proxy web** (utilisé par le navigateur intégré via le PC) : réservé aux appareils associés (adresses récemment authentifiées par jeton) et sans accès possible au service lui-même.
- **Lecture du jeton CSRF d'Antigravity** : le service PC lit ce jeton dans le fichier local `~/.gemini/antigravity/daemon/hub_<port>.json` écrit par Antigravity (ou depuis les arguments de lancement sur d'anciennes versions) pour appeler son API locale. Tout reste strictement local au PC.

## Dépannage

- **L'app ne se connecte pas au PC ou le téléphone n'ouvre pas `http://100.x.x.x:5100/dl`** : si un autre proxy ou VPN tourne sur le téléphone, il détourne peut-être les adresses Tailscale. Ajoutez une règle directe pour `100.64.0.0/10` dans cette application.
- **La page d'association indique qu'elle ne joint pas Antigravity** : vérifiez qu'Antigravity est bien ouvert sur le PC. La page affiche la cause exacte et permet de copier les diagnostics (sans données sensibles).
- **Aucune notification reçue** : autorisez les notifications pour AG Remote dans les paramètres système, réglez la batterie sur « Non restreinte » et autorisez le démarrage automatique.

## Compiler depuis les sources

| Élément | Commande | Remarques |
|---|---|---|
| App Android | `android/build.sh` | Nécessite JDK 17+ et Gradle 9. La configuration de signature se définit via la variable d'environnement `SIGN_PROPS` (voir `android/app/build.gradle`) ; à défaut, la clé de debug est utilisée. |
| Paquet PC | `tools/build-pc-package.ps1` | Nécessite Node.js 22.13+. L'outil de contrôle `wincap.exe` est compilé avec le compilateur .NET Framework intégré à Windows. |
| Icône | `tools/make-icon.ps1` | Génère `app.ico` à partir de `bridge/app-icon.svg`, le même visuel que l'icône Android. |

## Crédits

Projet mené par GXGLoveYoimiya, écrit avec l'aide de Claude (Anthropic) et Gemini (Google, via Antigravity ; crédité sur GitHub sous `gemini-code-assist[bot]`).

## Licence

[GPL-3.0](../../LICENSE)
