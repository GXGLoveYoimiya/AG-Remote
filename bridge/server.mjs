// AG Remote 电脑端转发服务
// 把 Antigravity 本地 language_server 的对话接口，整理成手机好用的简单 JSON 接口。
// 只依赖 Node 自带模块。默认端口 5100；只接受本机和 Tailscale（100.64.0.0/10）来的连接。
import http from 'node:http';
import https from 'node:https';
import net from 'node:net';
import tls from 'node:tls';
import { execFile, spawn } from 'node:child_process';
import { randomBytes, randomInt, timingSafeEqual, createHash } from 'node:crypto';
import { networkInterfaces, hostname, release, tmpdir } from 'node:os';
import { readFileSync, writeFileSync, mkdirSync, existsSync, readdirSync, statSync, openSync, readSync, closeSync, renameSync, createWriteStream, unlinkSync } from 'node:fs';
import { DatabaseSync } from 'node:sqlite';
import { dirname, join, resolve, sep } from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = dirname(fileURLToPath(import.meta.url));
/** 给手机下载的安装包：环境变量 AGREMOTE_APK → 和本文件放在一起的（安装包里带的）→ 仓库上两级的 AGRemote.apk（build.sh 复制过去的）→ 刚编出来的 release 包。 */
function apkPath() {
  const cands = [process.env.AGREMOTE_APK, join(ROOT, 'AGRemote.apk'), join(ROOT, '..', '..', '..', 'AGRemote.apk'),
    join(ROOT, '..', 'android', 'app', 'build', 'outputs', 'apk', 'release', 'app-release.apk')];
  return cands.find(p => p && existsSync(p)) || cands[1];
}
const DATA = join(ROOT, 'data');
const CONFIG_FILE = join(DATA, 'config.json');
const DRAFTS_FILE = join(DATA, 'drafts.json');
const PORT = Number(process.env.AGR_PORT || 5100);
const APP_VERSION = '1.7.0';
let lastAdminDiscover = 0;
const SVC = '/exa.language_server_pb.LanguageServerService/';

mkdirSync(DATA, { recursive: true });

// ---------------- 配置 / 配对 / 草稿 ----------------
let config = { pairCode: null, devices: [] };
try { config = { ...config, ...JSON.parse(readFileSync(CONFIG_FILE, 'utf8')) }; } catch {}
if (!config.pairCode) config.pairCode = String(randomInt(100000, 1000000));
const saveConfig = () => writeFileSync(CONFIG_FILE, JSON.stringify(config, null, 2));
saveConfig();
writeFileSync(join(DATA, 'pairing-code.txt'), config.pairCode + '\n');

let drafts = {};
try { drafts = JSON.parse(readFileSync(DRAFTS_FILE, 'utf8')) || {}; } catch {}
const saveDrafts = () => { try { writeFileSync(DRAFTS_FILE, JSON.stringify(drafts, null, 2)); } catch {} };

// 日志用本机时间（toISOString 是 UTC，会和电脑时钟差几个小时）
const log = (...a) => console.log(new Date().toLocaleTimeString('en-GB', { hour12: false }), ...a);

/** 带令牌的设备；找不到返回 undefined。 */
function deviceOf(tok) {
  if (!tok) return undefined;
  const b = Buffer.from(tok);
  return config.devices.find(d => {
    const x = Buffer.from(d.token);
    return x.length === b.length && timingSafeEqual(x, b);
  });
}
const tokenOk = tok => !!deviceOf(tok);
/** 给配对页用的设备编号（令牌的摘要，不暴露令牌本身）。 */
const deviceId = d => createHash('sha256').update(d.token).digest('hex').slice(0, 12);
/** 每台设备最近一次访问的时间和 IP（只在内存里，配对页显示“在线/最近在线”用）。 */
const deviceSeen = new Map();
/** 每台设备当前开着的推送连接数（>0 就是在线）。 */
const deviceLive = new Map();
function newPairCode() {
  config.pairCode = String(randomInt(100000, 1000000));
  saveConfig();
  writeFileSync(join(DATA, 'pairing-code.txt'), config.pairCode + '\n');
}

// ---------------- 电脑端配对页（只给这台电脑自己用） ----------------
const LOOPBACK_HOST = /^(127\.0\.0\.1|localhost|\[::1\])(:\d+)?$/i;
const LOOPBACK_ORIGIN = /^http:\/\/(127\.0\.0\.1|localhost|\[::1\])(:\d+)?$/i;
/** 只放行本机直接打开的请求：来源是回环地址、Host 是本机（防 DNS 重绑定）；
 *  改东西的请求还要带自定义头且 Origin 是本机（别的网页跨站发不出来）。 */
function adminOk(req, ip) {
  const a = normIp(ip);
  if (a !== '127.0.0.1' && a !== '::1') return false;
  if (!LOOPBACK_HOST.test(req.headers.host || '')) return false;
  if (req.method !== 'GET' && req.method !== 'HEAD') {
    if (req.headers['x-agr-admin'] !== '1') return false;
    const o = req.headers.origin;
    if (o && !LOOPBACK_ORIGIN.test(o)) return false;
  }
  return true;
}
function tailscaleAddrs() {
  const out = [];
  for (const list of Object.values(networkInterfaces())) {
    for (const n of list || []) {
      if (n.family === 'IPv4' && !n.internal && allowedRemote(n.address)) out.push(n.address);
    }
  }
  return out;
}
function adminState() {
  const now = Date.now();
  return {
    code: config.pairCode,
    version: APP_VERSION,
    port: PORT,
    host: hostname(),
    addrs: tailscaleAddrs(),
    antigravity: !!ls,
    agState: ls ? 'ok' : agDiag.state,
    devices: config.devices.map(d => {
      const id = deviceId(d);
      const seen = deviceSeen.get(id);
      return {
        id, name: d.name || '', pairedAt: d.pairedAt || '',
        lastSeen: seen ? new Date(seen.at).toISOString() : '', ip: seen?.ip || '',
        online: (deviceLive.get(id) || 0) > 0 || (!!seen && now - seen.at < 60000), // App 切后台被系统暂停时不要马上显示离线
      };
    }),
  };
}
/** 诊断信息会被贴到公开的 GitHub issue：把路径里的用户目录换成 %USERPROFILE%，不暴露 Windows 用户名。 */
function redactUser(obj) {
  const home = process.env.USERPROFILE || '';
  let s = JSON.stringify(obj);
  if (home) s = s.split(JSON.stringify(home).slice(1, -1)).join('%USERPROFILE%');
  return JSON.parse(s);
}
/** 配对页和它的接口；不是这些路径返回 false。 */
async function handleAdmin(req, res, path) {
  if (path === '/pair' || path === '/pair/') {
    const html = readFileSync(join(ROOT, 'pair-ui.html'));
    res.writeHead(200, {
      'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-store', 'X-Frame-Options': 'DENY',
      'Content-Security-Policy': "default-src 'self'; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; frame-ancestors 'none'",
    });
    return res.end(html);
  }
  if (path === '/admin/icon.svg') {
    res.writeHead(200, { 'Content-Type': 'image/svg+xml', 'Cache-Control': 'max-age=86400' });
    return res.end(readFileSync(join(ROOT, 'app-icon.svg')));
  }
  // 电脑端检查更新：和 GitHub 最新发布比版本；有新版就下载电脑端安装包，解压后运行里面的安装程序原地升级（会重启服务）
  if (path === '/admin/api/update' && req.method === 'GET') {
    const r = await latestRelease(/[?&]fresh=1/.test(req.url || ''));
    if (!r) return send(res, 502, { error: 'GitHub unreachable' });
    return send(res, 200, { current: APP_VERSION, latest: r.version, newer: newerVer(r.version, APP_VERSION) && !!r.pc, notes: r.notes });
  }
  if (path === '/admin/api/update/install' && req.method === 'POST') {
    const r = await latestRelease(true);
    if (!r?.pc || !newerVer(r.version, APP_VERSION)) return send(res, 409, { error: 'no update' });
    const dir = join(tmpdir(), `AGRemote-update-${r.version}`);
    const zip = dir + '.zip';
    const up = await fetch(r.pc, { headers: { 'User-Agent': 'AGRemote' }, signal: AbortSignal.timeout(600000) });
    if (!up.ok) return send(res, 502, { error: `HTTP ${up.status}` });
    writeFileSync(zip, Buffer.from(await up.arrayBuffer()));
    await new Promise((ok, bad) => execFile('powershell', ['-NoProfile', '-Command',
      `Remove-Item -LiteralPath '${dir}' -Recurse -Force -ErrorAction SilentlyContinue; Expand-Archive -LiteralPath '${zip}' -DestinationPath '${dir}' -Force`],
      { windowsHide: true, timeout: 120000 }, e => e ? bad(e) : ok()));
    const find = d => { for (const f of readdirSync(d, { withFileTypes: true })) {
      const p = join(d, f.name); if (f.isFile() && f.name === 'install.ps1') return p; if (f.isDirectory()) { const x = find(p); if (x) return x; } } return null; };
    const ps1 = find(dir);
    if (!ps1) return send(res, 500, { error: 'install.ps1 not found' });
    send(res, 200, { ok: true, version: r.version });
    // 安装程序会停掉本服务、覆盖文件、再启动服务并打开配对页；单独开一个窗口跑，不跟着本进程退出
    log(`电脑端更新到 ${r.version}：${ps1}`);
    setTimeout(() => spawn('powershell.exe', ['-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', ps1, '-InstallDir', ROOT],
      { detached: true, stdio: 'ignore', cwd: dirname(ps1), windowsHide: true }).unref(), 300); // 后台静默安装，不弹命令行窗口
    return;
  }
  if (path === '/admin/api/state' && req.method === 'GET') {
    // 手机还没连上时没人去找 Antigravity：配对页打开着就每 5 秒找一次，免得一直显示“没开”
    if (!ls && !discovering && Date.now() - lastAdminDiscover > 5000) {
      lastAdminDiscover = Date.now();
      discovering = discover().then(x => { ls = x; return x; }).finally(() => { discovering = null; });
    }
    return send(res, 200, adminState());
  }
  if (path === '/admin/api/diagnostics' && req.method === 'GET') {
    return send(res, 200, { version: APP_VERSION, node: process.versions.node, os: `${process.platform} ${release()}`,
      connected: !!ls, port: PORT, tailscaleAddrs: tailscaleAddrs().length, discovery: redactUser(agDiag) });
  }
  if (path === '/admin/api/new-code' && req.method === 'POST') {
    newPairCode();
    log(`配对码已更换：${config.pairCode}`);
    return send(res, 200, adminState());
  }
  if ((path === '/admin/api/remove' || path === '/admin/api/rename') && req.method === 'POST') {
    const b = await readBody(req);
    const d = config.devices.find(x => deviceId(x) === String(b.id || ''));
    if (!d) return send(res, 404, { error: 'not found' });
    if (path.endsWith('/rename')) {
      d.name = String(b.name || '').trim().slice(0, 60) || d.name;
    } else {
      config.devices = config.devices.filter(x => x !== d);
      const seen = deviceSeen.get(deviceId(d));
      if (seen?.ip) trustedIps.delete(seen.ip); // 代理权限也一起收回
      deviceSeen.delete(deviceId(d));
      log(`已移除设备：${d.name || ''}`);
    }
    saveConfig();
    return send(res, 200, adminState());
  }
  return false;
}

// 代理（手机浏览器走电脑网络）只给已配对的手机用：最近 24 小时内带有效令牌访问过的 IP 才放行
const trustedIps = new Map();
const PROXY_TRUST_MS = 24 * 3600 * 1000;
function normIp(addr = '') { return addr.replace(/^::ffff:/, ''); }
function proxyAllowed(addr = '') {
  const a = normIp(addr);
  if (a === '127.0.0.1' || a === '::1') return true;
  const t = trustedIps.get(a);
  if (t && Date.now() - t < PROXY_TRUST_MS) return true;
  // 桥接重启后内存里的记录没了：已配对设备上次用过的 IP 也放行（存在配置里），免得 WebView 报 407
  return allowedRemote(a) && (config.devices || []).some(d => d.ip === a);
}

function allowedRemote(addr = '') {
  const a = addr.replace(/^::ffff:/, '');
  if (a === '127.0.0.1' || a === '::1') return true;
  const m = a.match(/^100\.(\d+)\./);
  return !!m && +m[1] >= 64 && +m[1] <= 127; // 100.64.0.0/10 = Tailscale
}

// ---------------- 找到 language_server ----------------
let ls = null; // { base, token, pid }

function ps(cmd, timeoutMs = 20000) {
  // 输出强制 UTF-8：用户名/安装路径里有中文等字符时，默认的控制台代码页会把它们弄成乱码
  const full = '[Console]::OutputEncoding = [Text.Encoding]::UTF8; ' + cmd;
  return new Promise(res => execFile('powershell.exe', ['-NoProfile', '-NonInteractive', '-ExecutionPolicy', 'Bypass', '-Command', full],
    { windowsHide: true, maxBuffer: 4 << 20, encoding: 'buffer', timeout: timeoutMs },
    (e, out, err) => res({ out: out ? out.toString('utf8') : '', err: e ? (String(err || '') || e.message).trim().slice(0, 300) : '' })));
}

let lastGood = null; // 上次连上的 language_server（同进程、同端口、同令牌时不用再试探）
/** 最近一次查找 Antigravity 的经过，给配对页显示原因、给用户复制去报问题（不含令牌）。 */
let agDiag = { at: '', state: 'pending', detail: '', processes: [] };

/** 从启动参数里取 CSRF 令牌：兼容 `--csrf_token xxx`、`--csrf_token=xxx` 和带引号的写法。 */
function csrfFrom(cl) {
  return (String(cl || '').match(/--csrf_token(?:=|\s+)"?([^\s"]+)/) || [])[1] || '';
}

/** Antigravity 的数据目录（~/.gemini/antigravity）。 */
const AG_HOME = join(process.env.USERPROFILE || process.env.HOME || '', '.gemini', 'antigravity');

/** 进程还在不在（Windows 上 signal 0 也能用）。 */
function pidAlive(pid) {
  try { process.kill(Number(pid), 0); return true; } catch (e) { return e.code === 'EPERM'; }
}

/**
 * 首选方式：Antigravity 的后台服务每次启动都会写 ~/.gemini/antigravity/daemon/hub_<端口>.json
 * （pid、httpPort、httpsPort、lsVersion、csrfToken）。2.35 起令牌不再出现在启动参数里，只能从这里拿；
 * 这样也不依赖 PowerShell，Antigravity 以管理员身份运行时同样能读到。目录里会残留旧进程的文件，所以要确认进程还在。
 */
async function discoverFromDaemonFiles(diag) {
  const dir = join(AG_HOME, 'daemon');
  let files = [];
  try {
    files = readdirSync(dir).filter(f => /\.json$/i.test(f))
      .map(f => ({ f, t: statSync(join(dir, f)).mtimeMs })).sort((a, b) => b.t - a.t);
  } catch { /* 没有这个目录：老版本或没装 */ }
  diag.daemonFiles = files.length;
  for (const { f } of files) {
    let j;
    try { j = JSON.parse(readFileSync(join(dir, f), 'utf8')); } catch { continue; }
    const port = Number(j.httpPort), token = String(j.csrfToken || '');
    const d = { file: f, pid: j.pid, version: j.lsVersion || '', alive: pidAlive(j.pid), hasToken: !!token, port, probe: '' };
    diag.daemon.push(d);
    if (!d.alive || !token || !port) continue;
    const cand = { base: `http://127.0.0.1:${port}`, token, pid: j.pid, version: d.version, exe: '' };
    if (lastGood && lastGood.base === cand.base && lastGood.token === token && lastGood.pid === cand.pid) { d.probe = 'ok'; return lastGood; }
    try {
      await probe(cand);
      d.probe = 'ok';
      return cand;
    } catch (e) {
      d.probe = String(e.status ? `HTTP ${e.status}` : (e.cause?.code || e.name || e.message)).slice(0, 120);
    }
  }
  return null;
}

async function discover() {
  const diag = { at: new Date().toISOString(), state: '', detail: '', method: '', daemonFiles: 0, daemon: [], antigravityProcesses: 0, processes: [] };
  const viaFile = await discoverFromDaemonFiles(diag);
  if (viaFile) {
    if (lastGood !== viaFile) log(`language_server 已连接：pid ${viaFile.pid} 端口 ${viaFile.base.split(':').pop()}（${viaFile.version || '?'}）`);
    lastGood = viaFile;
    agDiag = { ...diag, state: 'ok', method: 'daemon', detail: `pid ${viaFile.pid} ${viaFile.base} v${viaFile.version}` };
    return viaFile;
  }
  // 退路：老版本没有 daemon 文件时，从进程启动参数里找令牌
  const r = await ps(
    // 不同版本进程名可能带后缀（如 language_server_windows_x64.exe），所以按前缀找；顺便看主程序在不在，用来区分“没开”和“开了但找不到后台”
    "$ag = @(Get-CimInstance Win32_Process -Filter \"Name='Antigravity.exe'\" -ErrorAction SilentlyContinue).Count; " +
    "$ls = @(Get-CimInstance Win32_Process -Filter \"Name LIKE 'language_server%'\" -ErrorAction SilentlyContinue | ForEach-Object { " +
    "$p=$_.ProcessId; $ports=(Get-NetTCPConnection -State Listen -OwningProcess $p -ErrorAction SilentlyContinue).LocalPort -join ','; " +
    "[pscustomobject]@{pid=$p; name=$_.Name; ports=$ports; cl=$_.CommandLine; exe=$_.ExecutablePath} }); " +
    "[pscustomobject]@{ag=$ag; ls=$ls} | ConvertTo-Json -Compress -Depth 4");
  diag.method = 'cmdline';
  let data = null;
  try { data = JSON.parse(r.out || 'null'); } catch {}
  if (!data) {
    agDiag = { ...diag, state: 'psFailed', detail: r.err || 'PowerShell returned nothing' };
    return null;
  }
  diag.antigravityProcesses = Number(data.ag) || 0;
  let list = data.ls || [];
  if (!Array.isArray(list)) list = [list];
  for (const p of list) {
    const token = csrfFrom(p.cl);
    const d = { pid: p.pid, name: p.name || '', exe: p.exe || '', canReadArgs: !!p.cl, hasToken: !!token,
      ports: String(p.ports || '').split(',').filter(Boolean).map(Number), probes: [] };
    diag.processes.push(d);
    if (!token) continue;
    for (const port of d.ports) {
      const cand = { base: `http://127.0.0.1:${port}`, token, pid: p.pid, exe: p.exe || '' };
      if (lastGood && lastGood.base === cand.base && lastGood.token === token && lastGood.pid === p.pid) {
        agDiag = { ...diag, state: 'ok', detail: `pid ${p.pid} port ${port}` };
        return lastGood;
      }
      try {
        await probe(cand);
        lastGood = cand;
        log(`language_server 已连接：pid ${p.pid} 端口 ${port}`);
        d.probes.push({ port, ok: true });
        agDiag = { ...diag, state: 'ok', detail: `pid ${p.pid} port ${port}` };
        return cand;
      } catch (e) {
        d.probes.push({ port, ok: false, error: String(e.status ? `HTTP ${e.status}` : (e.cause?.code || e.name || e.message)).slice(0, 120) });
      }
    }
  }
  // 没连上：给出最可能的原因
  const procs = diag.processes;
  let state;
  if (diag.daemon.some(d => d.alive && d.hasToken && d.probe && d.probe !== 'ok')) state = 'probeFailed';
  else if (!procs.length) state = diag.antigravityProcesses ? 'noLanguageServer' : 'notRunning';
  else if (procs.every(p => !p.canReadArgs)) state = 'noAccess';     // 多半是 Antigravity 以管理员身份运行
  else if (procs.every(p => !p.hasToken)) state = 'noToken';         // 启动参数里没有令牌：可能是不兼容的新版本
  else if (procs.every(p => !p.ports.length)) state = 'noPort';
  else state = 'probeFailed';
  agDiag = { ...diag, state };
  if (state !== 'notRunning') log('没连上 Antigravity：', state, JSON.stringify(procs.map(p => ({ pid: p.pid, args: p.canReadArgs, token: p.hasToken, ports: p.ports, probes: p.probes }))));
  return null;
}

/** 试探一个端口是不是 Antigravity 的接口：先用很轻的模型配置接口；老版本没有它时再用对话列表接口。 */
async function probe(cand) {
  try {
    await rawRpc(cand, 'GetCascadeModelConfigData', {}, 12000);
  } catch (e) {
    if (e.status === 404) await rawRpc(cand, 'GetAllCascadeTrajectories', {}, 12000);
    else throw e;
  }
}

async function rawRpc(target, method, body, timeoutMs = 15000) {
  const ac = new AbortController();
  const t = setTimeout(() => ac.abort(), timeoutMs);
  try {
    const r = await fetch(target.base + SVC + method, {
      method: 'POST', signal: ac.signal,
      headers: { 'Content-Type': 'application/json', 'Connect-Protocol-Version': '1', 'x-codeium-csrf-token': target.token },
      body: JSON.stringify(body ?? {}),
    });
    const text = await r.text();
    if (!r.ok) {
      const err = new Error(`${method} HTTP ${r.status}: ${text.slice(0, 300)}`);
      err.status = r.status;
      throw err;
    }
    return text ? JSON.parse(text) : {};
  } finally { clearTimeout(t); }
}

let discovering = null;
async function rpc(method, body, timeoutMs) {
  for (let attempt = 0; attempt < 2; attempt++) {
    if (!ls) {
      discovering ??= discover().finally(() => { discovering = null; });
      ls = await discovering;
      if (!ls) throw Object.assign(new Error('找不到 Antigravity，请确认它正在运行'), { status: 503 });
    }
    try {
      return await rawRpc(ls, method, body, timeoutMs);
    } catch (e) {
      // 超时只说明 Antigravity 正忙，不是没开：直接报错，别丢掉连接重新查找
      if (e.name === 'AbortError' || e.name === 'TimeoutError') {
        throw Object.assign(new Error(`${method} 超时（Antigravity 可能正忙）`), { status: 504 });
      }
      // 连接被拒或令牌失效 → 重新发现一次（Antigravity 可能重启过）
      if (e.status && e.status !== 401 && e.status !== 403) throw e;
      ls = null;
      if (attempt) throw e;
    }
  }
}

// ---------------- 数据整理 ----------------
const short = (s, p) => String(s || '').replace(p, '').toLowerCase();
const STATUS_MAP = { generating: 'running', queued: 'queued', pending: 'running', running: 'running', waiting: 'waiting',
  done: 'done', invalid: 'error', cleared: 'hidden', canceled: 'canceled', error: 'error', interrupted: 'canceled' };

const HIDDEN = new Set(['checkpoint', 'ephemeral_message', 'conversation_history', 'system_message', 'ki_insertion',
  'knowledge_artifacts', 'memory', 'retrieve_memory', 'directory_rules', 'brain_update', 'dummy', 'wait',
  'trajectory_choice', 'tool_call_choice', 'suggested_responses', 'code_acknowledgement', 'lint_diff', 'task_boundary']);

const TITLES = {
  run_command: '运行命令', command_status: '命令状态', send_command_input: '向命令输入', read_terminal: '读取终端',
  view_file: '查看文件', view_file_outline: '查看文件大纲', view_code_item: '查看代码', view_content_chunk: '查看内容',
  list_directory: '列出目录', grep_search: '搜索内容', find: '查找文件', code_search: '搜索代码', internal_search: '内部搜索',
  search_web: '网页搜索', read_url_content: '读取网页', file_change: '修改文件', code_action: '编辑文件',
  write_to_file: '写入文件', propose_code: '提议代码', move: '移动文件', delete_directory: '删除目录',
  mcp_tool: 'MCP 工具', invoke_subagent: '子 agent', browser_subagent: '浏览器子 agent', open_browser_url: '打开网页',
  generate_image: '生成图片', ask_question: '提问', notify_user: '通知', error_message: '错误', finish: '完成',
  tool_search: '查找工具', git_commit: 'Git 提交', clipboard: '剪贴板',
};

const uriPath = u => { try { return decodeURIComponent(String(u).replace(/^file:\/\/\/?/, '')); } catch { return String(u); } };
const cut = (s, n = 6000) => { s = String(s ?? ''); return s.length > n ? s.slice(0, n) + `\n…（已截断，共 ${s.length} 字）` : s; };

function firstString(o, keys) {
  for (const k of keys) {
    const v = o?.[k];
    if (typeof v === 'string' && v.trim()) return v;
  }
  return '';
}

function payloadOf(step) {
  for (const [k, v] of Object.entries(step)) {
    if (['type', 'status', 'metadata', 'error', 'permissions', 'taskDetails', 'customExtensions', 'requestedInteraction',
      'completedInteractions', 'attachments', 'userAnnotations', 'subtrajectory', 'genericStep'].includes(k)) continue;
    if (v && typeof v === 'object') return v;
  }
  return {};
}

function normalizeStep(step, index) {
  const type = short(step.type, 'CORTEX_STEP_TYPE_');
  let status = STATUS_MAP[short(step.status, 'CORTEX_STEP_STATUS_')] || 'done';
  const p = payloadOf(step);
  const out = { i: index, type, status, kind: 'tool', title: TITLES[type] || type.replace(/_/g, ' '), text: '', detail: '',
    startTime: step.metadata?.createdAt || step.metadata?.startedAt || '',
    time: step.metadata?.completedAt || step.metadata?.finishedGeneratingAt || step.metadata?.createdAt || '',
    trajectoryId: step.metadata?.sourceTrajectoryStepInfo?.trajectoryId || '' };

  if (type === 'user_input') {
    out.kind = 'user';
    out.text = ((p.items || []).map(x => x.text || '').join('') || p.userResponse || '').trim();
    out.mentions = (p.items || []).map(x => {
      const pl = x.item?.plugin;
      if (pl) return { name: pl.displayName || pl.name || '', logo: pl.logo || '' };
      const f = x.item?.file || x.item?.directory;
      const path = uriPath(f?.absoluteUri || '').replace(/\\/g, '/').replace(/\/+$/, '');
      return path ? { name: path.split('/').pop(), logo: '', kind: x.item.file ? 'file' : 'dir' } : null;
    }).filter(Boolean);
    // 这条消息带的附件（Antigravity 存在 brain/<对话>/.user_uploaded 里），只传路径，图片由手机再单独取
    out.attachments = (p.media || []).filter(m => m.uri).map(m => ({
      name: m.displayName || String(m.uri).split(/[\\/]/).pop(),
      mime: m.mimeType || '',
      path: String(m.uri),
    }));
    // 大文件附件是先传到电脑再在正文末尾写一行说明（见 appendPathAttachments）：显示时把说明行换回附件卡片
    out.text = out.text.replace(PATH_ATTACH_RE, (_, name, size, path) => {
      const p = path.trim();
      if (!out.attachments.some(a => a.path.toLowerCase() === p.toLowerCase())) {
        let bytes = parseUploadSize(size);
        // 旧版没算大小，说明里写的是 0 B：上传目录里的文件按实际大小补上
        if (!bytes && isUploadPath(p)) try { bytes = statSync(p).size; } catch {}
        out.attachments.push({ name: name.trim(), mime: mimeOf(p), path: p, size: bytes });
      }
      return '';
    }).replace(/\n{3,}/g, '\n\n').trim();
    // 实时语音里，语音模型把任务转给 agent 时会以“用户消息”的形式插入内部指令和对话转写，
    // 这不是用户自己发的，不显示（双方说的话由语音记录 voiceChats 单独提供）
    if (/<voice_instructions>|<talker_agent_context>/.test(out.text)) { out.kind = 'hidden'; out.voice = true; }
  } else if (type === 'planner_response') {
    out.kind = 'assistant';
    out.text = p.modifiedResponse || p.response || '';
    out.thinking = cut(p.thinking || '', 4000);
    out.model = step.metadata?.generatorModel || '';
    out.attachments = mediaAttachments(p.media, index);
    // 回复里用 ![..](file:///C:/..) 引用电脑上的图片：当附件缩略图显示，图片语法从正文去掉
    const refs = fileRefs(out.text, true);
    for (const r of refs) if (!out.attachments.some(a => a.path.toLowerCase() === r.path.toLowerCase())) out.attachments.push(r);
    out.text = out.text.replace(FILE_IMG_RE, '').replace(/\n{3,}/g, '\n\n').trim();
    if (!out.text && !out.thinking && !out.attachments.length) out.kind = 'hidden';
  } else if (type === 'run_command') {
    out.text = p.commandLine || p.proposedCommandLine || [p.command, ...(p.args || [])].filter(Boolean).join(' ');
    out.sub = p.cwd ? uriPath(p.cwd) : '';
    out.detail = cut(p.combinedOutput?.full || p.combinedOutput?.truncated || p.combinedOutputSnapshot?.full || '');
    if (p.exitCode !== undefined) out.sub = `${out.sub ? out.sub + ' · ' : ''}退出码 ${p.exitCode}`;
  } else if (['file_change', 'write_to_file', 'propose_code'].includes(type)) {
    out.kind = 'file';
    out.text = uriPath(p.absolutePathUri || p.targetFileUri || '');
    out.sub = short(p.fileChangeType, 'FILE_CHANGE_TYPE_');
    out.detail = cut(diffText(p.diff) || (p.replacementChunks || []).map(c => `- ${c.targetContent ?? ''}\n+ ${c.replacementContent ?? ''}`).join('\n'));
    const { additions, deletions } = countDiffLines(p.diff);
    if (additions > 0 || deletions > 0) {
      out.additions = additions;
      out.deletions = deletions;
      out.sub = `${out.sub ? out.sub + ' · ' : ''}+${additions} −${deletions}`;
    }
  } else if (type === 'code_action') {
    out.kind = 'file';
    const spec = p.actionSpec || {};
    out.text = uriPath(firstString(spec.createFile || spec.command || spec, ['absoluteUri', 'absolutePathUri', 'path', 'uri'])
      || findDeep(spec, /uri$|path$/i) || '');
    out.sub = p.description || '';
    const diff = p.actionResult?.edit?.diff || findDeepObj(p.actionResult, 'diff');
    out.detail = cut(diffText(diff));
    let add = Number(p.diffStats?.additions ?? p.diffStats?.linesAdded ?? 0);
    let del = Number(p.diffStats?.deletions ?? p.diffStats?.linesRemoved ?? 0);
    if (add === 0 && del === 0) {
      const c = countDiffLines(diff);
      add = c.additions; del = c.deletions;
    }
    out.additions = add;
    out.deletions = del;
    if (add > 0 || del > 0) out.sub = `${out.sub ? out.sub + ' · ' : ''}+${add} −${del}`;
  } else if (type === 'generic') {
    const toolName = step.metadata?.toolCall?.name || '';
    const render = p.result?.stepRenderInfo || {};
    const parts = Array.isArray(render.titleParts) ? render.titleParts : [];
    if (toolName === 'update_steps') {
      out.kind = 'plan';
      out.title = render.title || '执行计划';
      let parsed = [];
      const rawSteps = p.args?.steps;
      try {
        const arr = typeof rawSteps === 'string' ? JSON.parse(rawSteps) : Array.isArray(rawSteps) ? rawSteps : [];
        parsed = arr.map(s => ({ title: String(s.title || ''), status: String(s.status || 'pending') })).filter(s => s.title);
      } catch {}
      if (!parsed.length && typeof render.markdown === 'string') {
        const markMap = { x: 'done', '>': 'in_progress', '!': 'failed', '-': 'skipped', ' ': 'pending' };
        for (const line of render.markdown.split(/\r?\n/)) {
          const mm = line.match(/^\s*-\s*\[(x|>| |!|-)\]\s*(.+)$/);
          if (mm) parsed.push({ title: mm[2].trim(), status: markMap[mm[1]] || 'pending' });
        }
      }
      out.plan = parsed;
      if (!parsed.length) out.kind = 'hidden';
    } else if (toolName === 'update_focus') {
      out.kind = 'focus';
      out.text = String(p.args?.focus || render.title || '').trim();
      if (!out.text) out.kind = 'hidden';
    } else if (toolName === 'edit_file' || toolName === 'write_file' || parts.some(x => x.fileDiff)) {
      const fdPart = parts.find(x => x.fileDiff)?.fileDiff;
      const fPart = parts.find(x => x.file)?.file;
      out.kind = 'file';
      out.title = toolName === 'write_file' ? '写入文件' : '编辑文件';
      out.text = uriPath(fdPart?.uri || fPart?.uri || p.args?.Path || '');
      out.additions = Number(fdPart?.diffStats?.additions || 0);
      out.deletions = Number(fdPart?.diffStats?.deletions || 0);
      if (out.additions > 0 || out.deletions > 0) out.sub = `+${out.additions} −${out.deletions}`;
    } else if (render.hidden) {
      out.kind = 'hidden';
    } else {
      out.title = TITLES[toolName] || render.titlePrefix || toolName.replace(/_/g, ' ') || '工具';
      out.text = parts.map(pt => pt.text || (pt.file?.uri ? uriPath(pt.file.uri).split('/').pop() : '')).filter(Boolean).join(' ')
        || String(p.args?.toolSummary || render.title || '').trim();
      const term = Array.isArray(render.contentBlocks) ? render.contentBlocks.find(b => b.terminal)?.terminal : null;
      if (term) {
        out.detail = cut([term.command, term.output].filter(Boolean).join('\n'));
        if (term.exitCode !== undefined) out.sub = `退出码 ${term.exitCode}`;
      }
    }
  } else if (type === 'error_message') {
    out.kind = 'error';
    out.text = p.error?.userErrorMessage || p.error?.shortError || p.error?.message || findDeep(p.error, /message|error/i) || '出错了';
    // 错误详情里的原因代码和处理链接（如 VALIDATION_REQUIRED + validation_url：Google 要求重新验证账号）
    try {
      const det = JSON.parse(p.error?.details || '{}')?.error?.details || [];
      const info = det.find(x => String(x?.['@type'] || '').endsWith('ErrorInfo'));
      if (info?.reason) out.errorReason = String(info.reason);
      const url = info?.metadata?.validation_url || det.find(x => String(x?.['@type'] || '').endsWith('Help'))?.links?.[0]?.url;
      if (url && /^https:\/\/[\w.-]*google\.com\//.test(url)) out.actionUrl = url;
    } catch {}
    if (p.shouldShowUser === false) out.kind = 'hidden';
  } else if (type === 'notify_user') {
    out.kind = 'assistant';
    out.text = p.notificationContent || '';
    out.attachments = (p.reviewAbsoluteUris || []).map(u => {
      const path = uriPath(u).replace(/\\/g, '/');
      return { name: path.split('/').pop(), mime: mimeOf(path), path };
    });
  } else if (type === 'ask_question') {
    out.kind = 'ask';
  } else if (type === 'invoke_subagent' || type === 'browser_subagent') {
    const rawId = p.conversationId || p.subagentConversationId || p.cascadeId || p.subtrajectoryId || step.subtrajectory?.cascadeId || '';
    const uriStr = String(p.logAbsoluteUri || firstString(p, ['logAbsoluteUri', 'uri', 'path']) || findDeep(p, /uri$|path$/i) || '');
    const uriMatch = uriStr.match(/[\\/]brain[\\/]([0-9a-f-]{36})[\\/]/i);
    out.subagentId = rawId || (uriMatch ? uriMatch[1] : '');
    out.text = firstString(p, ['role', 'taskName', 'typeName', 'name', 'task']) || out.subagentId.slice(0, 8);
    out.detail = cut(firstString(p, ['prompt', 'task', 'description']) || '', 4000);
  } else if (HIDDEN.has(type)) {
    out.kind = 'hidden';
  } else {
    out.text = uriPath(firstString(p, ['commandLine', 'absolutePathUri', 'directoryPathUri', 'uri', 'url', 'query',
      'searchPattern', 'pattern', 'filePath', 'path', 'toolName', 'name', 'prompt', 'message'])
      || findDeep(p, /uri$|path$|query$|url$/i) || '');
  }

  if (step.error && out.kind !== 'error' && status === 'error') {
    out.sub = `${out.sub ? out.sub + ' · ' : ''}${step.error.userErrorMessage || step.error.shortError || '出错'}`;
  }

  // 待你确认的操作
  const ri = step.requestedInteraction;
  if (ri && status === 'waiting') {
    const [k, spec] = Object.entries(ri)[0] || [];
    if (k) {
      out.waiting = { kind: k, spec: spec || {} };
      if (k === 'askQuestion') out.waiting.questions = (spec?.questions || []).map(q => ({
        question: q.question || '', multi: !!q.isMultiSelect,
        options: (q.options || []).map(o => ({ id: o.id || o.optionId || '', label: o.label || o.text || o.title || o.id || '' })),
      }));
      if (k === 'permission') {
        const action = spec?.resource?.action || '';
        const target = spec?.resource?.target || '';
        const pattern = spec?.suggestedPersistPattern || target;
        out.waiting.action = action;
        out.waiting.target = target;
        out.waiting.label = spec?.actionDescription || '';
        out.waiting.reason = spec?.reason || '';
        out.waiting.grant = action && pattern ? `${action}(${pattern})` : '';
        out.waiting.persistBlocked = spec?.persistSuggestionType === 'PERSIST_SUGGESTION_TYPE_BLOCKED';
        out.waiting.scopes = Array.isArray(spec?.approvalScopeFilter) ? spec.approvalScopeFilter : [];
      }
      if (k === 'filePermission') {
        out.waiting.label = uriPath(spec?.absolutePathUri || '');
        out.waiting.target = out.waiting.label;
        out.waiting.reason = spec?.blockReason === 'BLOCK_REASON_OUTSIDE_WORKSPACE' ? '目标位于当前工作区之外'
          : spec?.blockReason === 'BLOCK_REASON_GITIGNORED' ? '目标在 .gitignore 忽略列表中' : '';
      }
    }
  }
  if (status === 'hidden') out.kind = 'hidden';
  const srcCid = step.metadata?.sourceTrajectoryStepInfo?.cascadeId; if (srcCid) out.srcCid = srcCid; // 这一步属于哪个对话（侧问里继承自主对话的步骤用来过滤）
  return out;
}

const MIME = {
  png: 'image/png', jpg: 'image/jpeg', jpeg: 'image/jpeg', webp: 'image/webp', gif: 'image/gif', bmp: 'image/bmp', svg: 'image/svg+xml',
  pdf: 'application/pdf', md: 'text/markdown', markdown: 'text/markdown', txt: 'text/plain', log: 'text/plain',
  json: 'application/json', csv: 'text/csv', html: 'text/html', htm: 'text/html', xml: 'text/xml', yaml: 'text/plain', yml: 'text/plain',
  js: 'text/plain', mjs: 'text/plain', ts: 'text/plain', py: 'text/plain', kt: 'text/plain', java: 'text/plain', c: 'text/plain',
  cpp: 'text/plain', h: 'text/plain', cs: 'text/plain', go: 'text/plain', rs: 'text/plain', sh: 'text/plain', ps1: 'text/plain',
  bat: 'text/plain', cmd: 'text/plain', css: 'text/plain', ini: 'text/plain', toml: 'text/plain', gradle: 'text/plain', kts: 'text/plain',
  zip: 'application/zip', apk: 'application/vnd.android.package-archive',
  mp4: 'video/mp4', mov: 'video/quicktime', webm: 'video/webm', mkv: 'video/x-matroska', m4v: 'video/mp4', '3gp': 'video/3gpp',
  mp3: 'audio/mpeg', wav: 'audio/wav',
};
// appendPathAttachments 写进正文的大文件附件说明行
const PATH_ATTACH_RE = /^\[Attachment\] (.+?) \(([^()]*)\) is saved on this PC at: (.+?)(?: \(binary file, do not open it with view_file\))?[ \t]*$/gm;
// ![alt](file:///C:/a/b.png) 或 ![alt](C:/a/b.png)
const FILE_IMG_RE = /!\[[^\]]*\]\((?:file:\/\/\/?)?([A-Za-z]:[\\/][^)\s]+)\)/g;
// [文字](file:///C:/a/b.md) 或裸的 file:///C:/... 链接
const FILE_LINK_RE = /\]\((?:file:\/\/\/?)([A-Za-z]:[\\/][^)\s]+)\)|(?:^|\s)file:\/\/\/([A-Za-z]:\/[^\s)]+)/g;

function fileRefs(text, imagesOnly = false) {
  const out = [];
  const add = raw => {
    let path = raw;
    try { path = decodeURIComponent(raw); } catch {}
    path = path.replace(/#.*$/, '').replace(/\\/g, '/');
    if (path && !out.some(x => x.path.toLowerCase() === path.toLowerCase())) out.push({ name: path.split('/').pop(), mime: mimeOf(path), path, ref: '' });
  };
  for (const m of String(text || '').matchAll(FILE_IMG_RE)) add(m[1]);
  if (!imagesOnly) for (const m of String(text || '').matchAll(FILE_LINK_RE)) add(m[1] || m[2]);
  return out;
}

function mimeOf(path) { return MIME[String(path).split('.').pop().toLowerCase()] || 'application/octet-stream'; }

/** Media 列表 → 手机用的附件；有文件路径的给路径，只有内嵌数据的给 “步骤号:序号” 让手机再来取。 */
function mediaAttachments(media, index) {
  return (media || []).map((m, k) => {
    const path = m.uri ? uriPath(m.uri).replace(/\\/g, '/') : '';
    return {
      name: m.displayName || (path ? path.split('/').pop() : `附件${k + 1}`),
      mime: m.mimeType || (path ? mimeOf(path) : ''),
      path,
      ref: path ? '' : `${index}:${k}`,
    };
  });
}

function diffText(diff) {
  if (!diff || typeof diff !== 'object') return '';
  const lines = diff.lines || diff.unifiedDiff?.lines || findDeepObj(diff, 'lines');
  if (Array.isArray(lines)) {
    return lines.map(l => {
      const t = short(l.type, 'UNIFIED_DIFF_LINE_TYPE_');
      const sign = t.includes('insert') || t.includes('add') ? '+' : t.includes('delet') || t.includes('remov') ? '-' : ' ';
      return sign + (l.text ?? l.line ?? '');
    }).join('\n');
  }
  return typeof diff.unifiedDiff === 'string' ? diff.unifiedDiff : '';
}
function countDiffLines(diff) {
  if (!diff || typeof diff !== 'object') return { additions: 0, deletions: 0 };
  const lines = diff.lines || diff.unifiedDiff?.lines || findDeepObj(diff, 'lines');
  if (!Array.isArray(lines)) return { additions: 0, deletions: 0 };
  let additions = 0, deletions = 0;
  for (const l of lines) {
    const t = short(l.type, 'UNIFIED_DIFF_LINE_TYPE_');
    if (t.includes('insert') || t.includes('add')) additions++;
    else if (t.includes('delet') || t.includes('remov')) deletions++;
  }
  return { additions, deletions };
}
// ---------------- 完整改动（改前/改后逐行比较） ----------------
const DIFF_MAX_EDITS = 2000;             // 差异超过这么多行就不再细比，整段按“删旧加新”显示
const DIFF_MAX_CHARS = 2 * 1024 * 1024;  // 单个文件超过这个大小不比较
const DIFF_MAX_LINES = 3000;             // 一个文件最多返回这么多行

function splitLines(text) {
  if (!text) return [];
  const a = String(text).replace(/\r\n?/g, '\n').split('\n');
  if (a[a.length - 1] === '') a.pop(); // 末尾换行不算多出一行
  return a;
}

/** 逐行比较（Myers 算法），返回 [{ t: ' ' | '+' | '-', s: 行内容 }]。 */
function lineDiff(a, b) {
  let head = 0;
  while (head < a.length && head < b.length && a[head] === b[head]) head++;
  let tail = 0;
  while (tail < a.length - head && tail < b.length - head && a[a.length - 1 - tail] === b[b.length - 1 - tail]) tail++;
  const x = a.slice(head, a.length - tail), y = b.slice(head, b.length - tail);
  const keep = l => ({ t: ' ', s: l });
  return [...a.slice(0, head).map(keep), ...middleDiff(x, y), ...a.slice(a.length - tail).map(keep)];
}
function middleDiff(x, y) {
  const n = x.length, m = y.length;
  const whole = () => [...x.map(s => ({ t: '-', s })), ...y.map(s => ({ t: '+', s }))];
  if (!n || !m) return whole();
  const max = Math.min(n + m, DIFF_MAX_EDITS), off = max + 1;
  const v = new Int32Array(2 * max + 3);
  const trace = [];
  let found = -1;
  for (let d = 0; d <= max && found < 0; d++) {
    trace.push(v.slice(off - d - 1, off + d + 2)); // 只存用得到的那一段，下标 k 对应 k + d + 1
    for (let k = -d; k <= d; k += 2) {
      let i = k === -d || (k !== d && v[off + k - 1] < v[off + k + 1]) ? v[off + k + 1] : v[off + k - 1] + 1;
      let j = i - k;
      while (i < n && j < m && x[i] === y[j]) { i++; j++; }
      v[off + k] = i;
      if (i >= n && j >= m) { found = d; break; }
    }
  }
  if (found < 0) return whole();
  const out = [];
  let i = n, j = m;
  for (let d = found; d > 0; d--) {
    const t = trace[d], at = k => t[k + d + 1], k = i - j;
    const pk = k === -d || (k !== d && at(k - 1) < at(k + 1)) ? k + 1 : k - 1;
    const pi = at(pk), pj = pi - pk;
    while (i > pi && j > pj) { out.push({ t: ' ', s: x[--i] }); j--; }
    if (pk === k + 1) out.push({ t: '+', s: y[--j] });
    else out.push({ t: '-', s: x[--i] });
  }
  while (i > 0 && j > 0) { out.push({ t: ' ', s: x[--i] }); j--; }
  return out.reverse();
}

/** 只留改动附近 3 行，拼成一段一段的。 */
function diffHunks(rows, around = 3) {
  const near = new Uint8Array(rows.length);
  rows.forEach((r, i) => {
    if (r.t !== ' ') for (let k = Math.max(0, i - around); k <= Math.min(rows.length - 1, i + around); k++) near[k] = 1;
  });
  const hunks = [];
  let cur = null, oldNo = 1, newNo = 1, count = 0, truncated = false;
  for (let i = 0; i < rows.length; i++) {
    const r = rows[i];
    if (!near[i]) cur = null;
    else if (count >= DIFF_MAX_LINES) { truncated = true; break; }
    else {
      if (!cur) { cur = { oldStart: oldNo, newStart: newNo, lines: [] }; hunks.push(cur); }
      cur.lines.push(r.t + r.s.slice(0, 2000));
      count++;
    }
    if (r.t !== '+') oldNo++;
    if (r.t !== '-') newNo++;
  }
  return { hunks, truncated };
}

/** 这个对话改过的文件：不带 path 时只给每个文件的增删行数；带 path 时给那个文件的完整差异。 */
async function getFileChanges(id, onlyPath = '') {
  const want = onlyPath.replace(/\\/g, '/').toLowerCase();
  const r = await rpc('GetTrajectoryFileDiffs', { conversationId: id }, 30000);
  const files = [];
  for (const d of r.diffs || []) {
    const path = uriPath(d.uri || '').replace(/\\/g, '/');
    if (!path || (want && path.toLowerCase() !== want)) continue;
    const before = d.originalContent || '', after = d.modifiedContent || '';
    const slash = path.lastIndexOf('/');
    const f = { path, name: path.slice(slash + 1), dir: slash > 0 ? path.slice(0, slash) : '', isArtifact: !!d.isArtifactFile,
      updated: d.lastModifiedAt || '', status: !before && after ? 'added' : before && !after ? 'deleted' : 'modified',
      additions: 0, deletions: 0 };
    if (before.length + after.length > DIFF_MAX_CHARS || before.includes('\0') || after.includes('\0')) f.unsupported = true;
    else {
      const rows = lineDiff(splitLines(before), splitLines(after));
      for (const x of rows) { if (x.t === '+') f.additions++; else if (x.t === '-') f.deletions++; }
      if (want) Object.assign(f, diffHunks(rows));
    }
    files.push(f);
  }
  return files.sort((a, b) => b.updated.localeCompare(a.updated));
}

// ---------------- @ 提及文件 ----------------
/** 输入的是盘符路径（D:/xx/yy）：列出那一级里名字对得上的文件和文件夹。 */
function browsePath(q) {
  const p = q.replace(/\\/g, '/');
  const cut = p.lastIndexOf('/') + 1;
  const dir = p.slice(0, cut), part = p.slice(cut).toLowerCase();
  let items = [];
  try { items = readdirSync(dir, { withFileTypes: true }); } catch { return []; }
  return items.filter(x => x.name.toLowerCase().includes(part))
    .sort((a, b) => (b.isDirectory() - a.isDirectory()) || a.name.localeCompare(b.name))
    .slice(0, 30)
    .map(x => ({ path: dir + x.name, name: x.name, dir: dir.replace(/(?<!:)\/$/, ''), isDir: x.isDirectory() }));
}

/** 最近几个对话改过的文件（没有绑定任何文件夹时用来搜），记 30 秒，免得每打一个字都重读。 */
let recentFiles = { at: 0, list: [] };
async function recentChangedFiles() {
  if (Date.now() - recentFiles.at < 30000) return recentFiles.list;
  const ids = (await listConversations()).sort((a, b) => b.updated.localeCompare(a.updated)).slice(0, 8).map(c => c.id);
  const rs = await Promise.all(ids.map(id => rpc('GetTrajectoryFileDiffs', { conversationId: id }, 10000).catch(() => ({}))));
  const list = [...new Set(rs.flatMap(r => (r.diffs || []).filter(d => d.modifiedContent && !d.isArtifactFile).map(d => uriPath(d.uri || '').replace(/\\/g, '/'))))]
    .filter(p => p && !/\/\.gemini\/[^/]+\/brain\//i.test(p)); // 对话自己的临时脚本不算
  recentFiles = { at: Date.now(), list };
  return list;
}

/** 在对话（或新对话所选项目）的文件夹里按名字搜文件；没有就搜所有项目的，都没绑定文件夹时搜最近改过的文件。再加上这个对话改过的文件。 */
async function searchFiles(query, cid, projectId) {
  const q = query.trim();
  if (/^[A-Za-z]:[\\/]/.test(q)) return browsePath(q);
  const meta = cid ? await getConversationMeta(cid).catch(() => null) : null;
  const projects = (await listProjects().catch(() => [])).filter(p => !p.sidecar);
  const pid = projectId || meta?.projectId || '';
  let folders = projects.filter(p => p.id === pid || (cid && p.conversations.includes(cid))).flatMap(p => p.folders);
  if (meta?.workspace) folders.push(meta.workspace);
  if (!folders.length) folders = projects.flatMap(p => p.folders);
  folders = [...new Map(folders.map(f => f.replace(/\\/g, '/').replace(/\/+$/, '')).map(f => [f.toLowerCase(), f])).values()].slice(0, 8);

  const out = new Map();
  const add = (path, dir, isDir) => {
    const key = path.toLowerCase();
    if (path && !out.has(key)) out.set(key, { path, name: path.split('/').pop(), dir, isDir });
  };
  if (cid) {
    const r = await rpc('GetTrajectoryFileDiffs', { conversationId: cid }, 10000).catch(() => ({}));
    for (const d of r.diffs || []) {
      const p = uriPath(d.uri || '').replace(/\\/g, '/');
      if (d.modifiedContent && p.split('/').pop().toLowerCase().includes(q.toLowerCase())) add(p, p.slice(0, p.lastIndexOf('/')), false);
      if (out.size >= 10) break;
    }
  }
  if (!folders.length) {
    for (const p of await recentChangedFiles().catch(() => [])) {
      if (p.split('/').pop().toLowerCase().includes(q.toLowerCase()) && existsSync(p)) add(p, p.slice(0, p.lastIndexOf('/')), false);
      if (out.size >= 20) break;
    }
  }
  const found = await Promise.all(folders.map(f =>
    rpc('SearchFiles', { query: q, workspaceUri: toFileUri(f), maxResults: 20, includeDirectories: true }, 10000).catch(() => ({}))));
  for (const r of found) for (const x of r.results || []) {
    const p = uriPath(x.absoluteUri || '').replace(/\\/g, '/').replace(/\/+$/, '');
    const rel = String(Object.values(x.workspaceUrisToRelativePaths || {})[0] || '').replace(/\\/g, '/');
    add(p, rel.includes('/') ? rel.slice(0, rel.lastIndexOf('/')) : '', x.numFiles !== undefined);
  }
  return [...out.values()].slice(0, 30);
}

function findDeep(o, re, depth = 0) {
  if (!o || typeof o !== 'object' || depth > 4) return '';
  for (const [k, v] of Object.entries(o)) {
    if (typeof v === 'string' && re.test(k) && v) return v;
  }
  for (const v of Object.values(o)) {
    const r = findDeep(v, re, depth + 1);
    if (r) return r;
  }
  return '';
}
function findDeepObj(o, key, depth = 0) {
  if (!o || typeof o !== 'object' || depth > 5) return null;
  if (o[key] && typeof o[key] === 'object') return o[key];
  for (const v of Object.values(o)) {
    const r = findDeepObj(v, key, depth + 1);
    if (r) return r;
  }
  return null;
}

function runStatus(s) { return short(s, 'CASCADE_RUN_STATUS_') || 'idle'; }

const AG_ROOT = join(process.env.USERPROFILE || '', '.gemini', 'antigravity');

/** 解析 protobuf 文本格式里的转义字符串（含 \346\211\213 这种八进制 UTF-8）。 */
function decodePbTextString(raw) {
  const bytes = [];
  for (let i = 0; i < raw.length; i++) {
    if (raw[i] === '\\' && i + 1 < raw.length) {
      const oct = raw.slice(i + 1, i + 4);
      if (/^[0-7]{3}$/.test(oct)) { bytes.push(parseInt(oct, 8)); i += 3; continue; }
      const nxt = raw[++i];
      const map = { n: 10, r: 13, t: 9, '\\': 92, '"': 34, "'": 39 };
      bytes.push(map[nxt] ?? nxt.charCodeAt(0));
    } else {
      for (const b of Buffer.from(raw[i], 'utf8')) bytes.push(b);
    }
  }
  return Buffer.from(bytes).toString('utf8');
}

/** 读取未加载进内存的历史对话标注（annotations/<id>.pbtxt）。 */
function readDiskAnnotation(id) {
  const f = join(AG_ROOT, 'annotations', `${id}.pbtxt`);
  if (!existsSync(f)) return {};
  try {
    const s = readFileSync(f, 'utf8');
    const titleM = /\btitle:"((?:[^"\\]|\\.)*)"/.exec(s);
    const viewM = /\blast_user_view_time:\{[^}]*seconds:(\d+)/.exec(s);
    const presetM = /\bpermission_preset:"([^"]*)"/.exec(s);
    const grpM = /\bconversation_group_id:"((?:[^"\\]|\\.)*)"/.exec(s) || /\bgroup_id:"((?:[^"\\]|\\.)*)"/.exec(s);
    return {
      title: titleM ? decodePbTextString(titleM[1]) : '',
      pinned: /\bpinned:true\b/.test(s),
      archived: /\barchived:true\b/.test(s),
      markedAsUnread: /\bmarked_as_unread:true\b/.test(s),
      lastUserViewTime: viewM ? new Date(Number(viewM[1]) * 1000).toISOString() : '',
      permissionPreset: presetM ? presetM[1] : '',
      groupId: grpM ? decodePbTextString(grpM[1]) : '',
    };
  } catch { return {}; }
}

function normIso(t) {
  if (!t) return '';
  return String(t).trim().replace(' ', 'T').replace(/\+00:00$/, 'Z');
}

let diskConvCache = { mtime: 0, at: 0, data: null };

/** 从 conversation_summaries.db 补齐 Antigravity 重启后尚未加载进内存的历史会话。 */
function listDiskConversations() {
  const dbPath = join(AG_ROOT, 'conversation_summaries.db');
  if (!existsSync(dbPath)) return [];
  let mtime = 0;
  try { mtime = statSync(dbPath).mtimeMs; } catch {}
  if (diskConvCache.data && diskConvCache.mtime === mtime && Date.now() - diskConvCache.at < 10000) {
    return diskConvCache.data;
  }
  let db;
  try {
    db = new DatabaseSync(dbPath, { readOnly: true });
    const rows = db.prepare(`
      SELECT conversation_id, title, step_count, last_modified_time, workspace_uris, status, parent_conversation_id, nesting_depth, project_id, last_user_input_time, group_id
      FROM conversation_summaries
      WHERE (parent_conversation_id = '' OR parent_conversation_id IS NULL) AND nesting_depth = 0
      ORDER BY last_modified_time DESC
    `).all();
    const out = [];
    for (const row of rows) {
      const id = String(row.conversation_id || '');
      if (!id) continue;
      if (!existsSync(join(AG_ROOT, 'conversations', `${id}.db`)) && !existsSync(join(AG_ROOT, 'conversations', `${id}.pb`))) continue;
      const a = readDiskAnnotation(id);
      const updated = normIso(row.last_modified_time);
      const viewed = a.lastUserViewTime || '';
      const ws = String(row.workspace_uris || '').split(/[\n,]/).map(x => uriPath(x.trim())).filter(Boolean)[0] || '';
      out.push({
        id,
        title: a.title || row.title || '新对话',
        status: 'idle',
        steps: Number(row.step_count) || 0,
        updated,
        lastPrompt: normIso(row.last_user_input_time) || updated,
        created: updated,
        workspace: ws,
        pinned: !!a.pinned,
        archived: !!a.archived,
        unread: isUnread(a, updated),
        waiting: false,
        permissionPreset: a.permissionPreset || '',
        groupId: a.groupId || String(row.group_id || ''),
        isAutomation: false,
        // 电脑端重启后还没加载进内存的对话：所属项目从硬盘索引里读（不然项目列表会是空的）
        projectId: row.project_id && row.project_id !== 'outside-of-project' ? String(row.project_id) : '',
      });
    }
    diskConvCache = { mtime, at: Date.now(), data: out };
    return out;
  } catch (e) {
    log('读取历史会话索引失败', e.message);
    return [];
  } finally {
    try { db?.close(); } catch {}
  }
}

function formatTrajectorySummary(id, s) {
  const a = s.annotations || {};
  const m = s.trajectoryMetadata || {};
  const parentId = (m.parentConversationId && m.parentConversationId !== id)
    ? m.parentConversationId
    : (m.rootConversationId && m.rootConversationId !== id ? m.rootConversationId : '');
  const isSubagent = Boolean(parentId);
  const updated = s.lastModifiedTime || s.createdTime || '';
  const lastPrompt = s.lastUserInputTime || updated;
  const viewed = a.lastUserViewTime || '';
  return {
    id,
    title: a.title || m.subagentSpec?.role || s.summary || m.subagentSpec?.typeName || (isSubagent ? '子代理' : '新对话'),
    status: runStatus(s.status),
    steps: s.stepCount || 0,
    updated,
    lastPrompt,
    created: s.createdTime || '',
    workspace: (s.workspaces || []).map(w => uriPath(w.workspaceFolderAbsoluteUri || w.uri || '')).filter(Boolean)[0] || '',
    pinned: !!a.pinned,
    archived: !!a.archived,
    // 官方逻辑：手动标了未读，或者最后一次查看之后又有新动静
    unread: isUnread(a, updated),
    waiting: (s.waitingSteps || []).length > 0,
    permissionPreset: a.permissionPreset || '',
    groupId: a.conversationGroupId || a.groupId || '',
    isAutomation: Boolean(m.sourceMetadata?.sidecar?.sidecarId),
    projectId: m.projectId || '', // 所属项目（自动化开的对话归在自动化项目下）
    parentId,
    isSubagent,
  };
}

async function listConversations() {
  const r = await rpc('GetAllCascadeTrajectories', { excludeSubtrajectories: true });
  const map = new Map();
  // 先铺磁盘上的全部历史会话，再用内存中实时会话覆盖（内存态有最新运行状态与待确认状态）
  for (const c of listDiskConversations()) map.set(c.id, c);
  const sideIds = new Set();
  for (const [id, s] of Object.entries(r.trajectorySummaries || {})) {
    if (s.trajectoryType === 'CORTEX_TRAJECTORY_TYPE_SIDE_QUESTION') { sideIds.add(id); continue; }
    for (const x of s.annotations?.sideQuestionCascadeIds || []) sideIds.add(x);
    map.set(id, formatTrajectorySummary(id, s));
  }
  for (const x of sideIds) map.delete(x); // 侧问属于主对话，不单独出现在对话列表（同电脑端）
  return [...map.values()].sort((a, b) => (b.pinned - a.pinned) || b.updated.localeCompare(a.updated));
}

/**
 * 侧问（同电脑端 Antigravity 的 Side Question）：以主对话为底新开一个“侧问”轨迹，带着主对话的上下文回答，
 * 不打断主对话、也不进主对话的上下文。sideId 有值时是在这个侧问里接着问。侧问只回答问题，不调用工具。
 */
async function askSideQuestion(parentId, b) {
  const text = String(b.text || '').trim();
  if (!text) throw Object.assign(new Error('问题不能为空'), { status: 400 });
  let sid = String(b.sideId || '');
  if (!sid) {
    const r = await rpc('StartCascade', { source: 'CORTEX_TRAJECTORY_SOURCE_CASCADE_CLIENT', trajectoryType: 'CORTEX_TRAJECTORY_TYPE_SIDE_QUESTION',
      baseTrajectoryIdentifier: { cascadeId: parentId } });
    sid = r.cascadeId;
    if (!sid) throw new Error('侧问创建失败');
  }
  let baseCfg = lastUserConfigByConv.get(parentId);
  if (!baseCfg) {
    try {
      const r = await rpc('GetCascadeTrajectorySteps', { cascadeId: parentId }, 30000);
      baseCfg = [...(r.steps || [])].reverse().find(s => s.userInput?.userConfig)?.userInput?.userConfig;
    } catch {}
  }
  const cfg = structuredClone(baseCfg || {});
  const pc = { ...(cfg.plannerConfig || {}) };
  // 模型同主对话发消息：Orchestrator 要同时带上执行模型，否则会报 plan & execute needs execution_model
  if (b.model) {
    const pair = await resolveOrchestratorPair(b.model, b.orchestratorModel, b.orchestratorExecutorModel);
    pc.planModel = pair ? pair.planModel : b.model;
    if (pair?.executionModel) pc.planExecuteConfig = { executionModel: pair.executionModel };
    else delete pc.planExecuteConfig;
  }
  pc.toolConfig = { ...(pc.toolConfig || {}), forceDisableToolCalling: true };
  cfg.plannerConfig = pc;
  await rpc('SendUserCascadeMessage', { cascadeId: sid, items: [{ text }], cascadeConfig: cfg }, 60000);
  return { sideId: sid };
}

/** 主对话下的侧问列表（电脑端记在主对话的注解里：sideQuestionCascadeIds + sideQuestionTitles） */
async function listSideQuestions(parentId) {
  const all = (await rpc('GetAllCascadeTrajectories', {})).trajectorySummaries || {};
  const a = all[parentId]?.annotations || {};
  const titles = a.sideQuestionTitles || {};
  return (a.sideQuestionCascadeIds || []).filter(id => all[id]).map(id => ({
    id, title: titles[id] || all[id]?.summary || '', updated: all[id]?.lastModifiedTime || '',
    running: /RUNNING/.test(all[id]?.status || ''), steps: Number(all[id]?.stepCount) || 0,
  })).reverse();
}

/** 改侧问的标题（电脑端存在主对话注解的 sideQuestionTitles 里） */
async function renameSideQuestion(parentId, sid, title) {
  const t = String(title || '').trim().slice(0, 120);
  if (!sid || !t) throw Object.assign(new Error('标题不能为空'), { status: 400 });
  const all = (await rpc('GetAllCascadeTrajectories', {})).trajectorySummaries || {};
  const a = all[parentId]?.annotations || {};
  const titles = { ...(a.sideQuestionTitles || {}), [sid]: t };
  await rpc('UpdateConversationAnnotations', { cascadeId: parentId, annotations: { sideQuestionCascadeIds: a.sideQuestionCascadeIds || [sid], sideQuestionTitles: titles }, mergeAnnotations: true });
  return { ok: true };
}

async function deleteSideQuestion(parentId, sid) {
  if (!sid) throw Object.assign(new Error('缺少侧问 ID'), { status: 400 });
  try { await rpc('DeleteCascadeTrajectory', { cascadeId: sid }); } catch (e) { if (!/not.?found/i.test(String(e?.message))) throw e; }
  const all = (await rpc('GetAllCascadeTrajectories', {})).trajectorySummaries || {};
  const a = all[parentId]?.annotations || {};
  const ids = (a.sideQuestionCascadeIds || []).filter(x => x !== sid);
  const titles = { ...(a.sideQuestionTitles || {}) }; delete titles[sid];
  await rpc('UpdateConversationAnnotations', { cascadeId: parentId, annotations: { sideQuestionCascadeIds: ids, sideQuestionTitles: titles }, mergeAnnotations: true });
  return { ok: true };
}

async function getConversationMeta(id) {
  const hit = (await listConversations()).find(x => x.id === id);
  if (hit) return hit;
  try {
    const all = await rpc('GetAllCascadeTrajectories', {});
    const s = all?.trajectorySummaries?.[id];
    if (s) return formatTrajectorySummary(id, s);
  } catch {}
  return null;
}

/** 未读：和电脑端 Antigravity 同一个判断（手动标了未读，或最后修改时间的整秒数晚于最后查看时间；从没看过也算未读） */
function isUnread(a, updated) {
  if (a?.markedAsUnread) return true;
  const mod = Date.parse(updated || '');
  if (!Number.isFinite(mod)) return false;
  const viewed = Date.parse(a?.lastUserViewTime || '');
  return Math.floor(mod / 1000) > (Number.isFinite(viewed) ? viewed / 1000 : 0);
}

async function annotate(id, b) {
  const ann = {};
  if (typeof b.title === 'string') ann.title = b.title.trim().slice(0, 200);
  if (typeof b.pinned === 'boolean') ann.pinned = b.pinned;
  if (typeof b.unread === 'boolean') ann.markedAsUnread = b.unread;
  if (b.unread === false) ann.lastUserViewTime = new Date().toISOString();
  if (typeof b.archived === 'boolean') { ann.archived = b.archived; ann.archivalStatusTimestamp = new Date().toISOString(); }
  if (b.viewed) { ann.lastUserViewTime = new Date().toISOString(); ann.markedAsUnread = false; }
  if (typeof b.permissionPreset === 'string' && b.permissionPreset) ann.permissionPreset = b.permissionPreset;
  if (typeof b.groupId === 'string') {
    ann.conversationGroupId = b.groupId;
    if (b.groupId) ann.pinned = false;
  }
  await rpc('UpdateConversationAnnotations', { cascadeId: id, annotations: ann, mergeAnnotations: true });
}

// 本地 transcript.jsonl 缓存：当 Antigravity 对超长对话做上下文压缩、清空早期步骤正文时，
// 自动从 ~/.gemini/antigravity/brain/<id>/.system_generated/logs/transcript.jsonl 补全被裁剪的用户消息与回复。
const transcriptCache = new Map();
function readTranscriptMap(id) {
  try {
    if (!id || !/^[0-9a-f-]{36}$/i.test(id)) return null;
    const f = join(process.env.USERPROFILE || '', '.gemini', 'antigravity', 'brain', id, '.system_generated', 'logs', 'transcript.jsonl');
    if (!existsSync(f)) return null;
    const mtime = statSync(f).mtimeMs;
    const hit = transcriptCache.get(id);
    if (hit && hit.mtime === mtime) return hit.map;
    const map = new Map();
    const lines = readFileSync(f, 'utf8').split('\n');
    for (const line of lines) {
      if (!line) continue;
      let o;
      try { o = JSON.parse(line); } catch { continue; }
      const idx = o.step_index;
      if (typeof idx !== 'number') continue;
      if (o.type === 'USER_INPUT') {
        const raw = String(o.content || '');
        const reqs = [...raw.matchAll(/<USER_REQUEST>\s*([\s\S]*?)\s*<\/USER_REQUEST>/g)].map(m => m[1].trim()).filter(Boolean);
        const text = reqs.length ? reqs.join('\n\n') : (o.source === 'USER_EXPLICIT' ? raw.trim() : '');
        if (!text) continue;
        map.set(idx, {
          i: idx, type: 'user_input', kind: 'user', status: 'done', title: '', text, sub: '', detail: '', thinking: '',
          time: o.created_at || '', trajectoryId: '', attachments: [], mentions: [],
        });
      } else if (o.type === 'PLANNER_RESPONSE') {
        const text = String(o.content || '').trim();
        const thinking = String(o.thinking || '').trim();
        if (!text && !thinking) continue;
        map.set(idx, {
          i: idx, type: 'planner_response', kind: text ? 'assistant' : 'thought', status: 'done', title: '', text, sub: '', detail: '', thinking,
          time: o.created_at || '', trajectoryId: '', attachments: [], mentions: [],
        });
      }
    }
    if (transcriptCache.size >= 8) transcriptCache.delete(transcriptCache.keys().next().value);
    transcriptCache.set(id, { mtime, map });
    return map;
  } catch {
    return null;
  }
}

const lastUserConfigByConv = new Map();
const queuedExtrasByConv = new Map();

// 某一步数据超过 64 MB（比如 agent 用 view_file 读了上传的大视频）时，Antigravity 读步骤会只返回这一步之前的，
// 从这一步开始读则直接报错，后面的回复就都读不到了
const STEP_TOO_BIG_RE = /step at offset \d+ larger than \d+ byte limit/;
/** 遇到过超大步骤的对话 */
const tooBigConvs = new Set();

/** 读原始步骤；遇到超大的那一步改用精简模式（PROD_UI，不带大块内容）单独读出来，再接着往下读。
 *  total = 对话的总步数（已知时传入）：返回的步骤不够时说明被这种超大步骤截断了，继续往后补。 */
async function rawSteps(id, offset, total = 0) {
  const out = [];
  let next = offset;
  for (let guard = 0; guard < 50; guard++) {
    let got, slimmed = false;
    try {
      got = (await rpc('GetCascadeTrajectorySteps', { cascadeId: id, stepOffset: next }, 30000)).steps || [];
    } catch (e) {
      if (!STEP_TOO_BIG_RE.test(String(e?.message || ''))) throw e;
      tooBigConvs.add(id);
      const slim = (await rpc('GetCascadeTrajectorySteps', { cascadeId: id, stepOffset: next, trajectoryVerbosity: 2 }, 30000)
        .catch(() => null))?.steps?.[0];
      if (!slim) break;
      got = [slim];
      slimmed = true;
    }
    if (!got.length) break;
    out.push(...got);
    next += got.length;
    if (total > 0 && next >= total) break;
    // 正常读完一段：没有已知总数（或已够数）就到此为止；刚补读了超大步骤则继续读它后面的
    if (!slimmed && !(total > next)) break;
  }
  return out;
}

async function getSteps(id, offset = 0, limit = 0, total = 0) {
  const allRaw = await rawSteps(id, offset, total);
  const raw = limit > 0 ? allRaw.slice(0, limit) : allRaw;
  const lastUserCfg = [...allRaw].reverse().find(s => s.userInput?.userConfig)?.userInput?.userConfig;
  if (lastUserCfg) lastUserConfigByConv.set(id, lastUserCfg);
  // 这段步骤里最后一次回复用的模型（没有就是 ''，手机端沿用之前的）
  const lastModel = [...raw].reverse().find(s => s.metadata?.generatorModel)?.metadata.generatorModel || '';
  const steps = raw.map((s, k) => normalizeStep(s, offset + k));
  const isCompacted = st => st.kind === 'hidden' && st.status === 'hidden' && !st.voice && (st.type === 'user_input' || st.type === 'planner_response');
  if (steps.some(isCompacted)) {
    const tmap = readTranscriptMap(id);
    if (tmap && tmap.size > 0) {
      for (let k = 0; k < steps.length; k++) {
        const st = steps[k];
        if (isCompacted(st)) {
          const restored = tmap.get(st.i);
          if (restored && restored.type === st.type) steps[k] = restored;
        }
      }
    }
  }
  return { steps, model: lastModel };
}

// ---------------- 模型 / 账户 ----------------
let modelCache = { at: 0, data: null };
let rolesCache = { at: 0, data: null };

const EFFORT_SUFFIX = /-(low|medium|high|xhigh|max)$/;
const EFFORT_ORDER = ['low', 'medium', 'high', 'xhigh', 'max'];

function isOrchestratorModelId(id) {
  return id === 'gemini-pro-coordinator' || id === 'gemini-pro-orchestrator' || String(id || '').startsWith('gemini-pro-orchestrator-');
}

async function modelData() {
  if (modelCache.data && Date.now() - modelCache.at < 30000) return modelCache.data;
  const d = await rpc('GetCascadeModelConfigData', {});
  modelCache = { at: Date.now(), data: d };
  return d;
}

async function orchestratorRoles() {
  if (rolesCache.data && Date.now() - rolesCache.at < 300_000) return rolesCache.data;
  let data = { orchestrators: [], executors: [] };
  try {
    const r = await rpc('GetMendelFlags', {}, 10000);
    const exps = r?.experimentConfig?.experiments || [];
    const hit = exps.find(e => e.keyString === 'orchestrator-model-roles' && !e.disabled);
    const raw = hit?.string ?? hit?.payload?.value ?? '';
    if (raw) {
      const parsed = JSON.parse(raw);
      if (Array.isArray(parsed?.orchestrators) && Array.isArray(parsed?.executors)) {
        data = { orchestrators: parsed.orchestrators.map(String), executors: parsed.executors.map(String) };
      }
    }
  } catch (e) { log('读取 orchestrator-model-roles 失败', e.message); }
  rolesCache = { at: Date.now(), data };
  return data;
}

function pickRoleDefault(configs, roleBases) {
  const effortOf = c => EFFORT_SUFFIX.exec(c.modelId || '')?.[1] || '';
  for (const base of roleBases) {
    const matches = configs.filter(c => c.modelId && !isOrchestratorModelId(c.modelId) && c.modelId.replace(EFFORT_SUFFIX, '') === base && c.modelOrAlias?.model);
    if (matches.length) {
      const high = matches.find(c => effortOf(c) === 'high');
      if (high) return high.modelOrAlias.model;
      return matches.reduce((a, b) => EFFORT_ORDER.indexOf(effortOf(b)) > EFFORT_ORDER.indexOf(effortOf(a)) ? b : a).modelOrAlias.model;
    }
  }
  return '';
}

async function resolveOrchestratorPair(model, reqPlanner = '', reqExecutor = '') {
  if (!model) return null;
  const d = await modelData().catch(() => null);
  const configs = d?.clientModelConfigs || [];
  const picked = configs.find(c => c.modelOrAlias?.model === model);
  if (!picked || !isOrchestratorModelId(picked.modelId || '')) return null;
  const roles = await orchestratorRoles();
  if (!roles.orchestrators.length || !roles.executors.length) return null;
  const st = jetbox || await freshJetbox().catch(() => null);
  const us = st?.userConfig?.userSettings || {};
  const inRole = (m, bases) => {
    const c = configs.find(x => x.modelOrAlias?.model === m);
    return c && c.modelId && !isOrchestratorModelId(c.modelId) && bases.includes(c.modelId.replace(EFFORT_SUFFIX, ''));
  };
  // 手机端按对话传入的规划/执行模型优先（需通过 inRole 校验），未传或不合法时回退到电脑全局设置
  const wantPlanner = typeof reqPlanner === 'string' ? reqPlanner.trim() : '';
  const wantExecutor = typeof reqExecutor === 'string' ? reqExecutor.trim() : '';
  const planner = (wantPlanner && inRole(wantPlanner, roles.orchestrators))
    ? wantPlanner
    : (us.orchestratorModel && inRole(us.orchestratorModel, roles.orchestrators))
      ? us.orchestratorModel : pickRoleDefault(configs, roles.orchestrators);
  const executor = (wantExecutor && inRole(wantExecutor, roles.executors))
    ? wantExecutor
    : (us.orchestratorExecutorModel && inRole(us.orchestratorExecutorModel, roles.executors))
      ? us.orchestratorExecutorModel : pickRoleDefault(configs, roles.executors);
  if (!planner || !executor) return null;
  return planner === executor ? { planModel: planner, executionModel: '' } : { planModel: planner, executionModel: executor };
}

/** 全部按 Antigravity 给的数据分组：groupedModels 里有系列名和思考强度名，没进分组的模型单独成项。 */
function groupOf(d, c) {
  const id = c.modelId || '';
  for (const [key, g] of Object.entries(d.groupedModels || {})) {
    for (const t of g.supportedThinkingLevels || []) {
      if (id === `${key}-${t.thinkingSuffix}`) return { family: g.displayName || key, level: t.thinkingDisplayName || t.thinkingSuffix, grouped: true };
    }
  }
  const orch = /^Orchestrator\s*\(([^)]+)\)$/i.exec(c.label || '');
  if (orch) return { family: 'Orchestrator', level: orch[1].trim(), grouped: false };
  return { family: c.label, level: '', grouped: false };
}

async function listModels() {
  const d = await modelData();
  const byLabel = new Map((d.clientModelConfigs || []).map(c => [c.label, c]));
  const order = (d.clientModelSorts?.[0]?.groups || []).flatMap(g => g.modelLabels || []);
  const labels = [...order, ...[...byLabel.keys()].filter(l => !order.includes(l))];
  const models = labels.map(l => byLabel.get(l)).filter(Boolean).map(c => {
    const { family, level, grouped } = groupOf(d, c);
    return {
      model: c.modelOrAlias?.model || '',
      id: c.modelId || '',
      label: c.label,
      family,
      level,
      grouped,
      desc: c.tagDescription || '',
      tag: c.tagTitle || '',
      // 有 quotaInfo 但没有 remainingFraction = 用完了（值为 0 时会被省略）
      remaining: c.quotaInfo ? (c.quotaInfo.remainingFraction ?? 0) : null,
      reset: c.quotaInfo?.resetTime || '',
      images: !!c.supportsImages,
    };
  });
  const roles = await orchestratorRoles();
  return { defaultModel: d.defaultOverrideModelConfig?.modelOrAlias?.model || models[0]?.model || '', models, orchestratorRoles: roles };
}

const MCP_CONFIG_FILE = join(process.env.USERPROFILE || '', '.gemini', 'config', 'mcp_config.json');
function readMcpConfig() {
  try { const s = readFileSync(MCP_CONFIG_FILE, 'utf8').trim(); return s ? JSON.parse(s) : null; } catch { return null; }
}

async function account() {
  const u = (await rpc('GetUserStatus', {})).userStatus || {};
  const ps = u.planStatus || {};
  const pi = ps.planInfo || {};
  // 额度用 Antigravity 官方的汇总：按模型组，每组有每周和 5 小时两个限额
  let quotaGroups = [];
  let quotaNote = '';
  try {
    const q = (await rpc('RetrieveUserQuotaSummary', {})).response || {};
    quotaNote = q.description || '';
    quotaGroups = (q.groups || []).map(g => ({
      name: g.displayName || '',
      models: String(g.description || '').replace(/^Models within this group:\s*/i, '').split(/,\s*/).filter(Boolean),
      buckets: (g.buckets || []).map(b => ({
        name: b.displayName || '',
        window: b.window || '',
        remaining: b.remainingFraction ?? 0, // 0 会被省略，缺了就是用完了
        reset: b.resetTime || '',
        desc: b.description || '',
      })),
    }));
  } catch (e) { log('读取额度汇总失败', e.message); }
  let useAiCredits = false;
  try { useAiCredits = !!(await freshJetbox()).userConfig?.userSettings?.useAiCredits; } catch {}
  return {
    useAiCredits,
    name: u.name || '', email: u.email || '',
    plan: u.userTier?.name || pi.planName || '',
    promptCredits: { available: ps.availablePromptCredits ?? null, monthly: pi.monthlyPromptCredits ?? null },
    flowCredits: { available: ps.availableFlowCredits ?? null, monthly: pi.monthlyFlowCredits ?? null },
    upgradeText: u.userTier?.upgradeSubscriptionText || '',
    quotaGroups,
    quotaNote,
  };
}

// ---------------- 项目 ----------------
async function listProjects() {
  const ids = ((await rpc('ListProjects', {})).projectIds || []).filter(x => x !== 'outside-of-project');
  if (!ids.length) return [];
  const r = await rpc('ReadProjects', { ids });
  return (r.projects || []).filter(p => !p.archived).map(p => ({
    id: p.id,
    name: p.name || '未命名项目',
    folders: (p.projectResources?.resources || []).map(x => x.folderUri ? uriPath(x.folderUri) : '').filter(Boolean),
    conversations: (p.projectConversations?.conversations || []).map(c => c.conversationId),
    sidecar: !!p.sidecar?.sidecarId, // 自动化/插件自带的项目
  }));
}

async function readProject(id) {
  const r = await rpc('ReadProjects', { ids: [id] });
  const p = r.projects?.[0];
  if (!p) throw Object.assign(new Error('项目不存在'), { status: 404 });
  return p;
}

function toFileUri(folder) {
  const f = String(folder || '').trim().replace(/\\/g, '/');
  if (!f) return '';
  return f.startsWith('file:') ? f : 'file:///' + f.replace(/^\/+/, '');
}

async function getProjectDetail(pid) {
  const p = await readProject(pid);
  const rawResources = p.projectResources?.resources || [];
  const folders = rawResources.map(x => x.folderUri ? uriPath(x.folderUri) : (x.gitFolder?.folderUri ? uriPath(x.gitFolder.folderUri) : '')).filter(Boolean);
  const workspaceUris = rawResources.map(x => x.folderUri || x.gitFolder?.folderUri || '').filter(Boolean);
  const sidecarId = p.sidecar?.sidecarId || '';
  let sidecarName = sidecarId;
  if (sidecarId) {
    try {
      const autos = await listAutomations();
      const hit = autos.find(a => a.id === sidecarId || a.projectId === pid);
      if (hit?.name) sidecarName = hit.name;
    } catch {}
  }
  const pg = p.permissionGrants?.permissionGrants || {};
  const grants = {
    allow: Array.isArray(pg.allow) ? pg.allow.map(String) : [],
    ask: Array.isArray(pg.ask) ? pg.ask.map(String) : [],
    deny: Array.isArray(pg.deny) ? pg.deny.map(String) : [],
  };

  const [custRes, skillsRes, pluginsRes, jb] = await Promise.all([
    rpc('GetCustomizationStates', workspaceUris.length ? { workspaceUris } : {}).catch(() => ({ states: [] })),
    rpc('GetAllSkills', workspaceUris.length ? { workspaceUris } : {}).catch(() => ({ skills: [] })),
    rpc('GetAllPlugins', {}).catch(() => ({ plugins: [] })),
    freshJetbox().catch(() => null),
  ]);

  const tokenItems = [];
  let usedTokens = 0;
  for (const st of (custRes.states || [])) {
    const status = short(st.status, 'STATUS_');
    if (status === 'disabled' || status === 'error') continue;
    const fp = st.path ? uriPath(st.path) : '';
    let bytes = 0;
    if (fp) {
      try { if (existsSync(fp)) bytes = statSync(fp).size; } catch {}
    }
    const tokens = bytes > 0 ? Math.max(1, Math.ceil(bytes / 4)) : 0;
    usedTokens += tokens;
    tokenItems.push({
      name: st.name || (fp ? fp.split(/[\\/]/).pop() : '') || '',
      category: short(st.type, 'REFRESH_CUSTOMIZATION_TYPE_') || 'other',
      scope: short(st.scope, 'SCOPE_') || 'global',
      pluginName: st.pluginName || '',
      tokens,
    });
  }
  tokenItems.sort((a, b) => b.tokens - a.tokens);
  // 电脑端显示的 Token 占用来自 GetTokenBase（精确分词数、预算上限）；拿得到就用它，拿不到才用上面按文件大小的估算
  let tokenMax = 20000;
  try {
    const tbR = await rpc('GetTokenBase', workspaceUris.length ? { workspaceUris } : {}, 15000);
    const base = tbR?.customizationTokenBase;
    if (base) {
      const CAT = { TOKEN_TYPE_SKILLS: '技能库', TOKEN_TYPE_RULES: '规则', TOKEN_TYPE_MCP: 'MCP', TOKEN_TYPE_HOOKS: '钩子', TOKEN_TYPE_WORKFLOWS: '工作流' };
      tokenItems.length = 0;
      for (const g of base.groups || []) {
        const cat = CAT[g.type] || g.name || 'other';
        const kids = g.children || [];
        if (kids.length) for (const k of kids) tokenItems.push({ name: k.name || '', category: cat, scope: '', pluginName: '', tokens: Number(k.numTokens) || 0 });
        else tokenItems.push({ name: g.name || cat, category: cat, scope: '', pluginName: '', tokens: Number(g.numTokens) || 0 });
      }
      tokenItems.sort((a, b) => b.tokens - a.tokens);
      usedTokens = Number(base.totalTokens) || tokenItems.reduce((n, x) => n + x.tokens, 0);
      if (Number(tbR.customizationBudget) > 0) tokenMax = Number(tbR.customizationBudget);
    }
  } catch {}

  const skillSeen = new Set();
  const skills = [];
  for (const sk of (skillsRes.skills || [])) {
    const name = sk.name || '';
    if (!name || skillSeen.has(name)) continue;
    skillSeen.add(name);
    const scope = sk.pluginName ? `plugin:${sk.pluginName}` : (short(sk.scope, 'SCOPE_') || (sk.isGlobal === false ? 'workspace' : 'global'));
    skills.push({
      name,
      description: sk.description || '',
      scope,
      pluginName: sk.pluginName || '',
      path: sk.path ? uriPath(sk.path) : '',
    });
  }

  const jbPlugins = jb?.userConfig?.plugins || {};
  const plugins = (pluginsRes.plugins || []).map(pl => {
    const id = pl.id || pl.name || '';
    const jbEntry = jbPlugins[id] || Object.values(jbPlugins).find(x => x?.installedFrom?.id === id || x?.installedFrom?.id?.endsWith('/' + id));
    const enabled = jbEntry ? !jbEntry.disabled : (pl.enabled !== false);
    const scope = short(pl.scope, 'SCOPE_') || 'global';
    return {
      id,
      name: pl.name || id,
      description: pl.description || '',
      scope,
      enabled,
      path: pl.path ? uriPath(pl.path) : '',
    };
  });

  return {
    id: p.id,
    name: p.name || '未命名项目',
    folders,
    sidecarId,
    sidecarName,
    permissionPreset: p.settings?.permissionPreset || '',
    sandboxMode: typeof p.settings?.sandboxMode === 'boolean' ? p.settings.sandboxMode : null,
    autoExecutionPolicy: p.settings?.autoExecutionPolicy || '',
    grants,
    tokenBudget: { used: usedTokens, max: tokenMax, items: tokenItems },
    skills,
    plugins,
  };
}

async function updateProjectSettings(pid, b) {
  const full = await readProject(pid);
  let isRename = false;
  if (typeof b.name === 'string' && b.name.trim()) {
    const nextName = b.name.trim().slice(0, 100);
    if (nextName !== full.name) { full.name = nextName; isRename = true; }
  }
  if (Array.isArray(b.folders)) {
    const nonFolders = (full.projectResources?.resources || []).filter(r => !r.folderUri);
    const folderRes = b.folders.map(toFileUri).filter(Boolean).map(uri => ({ folderUri: uri }));
    full.projectResources = { resources: [...folderRes, ...nonFolders] };
  }
  if (typeof b.permissionPreset === 'string') {
    const st = { ...(full.settings || {}) };
    if (!b.permissionPreset || b.permissionPreset === 'AGENT_PERMISSION_PRESET_UNSPECIFIED') {
      delete st.permissionPreset;
    } else {
      st.permissionPreset = b.permissionPreset;
    }
    full.settings = st;
  }
  // 项目自己的沙盒：'inherit' = 继承全局（删掉这一项），true/false = 开/关（同电脑端项目设置的 Enable sandbox mode）
  if ('sandboxMode' in b) {
    const st = { ...(full.settings || {}) };
    if (b.sandboxMode === true || b.sandboxMode === false) st.sandboxMode = b.sandboxMode;
    else delete st.sandboxMode;
    full.settings = st;
  }
  if (b.grants && typeof b.grants === 'object') {
    const clean = arr => Array.isArray(arr) ? arr.map(x => String(x || '').trim()).filter(Boolean) : [];
    full.permissionGrants = {
      ...(full.permissionGrants || {}),
      permissionGrants: {
        allow: clean(b.grants.allow),
        ask: clean(b.grants.ask),
        deny: clean(b.grants.deny),
      },
    };
  }
  await rpc('UpdateProject', { project: full, rename: isRename });
  return await getProjectDetail(pid);
}

async function createProject(name, folder) {
  const id = randomUUID();
  const project = { id, name: String(name || '新项目').slice(0, 100) };
  if (folder) {
    const f = String(folder).trim().replace(/\\/g, '/');
    project.projectResources = { resources: [{ folderUri: f.startsWith('file:') ? f : 'file:///' + f.replace(/^\/+/, '') }] };
  }
  await rpc('CreateProject', { project });
  return id;
}

async function setConversationProject(cid, projectId) {
  // 先从原来所在的项目里拿掉，再加到新项目
  const all = await listProjects();
  for (const p of all) {
    if (p.conversations.includes(cid) && p.id !== projectId) {
      const full = await readProject(p.id);
      full.projectConversations = { conversations: (full.projectConversations?.conversations || []).filter(c => c.conversationId !== cid) };
      await rpc('UpdateProject', { project: full });
    }
  }
  if (projectId) {
    const full = await readProject(projectId);
    const list = full.projectConversations?.conversations || [];
    if (!list.some(c => c.conversationId === cid)) {
      full.projectConversations = { conversations: [...list, { conversationId: cid }] };
      await rpc('UpdateProject', { project: full });
    }
  }
}

// ---------------- 自动化（Antigravity 的定时 sidecar） ----------------
async function listAutomations() {
  const r = await rpc('GetSidecars', {});
  return (r.sidecars || []).filter(x => x.config?.builtin === 'schedule').map(x => {
    const args = x.config.args || [];
    const dash = args.indexOf('--');
    return {
      id: x.sidecarId,
      name: x.config.displayName || x.sidecarId,
      description: x.config.description || '',
      schedule: args[0] || '',
      prompt: dash >= 0 ? args.slice(dash + 1).join(' ') : '',
      enabled: x.userConfig?.enabled !== false && !x.config.disabled,
      status: short(x.status, 'SIDECAR_STATUS_'),
      error: x.lastError || '',
      projectId: x.userConfig?.projectId || '',
    };
  });
}

function automationConfig(b) {
  return {
    builtin: 'schedule',
    args: [String(b.schedule), 'agentapi', 'new-conversation', ...(b.model ? [`--model=${b.model}`] : []), '--', String(b.prompt)],
    restartPolicy: 'always',
    displayName: String(b.name || '自动化').slice(0, 100),
    description: String(b.description || ''),
  };
}

async function saveAutomation(b) {
  if (!String(b.schedule || '').trim() || !String(b.prompt || '').trim()) throw Object.assign(new Error('时间和内容都要填'), { status: 400 });
  if (b.id) {
    // 手机端没有“描述/模型”这两项：沿用原来的，不要保存一次就清掉
    try {
      const old = ((await rpc('GetSidecars', {})).sidecars || []).find(x => x.sidecarId === b.id)?.config;
      if (old) {
        if (!b.description) b.description = old.description || '';
        if (!b.model) b.model = ((old.args || []).find(a => /^--model=/.test(a)) || '').slice(8);
      }
    } catch {}
    const cfg = automationConfig(b);
    await rpc('ManageSidecar', { sidecarId: b.id, action: 'SIDECAR_ACTION_UPDATE', config: cfg });
    await waitSidecarApplied(b.id, cfg);
    return b.id;
  }
  const slug = (String(b.name || '').toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '') || 'automation') + '-' + randomBytes(3).toString('hex');
  const cfg = automationConfig(b);
  await rpc('ManageSidecar', { sidecarId: slug, action: 'SIDECAR_ACTION_CREATE', config: cfg });
  await waitSidecarApplied(slug, cfg);
  return slug;
}

/**
 * Antigravity 收到修改几毫秒就回复成功，但要再过约半秒新内容才读得到：
 * 等到读回来的名称、时间和内容都是新的再返回，免得手机马上刷新时看到的还是旧的，以为没保存。最多等 5 秒。
 */
async function waitSidecarApplied(id, cfg) {
  const want = JSON.stringify([cfg.displayName, cfg.args]);
  for (let i = 0; i < 25; i++) {
    try {
      const sc = ((await rpc('GetSidecars', {})).sidecars || []).find(x => x.sidecarId === id);
      if (sc && JSON.stringify([sc.config?.displayName, sc.config?.args]) === want) return;
    } catch {}
    await new Promise(r => setTimeout(r, 200));
  }
}

// ---------------- 动作 ----------------
/** 格式化上传文件大小（与提示文案保持一致，例如 152.3 MB）。 */
function formatUploadSize(bytes) {
  const n = Number(bytes) || 0;
  if (n >= 1024 * 1024 * 1024) return `${(n / (1024 * 1024 * 1024)).toFixed(1)} GB`;
  if (n >= 1024 * 1024) return `${(n / (1024 * 1024)).toFixed(1)} MB`;
  if (n >= 1024) return `${(n / 1024).toFixed(1)} KB`;
  return `${n} B`;
}

/** 是不是手机上传到电脑的文件（%USERPROFILE%\.gemini\antigravity\agremote_uploads 下）。 */
function isUploadPath(p) {
  const root = join(process.env.USERPROFILE || '', '.gemini', 'antigravity', 'agremote_uploads').toLowerCase();
  try { return resolve(String(p)).toLowerCase().startsWith(root + sep); } catch { return false; }
}

/** “95.7 MB” → 字节数（显示附件卡片用，大概值即可）。 */
function parseUploadSize(s) {
  const m = /^([\d.]+)\s*(B|KB|MB|GB)$/i.exec(String(s || '').trim());
  if (!m) return 0;
  return Math.round(parseFloat(m[1]) * ({ B: 1, KB: 1024, MB: 1024 ** 2, GB: 1024 ** 3 })[m[2].toUpperCase()]);
}

/** 将只含本机 path（无 inline data）的大文件附件说明追加到消息正文末尾，避免重复追加。 */
function appendPathAttachments(text, attachments) {
  let out = String(text || '');
  const lines = [];
  for (const a of attachments || []) {
    if (!a || a.data || !a.path) continue;
    const pathStr = String(a.path);
    const marker = `is saved on this PC at: ${pathStr}`;
    if (out.includes(marker)) continue;
    const nameStr = String(a.name || 'file');
    // 手机不传大小，按电脑上实际收到的文件算（只看上传目录里的）
    let size = Number(a.size) || 0;
    if (!size && isUploadPath(pathStr)) {
      try { size = statSync(pathStr).size; } catch {}
    }
    // 视频、压缩包等二进制文件提醒 agent 别当文本读：几十 MB 的内容进了对话记录，这条对话就读不出来了
    const mime = String(a.mime || mimeOf(pathStr));
    const binary = !/^text\/|json|xml|markdown/.test(mime);
    lines.push(`[Attachment] ${nameStr} (${formatUploadSize(size)}) ${marker}${binary ? ' (binary file, do not open it with view_file)' : ''}`);
  }
  if (!lines.length) return out;
  return out ? `${out}\n\n${lines.join('\n')}` : lines.join('\n');
}

/** 手机传来的附件 [{mime, data(base64), name}] → Antigravity 的 media（会存进 brain/<对话>/.user_uploaded 给 agent 看）；只带 path 的大文件不放进 media。 */
function toMedia(attachments) {
  return (attachments || []).filter(a => a && a.data).slice(0, 10).map(a => ({
    mimeType: String(a.mime || 'application/octet-stream'),
    inlineData: String(a.data),
    ...(a.name ? { displayName: String(a.name).slice(0, 200) } : {}),
  }));
}

/** 手机传来的 @ 连接器 -> Antigravity 的上下文项（和电脑上 @Google Drive 一样），放在文字前面。 */
async function mentionItems(mentions) {
  if (!Array.isArray(mentions) || !mentions.length) return [];
  let plugins = {};
  try { plugins = (await freshJetbox()).userConfig?.plugins || {}; } catch {}
  const out = [];
  for (const m of mentions.slice(0, 10)) {
    const key = String(m.key || '');
    if (!key) continue;
    if (m.kind === 'file' || m.kind === 'dir') {
      out.push({ item: { [m.kind === 'file' ? 'file' : 'directory']: { absoluteUri: toFileUri(key) } } });
    } else if ((m.kind || 'plugin') === 'plugin') {
      const dir = plugins[key]?.installDir || join(process.env.USERPROFILE || '', '.gemini', 'config', 'plugins', key);
      let manifest = {};
      try { manifest = JSON.parse(readFileSync(join(dir, 'plugin.json'), 'utf8')); } catch {}
      out.push({ item: { plugin: { name: manifest.name || key, displayName: manifest.displayName || String(m.name || key), path: dir, logo: manifest.logo || '' } } });
    } else {
      out.push({ text: `@${m.name || key} ` });
    }
  }
  if (out.length) out.push({ text: ' ' });
  return out;
}

async function sendMessage(id, text, model, attachments, mentions, delivery, orchestratorModel = '', orchestratorExecutorModel = '') {
  const finalText = appendPathAttachments(text, attachments);
  const body = { cascadeId: id, items: [...await mentionItems(mentions), { text: finalText }], clientMessageId: randomUUID() };
  if (delivery === 'now') body.deliveryStrategy = 'MESSAGE_DELIVERY_STRATEGY_NEXT_INVOCATION';
  else if (delivery === 'queue') body.deliveryStrategy = 'MESSAGE_DELIVERY_STRATEGY_WHEN_IDLE';
  const media = toMedia(attachments);
  if (media.length) body.media = media;
  if (model) {
    // 沿用这个对话最近缓存的 agent 配置（缓存缺失时才兜底拉取，且不因 LS 忙碌阻塞发送）
    let baseCfg = lastUserConfigByConv.get(id);
    if (!baseCfg) {
      try {
        const r = await rpc('GetCascadeTrajectorySteps', { cascadeId: id }, 30000);
        baseCfg = [...(r.steps || [])].reverse().find(s => s.userInput?.userConfig)?.userInput?.userConfig;
        if (baseCfg) lastUserConfigByConv.set(id, baseCfg);
      } catch {}
    }
    const cfg = structuredClone(baseCfg || {});
    const pair = await resolveOrchestratorPair(model, orchestratorModel, orchestratorExecutorModel);
    const pc = { ...(cfg.plannerConfig || {}), planModel: pair ? pair.planModel : model };
    if (pair?.executionModel) pc.planExecuteConfig = { executionModel: pair.executionModel };
    else delete pc.planExecuteConfig;
    cfg.plannerConfig = pc;
    lastUserConfigByConv.set(id, cfg);
    body.cascadeConfig = cfg;
  }
  await rpc('SendUserCascadeMessage', body, media.length ? 90000 : 60000);
  if (delivery === 'queue' && ((attachments && attachments.length) || (mentions && mentions.length))) {
    const now = Date.now();
    for (const [k, v] of queuedExtrasByConv) {
      if (now - v.at > 30 * 60 * 1000) queuedExtrasByConv.delete(k);
    }
    queuedExtrasByConv.set(`${id}\0${finalText.trim()}`, { attachments, mentions, at: now });
  }
}
function randomUUID() { return globalThis.crypto.randomUUID(); }

// 极简 protobuf wire 读取，用来从 pendingAgentMessages 的 stepPayload 里解出用户排队消息的原文
function pbFields(buf) {
  const out = [];
  let i = 0;
  const varint = () => {
    let v = 0, s = 0;
    while (i < buf.length) { const b = buf[i++]; v |= (b & 0x7f) << s; if (!(b & 0x80)) break; s += 7; }
    return v >>> 0;
  };
  while (i < buf.length) {
    const tag = varint(), field = tag >>> 3, wire = tag & 7;
    if (wire === 0) varint();
    else if (wire === 1) i += 8;
    else if (wire === 5) i += 4;
    else if (wire === 2) { const n = varint(); out.push([field, buf.subarray(i, i + n)]); i += n; }
    else break;
  }
  return out;
}

function decodePendingText(m) {
  if (m.content) return String(m.content);
  if (!m.stepPayload) return '';
  try {
    const stepBuf = Buffer.from(m.stepPayload, 'base64');
    const uiBuf = pbFields(stepBuf).find(([f]) => f === 19)?.[1];
    if (!uiBuf) return '';
    const ui = pbFields(uiBuf);
    const items = ui.filter(([f]) => f === 3).map(([, b]) => pbFields(b).find(([f]) => f === 1)?.[1]?.toString('utf8') || '').join('');
    if (items.trim()) return items.trim();
    const resp = ui.find(([f]) => f === 2)?.[1]?.toString('utf8') || ui.find(([f]) => f === 1)?.[1]?.toString('utf8') || '';
    return resp.trim();
  } catch { return ''; }
}

/** 读取某个对话的首帧 StreamAgentStateUpdates（0..0 分页，十几毫秒拿到排队消息、后台任务、产物、文件变更）。 */
async function getAgentStateUpdate(id) {
  if (!ls) await rpc('GetAllCascadeTrajectories', {});
  const ac = new AbortController();
  const t = setTimeout(() => ac.abort(), 3000);
  try {
    const r = await fetch(ls.base + SVC + 'StreamAgentStateUpdates', {
      method: 'POST', signal: ac.signal,
      headers: { 'Content-Type': 'application/connect+json', 'Connect-Protocol-Version': '1', 'x-codeium-csrf-token': ls.token },
      body: envelope({
        conversationId: id,
        subscriberId: randomUUID(),
        initialStepsPageBounds: { startIndex: 0, endIndexExclusive: 0 },
        initialGeneratorMetadatasPageBounds: { startIndex: 0, endIndexExclusive: 0 },
        initialExecutorMetadatasPageBounds: { startIndex: 0, endIndexExclusive: 0 },
        initialBackgroundTasksPageBounds: { startIndex: 0, endIndexExclusive: 50 },
      }),
    });
    if (!r.ok || !r.body) return null;
    const reader = r.body.getReader();
    let buf = Buffer.alloc(0);
    while (true) {
      const { value, done } = await reader.read();
      if (done) break;
      buf = Buffer.concat([buf, Buffer.from(value)]);
      if (buf.length >= 5) {
        const len = buf.readUInt32BE(1);
        if (buf.length >= 5 + len) {
          const msg = JSON.parse(buf.subarray(5, 5 + len).toString('utf8') || '{}');
          try { ac.abort(); } catch {}
          return msg?.update || null;
        }
      }
    }
    return null;
  } catch { return null; }
  finally { clearTimeout(t); }
}

function extractBgTasks(u) {
  const out = [];
  for (const item of (u?.backgroundTasksUpdate?.backgroundTasks || [])) {
    const snap = item.taskSnapshot || {};
    const td = item.step?.taskDetails || {};
    const tid = snap.taskId || td.id || '';
    if (!tid) continue;
    const status = STATUS_MAP[short(item.step?.status, 'CORTEX_STEP_STATUS_')] || 'running';
    out.push({
      id: tid,
      title: snap.toolSummary || td.title || snap.toolName || tid.split('/').pop(),
      command: snap.description || td.description || '',
      running: status === 'running' || status === 'waiting',
      status,
      progress: td.progress || '',
      logPath: uriPath(snap.logUri || td.logUri || '').replace(/\\/g, '/'),
      startTime: snap.startTime || '',
    });
  }
  return out;
}

/** 读取某对话当前排队用户消息及运行中后台任务。 */
async function getAgentLiveState(id) {
  const u = await getAgentStateUpdate(id);
  const queued = (u?.pendingAgentMessagesUpdate?.pendingAgentMessages || [])
    .filter(m => !m.hideFromUser && (m.sender === 'user' || !m.sender))
    .map(m => ({
      id: m.id || '',
      text: decodePendingText(m),
      time: m.timestamp || '',
      immediate: m.deliveryStrategy === 'MESSAGE_DELIVERY_STRATEGY_NEXT_INVOCATION',
    }))
    // 语音通话交给主代理的内部消息（电脑上不显示）：不当成你排队的消息
    .filter(m => m.id && m.text && !/<voice_instructions>|<talker_agent_context>/.test(m.text));
  const bgTasks = extractBgTasks(u).filter(t => t.running);
  const planArtifacts = (u?.artifactSnapshotsUpdate?.artifactSnapshots || [])
    .filter(a => a?.artifactMetadata?.requestFeedback === true && a?.artifactMetadata?.userFacing !== false)
    .filter(a => a?.reviewState?.status !== 'ARTIFACT_REVIEW_STATUS_APPROVED')
    .map(a => {
      const uri = a.artifactAbsoluteUri || '';
      const p = uriPath(uri).replace(/\\/g, '/');
      return {
        uri,
        path: p,
        name: a.artifactName || p.split('/').pop() || 'Plan',
        summary: a.artifactMetadata?.summary || '',
        updated: a.lastEdited || '',
        requestFeedback: true,
      };
    })
    .filter(a => a.uri);
  return { queued, bgTasks, planArtifacts };
}

/** 读取某个对话当前排队等待发送的用户消息（Antigravity 2.0 存在 pendingAgentMessages 里）。 */
async function getPendingMessages(id) {
  return (await getAgentLiveState(id)).queued;
}

/** 读取与电脑 Antigravity 完全同步的概览、子代理、后台任务数据。 */
async function getOverview(id) {
  const [u, all] = await Promise.all([
    getAgentStateUpdate(id),
    rpc('GetAllCascadeTrajectories', {}).catch(() => ({ trajectorySummaries: {} })),
  ]);

  // 1) 产物 / 文件：合并 artifactSnapshotsUpdate 与 brain/<id> 目录
  const artMap = new Map();
  const dir = join(process.env.USERPROFILE || '', '.gemini', 'antigravity', 'brain', id);
  if (existsSync(dir)) {
    for (const ent of readdirSync(dir, { withFileTypes: true })) {
      if (!ent.isFile()) continue;
      const name = ent.name;
      if (name.startsWith('.') || name.endsWith('.metadata.json') || /\.resolved(\.\d+)?$/.test(name)) continue;
      const full = join(dir, name);
      try {
        const st = statSync(full);
        let summary = '';
        const meta = full + '.metadata.json';
        if (existsSync(meta)) {
          try { summary = String(JSON.parse(readFileSync(meta, 'utf8')).summary || ''); } catch {}
        }
        const p = full.replace(/\\/g, '/');
        artMap.set(p.toLowerCase(), { name, path: p, mime: mimeOf(name), size: st.size, updated: st.mtime.toISOString(), summary });
      } catch {}
    }
  }
  for (const a of (u?.artifactSnapshotsUpdate?.artifactSnapshots || [])) {
    const uri = a.artifactAbsoluteUri || '';
    const p = uriPath(uri).replace(/\\/g, '/');
    if (!p) continue;
    const key = p.toLowerCase();
    const reqFb = a.artifactMetadata?.requestFeedback === true && a.artifactMetadata?.userFacing !== false;
    const approved = a.reviewState?.status === 'ARTIFACT_REVIEW_STATUS_APPROVED';
    const metaSummary = a.artifactMetadata?.summary || '';
    const existing = artMap.get(key);
    if (existing) {
      existing.uri = uri;
      existing.requestFeedback = reqFb && !approved;
      if (!existing.summary && metaSummary) existing.summary = metaSummary;
      continue;
    }
    let size = 0;
    try { if (existsSync(p)) size = statSync(p).size; } catch {}
    const name = p.split('/').pop() || a.artifactName || 'file';
    artMap.set(key, { name, path: p, uri, mime: mimeOf(name), size, updated: a.lastEdited || '', summary: metaSummary, requestFeedback: reqFb && !approved });
  }
  const artifacts = [...artMap.values()].sort((a, b) => (b.updated || '').localeCompare(a.updated || ''));

  // 2) accumulatedSections: file_diffs / background_tasks / skill_used
  const secs = u?.accumulatedSectionsUpdate?.accumulatedSections || [];
  const secOf = k => secs.find(s => s.key === k)?.items || [];

  const fileDiffs = secOf('file_diffs').map(it => {
    const fd = it.renderInfo?.fileDiff || {};
    const p = uriPath(fd.uri || it.id || '').replace(/\\/g, '/');
    const name = p.split('/').pop() || p;
    const slash = p.lastIndexOf('/');
    return {
      path: p, name, dir: slash > 0 ? p.slice(0, slash) : '',
      isArtifact: !!fd.isArtifactFile,
      updated: fd.lastModifiedAt || '',
    };
  }).filter(x => x.path).reverse();

  const skillsUsed = secOf('skill_used').map(it => ({
    name: it.renderInfo?.label || it.id || '',
    path: uriPath(it.renderInfo?.fileUri || '').replace(/\\/g, '/'),
  })).filter(x => x.name);

  // 3) 后台任务：运行中的（backgroundTasksUpdate）置顶 + 全部历史（accumulatedSections[background_tasks]）
  const bgMap = new Map();
  for (const t of extractBgTasks(u)) bgMap.set(t.id, t);
  for (const item of secOf('background_tasks')) {
    const tid = item.id || '';
    if (!tid || bgMap.has(tid)) continue;
    const tv = item.renderInfo?.taskView || {};
    bgMap.set(tid, {
      id: tid,
      title: item.renderInfo?.label || tid.split('/').pop(),
      command: tv.header || '',
      running: false,
      status: 'done',
      progress: '',
      logPath: uriPath(tv.logUri || '').replace(/\\/g, '/'),
      startTime: '',
    });
  }
  const backgroundTasks = [...bgMap.values()];

  // 4) 子代理：GetAllCascadeTrajectories 里挂在本对话下的子轨迹
  const subagents = Object.entries(all.trajectorySummaries || {})
    .filter(([sid, s]) => sid !== id && (s.trajectoryMetadata?.parentConversationId === id || s.trajectoryMetadata?.rootConversationId === id))
    .map(([sid, s]) => ({
      id: sid,
      role: s.trajectoryMetadata?.subagentSpec?.role || s.summary || s.trajectoryMetadata?.subagentSpec?.typeName || '子代理',
      typeName: s.trajectoryMetadata?.subagentSpec?.typeName || s.trajectoryMetadata?.agentScript?.name || '',
      status: STATUS_MAP[short(s.status, 'CASCADE_RUN_STATUS_')] || 'idle',
      steps: s.stepCount || 0,
      killed: !!s.killed,
      created: s.createdTime || '',
      updated: s.lastModifiedTime || s.createdTime || '',
    }))
    .sort((a, b) => b.updated.localeCompare(a.updated));

  const cw = u?.contextWindowUsage || null;
  const contextUsage = cw ? { used: cw.estimatedTokensUsed || 0, max: cw.maxContextTokens || 0 } : null;

  return { artifacts, fileDiffs, skillsUsed, subagents, backgroundTasks, contextUsage };
}

/** 读取电脑上 Antigravity 内置浏览器的标签页状态（app_storage.json 的 aux-pane-v2-session）。 */
async function getPcBrowserTabs(cid) {
  const file = join(process.env.APPDATA || '', 'Antigravity', 'app_storage.json');
  let storage = {};
  try { storage = JSON.parse(readFileSync(file, 'utf8')); } catch {}
  let session = {};
  try { session = JSON.parse(storage['aux-pane-v2-session'] || '{}'); } catch {}
  const panes = session.conversationPanes || {};

  // 附带会话标题方便识别其他对话里的标签页
  const titles = new Map();
  try {
    const all = await rpc('GetAllCascadeTrajectories', {});
    for (const [id, s] of Object.entries(all.trajectorySummaries || {})) {
      titles.set(id, s.annotations?.title || s.summary || '未命名对话');
    }
  } catch {}

  const parseTabs = (convId, pane) => {
    const out = [];
    for (const t of (pane?.tabs || [])) {
      const cv = t?.content?.customView;
      if (cv?.customPaneKey !== 'browser') continue;
      let inp = {};
      try { inp = JSON.parse(cv.serializedInputs || '{}'); } catch {}
      const url = String(inp.entryUrl || inp.initialUrl || '').trim();
      out.push({
        id: String(t.id || inp.tabId || ''),
        url,
        title: String(inp.pageTitle || url || '新标签页'),
        favicon: String(inp.faviconDataUrl || ''),
        cid: convId,
        convTitle: titles.get(convId) || '',
      });
    }
    return out;
  };

  const curPane = cid ? panes[cid] : null;
  const tabs = curPane ? parseTabs(cid, curPane) : [];
  const activeTabId = String(curPane?.activeTabId || tabs[0]?.id || '');
  const otherTabs = [];
  for (const [otherId, pane] of Object.entries(panes)) {
    if (otherId === cid) continue;
    otherTabs.push(...parseTabs(otherId, pane));
  }
  const auxPaneWidth = Math.min(85, Math.max(35, Number(storage.auxPaneWidth) || 60));
  return { activeTabId, tabs, otherTabs, auxPaneWidth };
}

/** 关闭电脑上 Antigravity 内置浏览器的指定标签页，并同步写回 app_storage.json。 */
async function closePcBrowserTab(targetCid, tabId, curCid) {
  const file = join(process.env.APPDATA || '', 'Antigravity', 'app_storage.json');
  let storage = {};
  try { storage = JSON.parse(readFileSync(file, 'utf8')); } catch {}
  let session = {};
  try { session = JSON.parse(storage['aux-pane-v2-session'] || '{}'); } catch {}
  const panes = session.conversationPanes || {};

  const matchTab = (t) => {
    let inp = {};
    try { inp = JSON.parse(t?.content?.customView?.serializedInputs || '{}'); } catch {}
    return String(t?.id || inp.tabId || '') === tabId;
  };

  let removed = false;
  const candidateIds = targetCid && panes[targetCid] ? [targetCid] : Object.keys(panes);
  for (const k of candidateIds) {
    const pane = panes[k];
    if (!pane || !Array.isArray(pane.tabs)) continue;
    const idx = pane.tabs.findIndex(matchTab);
    if (idx >= 0) {
      pane.tabs.splice(idx, 1);
      if (pane.activeTabId === tabId) {
        const next = pane.tabs[Math.min(idx, pane.tabs.length - 1)];
        pane.activeTabId = next ? String(next.id || '') : null;
      }
      removed = true;
      break;
    }
  }

  if (removed) {
    storage['aux-pane-v2-session'] = JSON.stringify(session);
    writeFileSync(file, JSON.stringify(storage, null, 2), 'utf8');
  }
  return { ok: true, removed, ...(await getPcBrowserTabs(curCid || targetCid || '')) };
}

/** 截一张电脑屏幕（视频流连不上时的备用方式）。 */
const WINCAP_EXE = join(ROOT, 'wincap.exe');
let screenInflight = null;
function captureAntigravityScreen() {
  if (screenInflight) return screenInflight;
  const p = new Promise(resolve => {
    if (!existsSync(WINCAP_EXE)) return resolve({ ok: false, reason: 'NO_WINCAP' });
    execFile(WINCAP_EXE, ['screen', '80', '1600'], { encoding: 'buffer', maxBuffer: 8 << 20, windowsHide: true, timeout: 4000 }, (err, stdout, stderr) => {
      if (err || !stdout || stdout.length < 100) {
        const reason = (stderr ? stderr.toString('utf8').trim() : '') || (err?.message || 'CAPTURE_FAILED');
        return resolve({ ok: false, reason });
      }
      resolve({ ok: true, data: stdout });
    });
  }).finally(() => { screenInflight = null; });
  screenInflight = p;
  return p;
}

/** 常驻 wincap.exe daemon，把手机鼠标/拖拽/滚轮/键盘/读取编辑输入框以 <2ms 延迟发往电脑。 */
const lastVoiceConv = new Map(); // 设备 → 最近一次语音通话的对话 ID
const streamFlows = new Map(); // 画面流 sid → 流控状态
let inputProc = null;
let inputBuf = '';
let inputQueue = [];

function ensureInputDaemon() {
  if (inputProc && !inputProc.killed && inputProc.exitCode === null) return inputProc;
  if (!existsSync(WINCAP_EXE)) throw new Error('找不到控制组件');
  const p = spawn(WINCAP_EXE, ['daemon'], { windowsHide: true, stdio: ['pipe', 'pipe', 'pipe'] });
  p.stderr.resume(); // 报错输出不用，但必须读掉，否则管道塞满后控制组件会卡住
  p.stdin.on('error', () => {});
  inputBuf = '';
  p.stdout.setEncoding('utf8');
  p.stdout.on('data', chunk => {
    inputBuf += chunk;
    let idx;
    while ((idx = inputBuf.indexOf('\n')) >= 0) {
      const line = inputBuf.slice(0, idx).replace(/\r$/, '');
      inputBuf = inputBuf.slice(idx + 1);
      const job = inputQueue.shift();
      if (!job) continue;
      if (line.startsWith('ERR ')) job.reject(new Error(line.slice(4) || '操作失败'));
      else job.resolve(line);
    }
  });
  const failAll = err => {
    if (inputProc === p) inputProc = null;
    while (inputQueue.length) inputQueue.shift().reject(err);
  };
  p.on('exit', () => failAll(new Error('控制进程已重启')));
  p.on('error', e => failAll(e));
  inputProc = p;
  return p;
}

let mouseHoldTimer = null;
let lastMousePos = { nx: 0.5, ny: 0.5 };
let touchHoldTimer = null;
let lastTouchPos = { nx: 0.5, ny: 0.5 };

function updateHoldWatchdog(action, nx, ny) {
  if (action === 'mousedown' || (action === 'move' && mouseHoldTimer)) {
    lastMousePos = { nx, ny };
    if (mouseHoldTimer) clearTimeout(mouseHoldTimer);
    mouseHoldTimer = setTimeout(() => {
      mouseHoldTimer = null;
      sendAntigravityInput({ action: 'mouseup', nx: lastMousePos.nx, ny: lastMousePos.ny }).catch(() => {});
    }, 15000);
  } else if (action === 'mouseup') {
    if (mouseHoldTimer) { clearTimeout(mouseHoldTimer); mouseHoldTimer = null; }
  }
  if (action === 'touchdown' || (action === 'touchmove' && touchHoldTimer)) {
    lastTouchPos = { nx, ny };
    if (touchHoldTimer) clearTimeout(touchHoldTimer);
    touchHoldTimer = setTimeout(() => {
      touchHoldTimer = null;
      sendAntigravityInput({ action: 'touchcancel', nx: lastTouchPos.nx, ny: lastTouchPos.ny }).catch(() => {});
    }, 15000);
  } else if (action === 'touchup' || action === 'touchcancel') {
    if (touchHoldTimer) { clearTimeout(touchHoldTimer); touchHoldTimer = null; }
  }
}

function sendAntigravityInput({ action, nx = 0.5, ny = 0.5, delta = 0, text = '', key = '' }) {
  const allowed = new Set(['move', 'mousedown', 'mouseup', 'click', 'dblclick', 'rightclick', 'wheel', 'text', 'key', 'readfield', 'replacefield', 'cursor', 'touchdown', 'touchmove', 'touchup', 'touchcancel']);
  if (!allowed.has(action)) return Promise.reject(new Error('不支持的操作'));
  const target = 'screen'; // 画面始终是整个电脑屏幕
  const extra = action === 'wheel' ? String(Math.round(Number(delta) || -240))
    : (action === 'text' || action === 'replacefield' || action === 'cursor') ? String(text ?? '')
    : action === 'key' ? String(key || '') : '';
  const b64 = extra ? Buffer.from(extra, 'utf8').toString('base64') : '';
  return new Promise((resolve, reject) => {
    let p;
    try { p = ensureInputDaemon(); } catch (e) { return reject(e); }
    const posX = Number(nx) || 0;
    const posY = Number(ny) || 0;
    updateHoldWatchdog(action, posX, posY);
    // 超时：控制进程多半卡住了，结束它（下次操作自动重开），免得后面每次操作的应答都错位
    const timer = setTimeout(() => { reject(new Error('操控超时')); try { p.kill(); } catch {} }, 5000);
    inputQueue.push({
      resolve: line => {
        clearTimeout(timer);
        if (action === 'readfield' && line.startsWith('OK ')) {
          const decoded = Buffer.from(line.slice(3).trim(), 'base64').toString('utf8');
          resolve({ ok: true, text: decoded });
        } else if (action === 'cursor' && line.startsWith('SAME ')) {
          resolve({ ok: true, same: true, id: line.slice(5).trim() });
        } else if (action === 'cursor' && line.startsWith('CURSOR ')) {
          const [, id, xHot, yHot, w, h, png] = line.split(' ');
          resolve({ ok: true, same: false, id, xHot: +xHot || 0, yHot: +yHot || 0, w: +w || 32, h: +h || 32, png: png || '' });
        } else {
          resolve({ ok: true });
        }
      },
      reject: err => { clearTimeout(timer); reject(err); },
    });
    p.stdin.write(`${action}\t${target}\t${posX}\t${posY}\t${b64}\n`);
  });
}

/** 读取某个对话里 Gemini 的浏览器操作轨迹与截图（browser_subagent / open_browser_url / search_web 等）。 */
async function getBrowserActivity(cid) {
  const actions = [];
  const screenshots = [];
  let running = false;
  if (!cid) return { running, actions, screenshots };

  const [{ steps }, all] = await Promise.all([
    getSteps(cid, 0).catch(() => ({ steps: [] })),
    rpc('GetAllCascadeTrajectories', {}).catch(() => ({ trajectorySummaries: {} })),
  ]);

  const BROWSER_TYPES = new Set(['browser_subagent', 'open_browser_url', 'read_url_content', 'search_web']);
  for (const st of steps) {
    if (!BROWSER_TYPES.has(st.type)) continue;
    if (st.status === 'running' || st.status === 'waiting') running = true;
    actions.push({ title: st.title, text: st.text, sub: st.sub, status: st.status, time: st.time, source: 'main' });
    for (const a of (st.attachments || [])) {
      if (a.mime?.startsWith('image/') || /\.(png|jpe?g|webp|gif)$/i.test(a.name || '')) {
        screenshots.push({ name: a.name, path: a.path, mime: a.mime, ref: a.ref || '', cid });
      }
    }
  }

  // 同时抓取挂载在本对话下的 browser 子代理轨迹与截图
  const browserSubs = Object.entries(all.trajectorySummaries || {}).filter(([sid, s]) => {
    if (sid === cid) return false;
    const m = s.trajectoryMetadata || {};
    if (m.parentConversationId !== cid && m.rootConversationId !== cid) return false;
    const tn = String(m.subagentSpec?.typeName || m.agentScript?.name || '').toLowerCase();
    return tn.includes('browser') || /browser/i.test(String(m.subagentSpec?.role || ''));
  });
  for (const [sid, s] of browserSubs) {
    if (short(s.status, 'CASCADE_RUN_STATUS_') === 'running') running = true;
    const subSteps = (await getSteps(sid, 0).catch(() => ({ steps: [] }))).steps;
    for (const st of subSteps) {
      if (st.kind === 'hidden') continue;
      actions.push({
        title: st.kind === 'assistant' ? '浏览器子代理' : st.title,
        text: st.text, sub: st.sub, status: st.status, time: st.time, source: 'subagent',
      });
      for (const a of (st.attachments || [])) {
        if (a.mime?.startsWith('image/') || /\.(png|jpe?g|webp|gif)$/i.test(a.name || '')) {
          screenshots.push({ name: a.name, path: a.path, mime: a.mime, ref: a.ref || '', cid: sid });
        }
      }
    }
  }
  return { running, actions: actions.slice(-30).reverse(), screenshots: screenshots.slice(-12).reverse() };
}

/** 新建对话：StartCascade 建空对话，再发第一条消息（这样才能带附件、指定模型）。 */
async function newConversation(text, model, attachments, preset, projectId, mentions, orchestratorModel = '', orchestratorExecutorModel = '') {
  const start = { source: 'CORTEX_TRAJECTORY_SOURCE_CASCADE_CLIENT', trajectoryType: 'CORTEX_TRAJECTORY_TYPE_CASCADE' };
  if (projectId) start.projectEnvConfig = { projectId, defaultProjectEnvironment: {} };
  const r = await rpc('StartCascade', start);
  const cid = r.cascadeId;
  if (!cid) throw new Error('新建对话失败');
  if (preset) await annotate(cid, { permissionPreset: preset }).catch(e => log('设置权限预设失败', e.message));
  if (projectId) await setConversationProject(cid, projectId).catch(e => log('加入项目失败', e.message));
  const finalText = appendPathAttachments(text, attachments);
  const body = { cascadeId: cid, items: [...await mentionItems(mentions), { text: finalText }], clientMessageId: randomUUID() };
  if (model) {
    const pair = await resolveOrchestratorPair(model, orchestratorModel, orchestratorExecutorModel);
    const pc = { planModel: pair ? pair.planModel : model };
    if (pair?.executionModel) pc.planExecuteConfig = { executionModel: pair.executionModel };
    body.cascadeConfig = { plannerConfig: pc };
  }
  const media = toMedia(attachments);
  if (media.length) body.media = media;
  await rpc('SendUserCascadeMessage', body, 30000);
  return cid;
}

async function cancel(id, killBackgroundTasks = false) {
  await rpc('CancelCascadeInvocation', killBackgroundTasks ? { cascadeId: id, killBackgroundTasks: true } : { cascadeId: id });
}

async function forceStopTree(id) {
  return await rpc('ForceStopCascadeTree', { conversationId: id });
}

async function proceedPlanArtifact(id, artifactUri) {
  const body = {
    cascadeId: id,
    items: [],
    media: [],
    artifactComments: [{
      artifactUri,
      fullFile: {},
      approvalStatus: 'ARTIFACT_APPROVAL_STATUS_APPROVED',
      comment: '',
    }],
  };
  const lastCfg = lastUserConfigByConv.get(id);
  if (lastCfg) body.cascadeConfig = lastCfg;
  await rpc('SendUserCascadeMessage', body, 30000);
}

// 回应 agent 等你确认的操作
async function respond(id, b) {
  const accept = !!b.accept;
  const interaction = { trajectoryId: b.trajectoryId || id, stepIndex: b.stepIndex };
  const scope = b.scope || 'PERMISSION_SCOPE_ONCE';
  switch (b.kind) {
    case 'runCommand':
      interaction.runCommand = {
        confirm: accept,
        proposedCommandLine: b.command || '',
        submittedCommandLine: b.command || '',
        ...(b.sandboxOverride ? { sandboxOverride: true } : {}),
      };
      break;
    case 'permission':
      if (accept) {
        const perm = { allow: true, scope };
        if (b.grant && ['PERMISSION_SCOPE_GLOBAL', 'PERMISSION_SCOPE_WORKSPACE', 'PERMISSION_SCOPE_PROJECT'].includes(scope)) {
          perm.persistGrants = { allow: [b.grant] };
        }
        if (b.sandboxOverride) perm.sandboxOverride = true;
        interaction.permission = perm;
      } else {
        interaction.permission = { allow: false, userDenyInstruction: b.text || '' };
      }
      break;
    case 'filePermission':
      interaction.filePermission = { allow: accept, scope, absolutePathUri: b.path || '' };
      break;
    case 'askQuestion':
      interaction.askQuestion = accept
        ? { responses: (b.answers || []).map(a => ({ question: a.question || '', selectedOptionIds: a.optionIds || [], writeInResponse: a.text || '' })) }
        : { cancelled: true };
      break;
    case 'elicitation':
      interaction.elicitation = { action: accept ? 'accept' : 'decline', contentJson: b.text || '' };
      break;
    default:
      interaction[b.kind || 'approvalInteraction'] = { confirm: accept };
  }
  await rpc('HandleCascadeUserInteraction', { cascadeId: id, interaction });
}

// ---------------- Antigravity 自带的中文翻译表 ----------------
// app.asar 里有 ["English","中文"] 这样的词条，导出来给手机用：有官方译名的字符串直接用官方中文。
let i18nCache = null;
function i18nTable() {
  if (i18nCache) return i18nCache;
  const map = {};
  try {
    // 优先按正在运行的 language_server 找（…\resources\bin\language_server.exe → …\resources\app.asar），
    // 这样装在别的位置（比如 Program Files）也能找到
    const asar = [ls?.exe && join(dirname(dirname(ls.exe)), 'app.asar'),
      join(process.env.LOCALAPPDATA || '', 'Programs', 'antigravity', 'resources', 'app.asar'),
      join(process.env.ProgramFiles || 'C:\Program Files', 'Antigravity', 'resources', 'app.asar')].find(f => f && existsSync(f));
    if (!asar) throw new Error('app.asar not found');
    const text = readFileSync(asar).toString('utf8');
    const re = /\["((?:[^"\\]|\\.){1,400})","((?:[^"\\]|\\.){1,400})"\]/g;
    let m;
    while ((m = re.exec(text))) {
      const zh = m[2];
      if (!/[一-鿿]/.test(zh) || /[一-鿿]/.test(m[1])) continue;
      try { map[JSON.parse(`"${m[1]}"`)] = JSON.parse(`"${zh}"`); } catch {}
    }
  } catch (e) { log('读取 Antigravity 翻译表失败', e.message); }
  // 2.35 起界面不再打包在 app.asar 里，读不到词条；读到过就存一份，读不到时用上次存的
  const saved = join(DATA, 'i18n-zh.json');
  if (Object.keys(map).length) { i18nCache = map; try { writeFileSync(saved, JSON.stringify(map)); } catch {} }
  else { try { Object.assign(map, JSON.parse(readFileSync(saved, 'utf8'))); if (Object.keys(map).length) i18nCache = map; } catch {} }
  log(`Antigravity 中文词条 ${Object.keys(map).length} 条`);
  return map;
}

// ---------------- 谷歌翻译（走电脑网络 + 系统代理） ----------------
const trCache = new Map();
const trInflight = new Map();
// 插件简介、技能说明这类基本不变的译文存到硬盘，电脑重启后也不用再翻（思考过程这类一次性的不存）
const TR_FILE = join(DATA, 'translations.json');
let trDisk = {};
try { trDisk = JSON.parse(readFileSync(TR_FILE, 'utf8')) || {}; } catch {}
let trSaveTimer = null;
function trRemember(key, val) {
  trDisk[key] = val;
  clearTimeout(trSaveTimer);
  trSaveTimer = setTimeout(() => {
    const keys = Object.keys(trDisk);
    if (keys.length > 20000) for (const k of keys.slice(0, keys.length - 20000)) delete trDisk[k];
    try { writeFileSync(TR_FILE, JSON.stringify(trDisk)); } catch (e) { log('保存译文失败', e.message); }
  }, 3000);
}
const CHROME_UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/134.0.0.0 Safari/537.36';
let trActive = 0;
const trQueue = [];
function withTrSlot(fn) {
  return new Promise((resolve, reject) => {
    const run = () => {
      trActive++;
      Promise.resolve().then(fn).then(
        v => { trActive--; trQueue.shift()?.(); resolve(v); },
        e => { trActive--; trQueue.shift()?.(); reject(e); },
      );
    };
    if (trActive < 3) run(); else trQueue.push(run);
  });
}

/** 通过电脑网络（自动走 Windows 系统代理）发起 HTTP/HTTPS 请求，支持重定向。 */
async function pcFetch(urlStr, { method = 'GET', headers = {}, body = null, timeoutMs = 20000, redirects = 5 } = {}) {
  const u = new URL(urlStr);
  const up = isLocalHost(u.hostname) ? null : await getUpstreamProxy();
  if (!up) {
    const r = await fetch(urlStr, { method, headers: { 'User-Agent': CHROME_UA, ...headers }, body, signal: AbortSignal.timeout(timeoutMs) });
    return { ok: r.ok, status: r.status, contentType: r.headers.get('content-type') || '', data: Buffer.from(await r.arrayBuffer()) };
  }
  const bodyBuf = body == null ? null : Buffer.isBuffer(body) ? body : Buffer.from(String(body), 'utf8');
  const reqHeaders = { 'User-Agent': CHROME_UA, ...headers };
  if (bodyBuf && !reqHeaders['Content-Length'] && !reqHeaders['content-length']) reqHeaders['Content-Length'] = String(bodyBuf.length);

  return new Promise((resolve, reject) => {
    let settled = false;
    const done = (err, val) => { if (!settled) { settled = true; clearTimeout(timer); err ? reject(err) : resolve(val); } };
    const timer = setTimeout(() => done(new Error('请求超时')), timeoutMs);

    const handleRes = res => {
      const loc = res.headers.location;
      if (loc && res.statusCode >= 300 && res.statusCode < 400 && redirects > 0) {
        res.resume();
        const next = new URL(loc, u).toString();
        pcFetch(next, { method: 'GET', headers, timeoutMs, redirects: redirects - 1 }).then(v => done(null, v), e => done(e));
        return;
      }
      const chunks = [];
      res.on('data', d => chunks.push(d));
      res.on('end', () => {
        const status = res.statusCode || 0;
        done(null, { ok: status >= 200 && status < 300, status, contentType: String(res.headers['content-type'] || ''), data: Buffer.concat(chunks) });
      });
      res.on('error', e => done(e));
    };

    if (u.protocol === 'http:') {
      const req = http.request({ host: up.host, port: up.port, method, path: urlStr, headers: { ...reqHeaders, Host: u.host } }, handleRes);
      req.on('error', e => done(e));
      if (bodyBuf) req.write(bodyBuf);
      req.end();
      return;
    }

    // HTTPS：通过系统代理建立 CONNECT 隧道再走 TLS
    const port = Number(u.port) || 443;
    const sock = net.connect(up.port, up.host, () => {
      sock.write(`CONNECT ${u.hostname}:${port} HTTP/1.1\r\nHost: ${u.hostname}:${port}\r\n\r\n`);
    });
    sock.on('error', e => done(e));
    let head = Buffer.alloc(0);
    const onData = chunk => {
      head = Buffer.concat([head, chunk]);
      const end = head.indexOf('\r\n\r\n');
      if (end < 0) return;
      sock.off('data', onData);
      const line = head.subarray(0, end).toString('latin1').split('\r\n')[0] || '';
      if (!/ 200\b/.test(line)) { sock.destroy(); return done(new Error('代理隧道失败: ' + line)); }
      const tlsSock = tls.connect({ socket: sock, servername: u.hostname });
      tlsSock.on('error', e => done(e));
      const req = https.request({
        host: u.hostname, port, method, path: u.pathname + u.search,
        headers: { ...reqHeaders, Host: u.host, Connection: 'close' },
        createConnection: () => tlsSock,
      }, handleRes);
      req.on('error', e => done(e));
      if (bodyBuf) req.write(bodyBuf);
      req.end();
    };
    sock.on('data', onData);
  });
}

let trMainBlockedUntil = 0; // 主接口被限流（429）后先别再试，直接用备用接口
async function translateOne(q, to) {
  return withTrSlot(async () => {
    const form = new URLSearchParams({ q }).toString();
    if (Date.now() >= trMainBlockedUntil) {
      const r = await pcFetch(`https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=${encodeURIComponent(to)}&dt=t`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
        body: form,
        timeoutMs: 20000,
      });
      if (r.ok) {
        const j = JSON.parse(r.data.toString('utf8'));
        return (j[0] || []).map(x => x?.[0] || '').join('');
      }
      if (r.status === 429) trMainBlockedUntil = Date.now() + 10 * 60 * 1000;
    }
    // 主接口限流时自动切换备用谷歌翻译接口
    const r2 = await pcFetch(`https://clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=auto&tl=${encodeURIComponent(to)}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
      body: form,
      timeoutMs: 20000,
    });
    if (!r2.ok) throw new Error(`谷歌翻译返回 HTTP ${r2.status}`);
    const j2 = JSON.parse(r2.data.toString('utf8'));
    if (Array.isArray(j2)) return Array.isArray(j2[0]) ? String(j2[0][0] || '') : String(j2[0] || '');
    return String(j2?.sentences?.map?.(x => x?.trans || '').join('') || '');
  });
}

/** 网页翻译：很多小段文字按行拼成大段一起翻（一次请求顶几十句），行数对不上时再逐句翻。 */
async function translateJoined(texts, to) {
  const out = {};
  const chunks = [];
  let cur = [], len = 0;
  for (const s of texts) {
    const one = s.replace(/\s*\n\s*/g, ' ');
    if (cur.length && len + one.length > 3500) { chunks.push(cur); cur = []; len = 0; }
    cur.push([s, one]); len += one.length + 1;
  }
  if (cur.length) chunks.push(cur);
  await Promise.all(chunks.map(async ch => {
    let parts = null;
    try { parts = (await translateOne(ch.map(x => x[1]).join('\n'), to)).split('\n'); } catch {}
    if (parts && parts.length === ch.length) ch.forEach((x, i) => { out[x[0]] = parts[i].trim(); });
    else for (const x of ch) { try { out[x[0]] = await translate(x[1], to); } catch {} }
  }));
  return out;
}

async function translate(text, to = 'zh-CN', keep = false) {
  const key = to + '\n' + text;
  if (trDisk[key] !== undefined) return trDisk[key];
  if (trCache.has(key)) { if (keep) trRemember(key, trCache.get(key)); return trCache.get(key); }
  if (trInflight.has(key)) return trInflight.get(key);
  const p = (async () => {
    // 太长就按段落切开分批翻
    const parts = [];
    let cur = '';
    for (const para of text.split('\n')) {
      if (cur && cur.length + para.length > 4000) { parts.push(cur); cur = ''; }
      cur = cur ? cur + '\n' + para : para;
    }
    if (cur) parts.push(cur);
    const out = [];
    for (const part of parts) out.push(await translateOne(part, to));
    const res = out.join('\n');
    if (trCache.size > 2000) trCache.clear();
    trCache.set(key, res);
    if (keep && res) trRemember(key, res);
    return res;
  })().finally(() => trInflight.delete(key));
  trInflight.set(key, p);
  return p;
}

// ---------------- 语音转写（用 Antigravity 自己的识别） ----------------
// 手机录 16kHz 单声道 PCM，分段 POST 过来；这里转给 language_server 的流式转写，结果通过 SSE 推回手机。
const stt = new Map(); // sid -> { finals: [], partial, done, waiters: [] }

function envelope(obj) {
  const body = Buffer.from(JSON.stringify(obj));
  const head = Buffer.alloc(5);
  head.writeUInt32BE(body.length, 1);
  return Buffer.concat([head, body]);
}

function sttError(e) {
  const m = String(e.message || e.code || '');
  const wait = m.match(/reset after ([\dhms.]+)/i)?.[1]?.replace(/\.+$/, '');
  if (/exhausted|quota/i.test(m)) return `语音识别额度暂时用完了${wait ? '，' + wait.replace('h', ' 小时 ').replace('m', ' 分 ').replace(/([\d.]+)s/, (_, x) => Math.ceil(+x) + ' 秒') + '后恢复' : '，稍后再试'}`;
  return '语音识别出错：' + m.slice(0, 200);
}

function sttText(s) { return [...s.finals, s.partial].filter(Boolean).join(' ').trim(); }
/** 已经确认（不会再变）的那部分文字。 */
function sttStable(s) { return s.finals.filter(Boolean).join(' ').trim(); }

async function sttStart(lang) {
  if (!ls) await rpc('GetAllCascadeTrajectories', {});
  const r = await fetch(ls.base + SVC + 'StreamAudioTranscription', {
    method: 'POST',
    headers: { 'Content-Type': 'application/connect+json', 'Connect-Protocol-Version': '1', 'x-codeium-csrf-token': ls.token },
    body: envelope({ mimeType: 'audio/l16;rate=16000', languageCodes: lang?.length ? lang : ['zh-CN', 'en-US'] }),
  });
  if (!r.ok) throw new Error(`语音识别启动失败 HTTP ${r.status}`);
  const reader = r.body.getReader();
  let buf = Buffer.alloc(0);
  let sid = null;
  let resolveReady, rejectReady;
  const ready = new Promise((res, rej) => { resolveReady = res; rejectReady = rej; setTimeout(() => rej(new Error('语音识别没有响应')), 8000); });
  (async () => {
    try {
      for (;;) {
        const { value, done } = await reader.read();
        if (done) break;
        buf = Buffer.concat([buf, Buffer.from(value)]);
        while (buf.length >= 5) {
          const flags = buf[0], len = buf.readUInt32BE(1);
          if (buf.length < 5 + len) break;
          const msg = JSON.parse(buf.subarray(5, 5 + len).toString('utf8') || '{}');
          buf = buf.subarray(5 + len);
          if (flags & 2) {
            // 流结束；还没开始就结束说明出错了（比如额度暂时用完），把原因告诉手机
            if (!sid && msg.error) rejectReady(new Error(sttError(msg.error)));
            continue;
          }
          if (msg.ready) {
            sid = msg.ready.sessionId;
            stt.set(sid, { finals: [], partial: '', done: false, waiters: [] });
            resolveReady(sid);
          } else if (msg.transcription && sid) {
            const s = stt.get(sid);
            if (msg.transcription.isFinal) { s.finals.push(msg.transcription.text || ''); s.partial = ''; }
            else s.partial = msg.transcription.text || '';
            push({ type: 'stt', sid, text: sttText(s), stable: sttStable(s), final: false });
          } else if (msg.complete && sid) {
            break;
          }
        }
      }
    } catch (e) { log('语音识别出错', e.message); }
    const s = sid && stt.get(sid);
    if (s) {
      s.done = true;
      push({ type: 'stt', sid, text: sttText(s), stable: sttStable(s), final: true });
      s.waiters.forEach(w => w());
      setTimeout(() => stt.delete(sid), 60000);
    }
  })();
  return ready;
}

async function sttChunk(sid, seq, data) {
  await rpc('SendAudioChunk', { sessionId: sid, data: data.toString('base64'), sequenceNumber: seq });
}

async function sttEnd(sid, last) {
  const s = stt.get(sid);
  await rpc('EndAudioSession', { sessionId: sid, ...(last >= 0 ? { lastSequenceNumber: last } : {}) });
  if (s && !s.done) await new Promise(res => { s.waiters.push(res); setTimeout(res, 3000); });
  return s ? sttText(s) : '';
}

function readRaw(req, max = 1 << 20) {
  return new Promise((res, rej) => {
    const chunks = []; let n = 0;
    req.on('data', d => { n += d.length; if (n > max) { rej(new Error('too large')); req.destroy(); } else chunks.push(d); });
    req.on('end', () => res(Buffer.concat(chunks)));
    req.on('error', rej);
  });
}

// ---------------- 和电脑上的 Antigravity 同步：当前选的模型、权限设置、已装插件 ----------------
// JetboxSubscribeToState 第一帧就是完整状态，之后每次变化再推一帧。写回用 JetboxWriteState（整份写回，先读后改）。
let jetbox = null; // 最近一次的完整状态 { appState, userConfig }
let jetboxWatching = false;
let serverConfigInfo = { fetchedAt: 0, sandboxAvailable: false };

async function refreshServerConfig(force = false) {
  if (!force && serverConfigInfo.fetchedAt && Date.now() - serverConfigInfo.fetchedAt < 30000) return serverConfigInfo;
  try {
    const r = await rpc('GetServerConfiguration', {});
    serverConfigInfo = { fetchedAt: Date.now(), sandboxAvailable: Boolean(r?.config?.sandboxAvailable) };
  } catch {}
  return serverConfigInfo;
}

const APP_STORAGE = join(process.env.APPDATA || '', 'Antigravity', 'app_storage.json');
function readPinnedPrefs() {
  try {
    const d = JSON.parse(readFileSync(APP_STORAGE, 'utf8'));
    let order = [];
    try { const v = JSON.parse(d.pinned_conversations_order || '[]'); if (Array.isArray(v)) order = v.map(String); } catch {}
    const s = String(d.pinned_conversations_sort || 'custom');
    const sort = s === 'last_updated' || s === 'last-updated' ? 'last_updated' : s === 'last_user_prompt' ? 'last_user_prompt' : 'custom';
    return { pinnedOrder: order, pinnedSort: sort };
  } catch { return { pinnedOrder: [], pinnedSort: 'custom' }; }
}
/** 写回电脑端（读完整个文件只改这两项再写回；电脑端每次写也是先读文件再改，不会冲掉别的设置） */
function writePinnedPrefs(b) {
  const d = JSON.parse(readFileSync(APP_STORAGE, 'utf8'));
  if (Array.isArray(b.order)) d.pinned_conversations_order = JSON.stringify(b.order.map(String));
  if (['last_updated', 'last_user_prompt', 'custom'].includes(b.sort)) d.pinned_conversations_sort = b.sort;
  const tmp = APP_STORAGE + '.agr.tmp';
  writeFileSync(tmp, JSON.stringify(d, null, 2));
  renameSync(tmp, APP_STORAGE);
}
// 电脑上调整了置顶顺序/排序：推给手机
let pinnedSig = JSON.stringify(readPinnedPrefs());
setInterval(() => {
  const now = JSON.stringify(readPinnedPrefs());
  if (now !== pinnedSig) { pinnedSig = now; push({ type: 'sync', ...syncInfo() }); }
}, 3000).unref();

function syncInfo(st = jetbox) {
  const us = st?.userConfig?.userSettings || {};
  const grpObj = st?.userConfig?.conversationGroups?.groups || {};
  const groups = Object.entries(grpObj)
    .map(([id, g]) => ({ id, name: String(g?.name || id), sortOrder: Number(g?.sortOrder ?? 0) }))
    .sort((a, b) => (a.sortOrder - b.sortOrder) || a.name.localeCompare(b.name));
  return {
    model: st?.appState?.lastSelectedAgentModel || '',
    permissionPreset: us.permissionPreset || '',
    orchestratorModel: us.orchestratorModel || '',
    orchestratorExecutorModel: us.orchestratorExecutorModel || '',
    enableTerminalSandbox: typeof us.enableTerminalSandbox === 'boolean' ? us.enableTerminalSandbox : null,
    autoExecutionPolicy: us.autoExecutionPolicy || '',
    sandboxAvailable: serverConfigInfo.sandboxAvailable,
    groups,
    ...readPinnedPrefs(),
    plugins: Object.values(st?.userConfig?.plugins || {}).map(x => x?.installedFrom?.id).filter(Boolean),
    voice: voiceSettings(st),
  };
}

function readFrames(resp, onFrame) {
  return (async () => {
    const rd = resp.body.getReader();
    let buf = Buffer.alloc(0);
    for (;;) {
      const { value, done } = await rd.read();
      if (done) return;
      buf = Buffer.concat([buf, Buffer.from(value)]);
      while (buf.length >= 5) {
        const flags = buf[0], len = buf.readUInt32BE(1);
        if (buf.length < 5 + len) break;
        const txt = buf.subarray(5, 5 + len).toString('utf8');
        buf = buf.subarray(5 + len);
        if (!(flags & 2)) onFrame(JSON.parse(txt || '{}'));
      }
    }
  })();
}

/** 常驻订阅：电脑上一改模型/权限/插件，就推给手机。 */
async function watchJetbox() {
  if (jetboxWatching) return;
  jetboxWatching = true;
  for (;;) {
    try {
      if (!ls) await rpc('GetAllCascadeTrajectories', {});
      const r = await fetch(ls.base + SVC + 'JetboxSubscribeToState', {
        method: 'POST',
        headers: { 'Content-Type': 'application/connect+json', 'Connect-Protocol-Version': '1', 'x-codeium-csrf-token': ls.token },
        body: envelope({}),
      });
      if (!r.ok) throw new Error('HTTP ' + r.status);
      await readFrames(r, st => {
        const before = JSON.stringify(syncInfo());
        jetbox = { appState: st.appState || jetbox?.appState, userConfig: st.userConfig || jetbox?.userConfig };
        const now = syncInfo();
        if (JSON.stringify(now) !== before) push({ type: 'sync', ...now });
      });
    } catch (e) {
      // Node 自带的 fetch 会把 5 分钟没有数据的长连接断掉（UND_ERR_BODY_TIMEOUT），这只是订阅要重连，
      // 不代表 Antigravity 没了；只有连不上（进程退出/重启）时才丢掉连接重新查找
      const idle = e?.cause?.code === 'UND_ERR_BODY_TIMEOUT' || /terminated|body timeout/i.test(String(e?.message));
      if (!idle) ls = null;
    }
    await new Promise(res => setTimeout(res, 3000));
  }
}

async function freshJetbox() {
  // 等订阅拿到第一帧（最多 5 秒）
  for (let i = 0; i < 50 && !jetbox; i++) await new Promise(res => setTimeout(res, 100));
  if (!jetbox) throw new Error('读不到 Antigravity 的设置');
  return structuredClone(jetbox);
}

async function writeSync(b) {
  const st = await freshJetbox();
  if (b.model) {
    st.appState = { ...(st.appState || {}), lastSelectedAgentModel: String(b.model) };
    await rpc('JetboxWriteState', { appState: st.appState });
  }
  const hasUs = Boolean(b.permissionPreset) || typeof b.orchestratorModel === 'string' || typeof b.orchestratorExecutorModel === 'string'
    || 'enableTerminalSandbox' in b || typeof b.autoExecutionPolicy === 'string';
  if (hasUs) {
    const us = { ...(st.userConfig?.userSettings || {}) };
    if (b.permissionPreset) us.permissionPreset = String(b.permissionPreset);
    if (typeof b.orchestratorModel === 'string') {
      if (b.orchestratorModel) us.orchestratorModel = b.orchestratorModel;
      else delete us.orchestratorModel;
    }
    if (typeof b.orchestratorExecutorModel === 'string') {
      if (b.orchestratorExecutorModel) us.orchestratorExecutorModel = b.orchestratorExecutorModel;
      else delete us.orchestratorExecutorModel;
    }
    if ('enableTerminalSandbox' in b) {
      if (b.enableTerminalSandbox === null || b.enableTerminalSandbox === undefined) delete us.enableTerminalSandbox;
      else us.enableTerminalSandbox = Boolean(b.enableTerminalSandbox);
    }
    if (typeof b.autoExecutionPolicy === 'string') {
      if (b.autoExecutionPolicy) us.autoExecutionPolicy = b.autoExecutionPolicy;
      else delete us.autoExecutionPolicy;
    }
    st.userConfig = { ...(st.userConfig || {}), userSettings: us };
    await rpc('JetboxWriteState', { userConfig: st.userConfig });
  }
  jetbox = st;
  push({ type: 'sync', ...syncInfo(st) });
}

async function manageGroup(b) {
  const st = await freshJetbox();
  const prev = st.userConfig?.conversationGroups?.groups || {};
  const groups = { ...prev };
  const action = String(b.action || 'create');
  let createdId = '';
  if (action === 'create') {
    const name = String(b.name || '').trim().slice(0, 60);
    if (!name) throw new Error('分组名称不能为空');
    if (Object.values(groups).some(g => String(g?.name || '') === name)) throw new Error('已存在同名分组');
    createdId = randomBytes(16).toString('hex');
    const orders = Object.values(groups).map(g => Number(g?.sortOrder)).filter(Number.isFinite);
    groups[createdId] = { name, sortOrder: orders.length ? Math.max(...orders) + 1 : 0 };
  } else if (action === 'rename') {
    const id = String(b.id || '');
    const name = String(b.name || '').trim().slice(0, 60);
    if (!id || !groups[id] || !name) throw new Error('无效分组');
    groups[id] = { ...groups[id], name };
  } else if (action === 'delete') {
    const id = String(b.id || '');
    if (id && groups[id]) delete groups[id];
  } else {
    throw new Error('不支持的操作');
  }
  st.userConfig = { ...(st.userConfig || {}), conversationGroups: { groups } };
  await rpc('JetboxWriteState', { userConfig: st.userConfig });
  jetbox = st;
  const info = syncInfo(st);
  push({ type: 'sync', ...info });
  return { id: createdId, groups: info.groups };
}

// ---------------- 连接器：已装插件（带登录授权的）+ MCP 服务 ----------------
/** 图标地址：https 原样；file:// 本地文件交给 /api/logo 的 file-logo: 读 */
function logoRef(l) {
  l = String(l || '');
  if (/^https?:\/\//.test(l)) return l;
  if (/^file:/.test(l)) return 'file-logo:' + uriPath(l);
  return '';
}

async function listConnectors() {
  // 只读电脑端 Customizations 用的那份：GetAllPlugins（已装插件）+ 用户自己加的 MCP 服务。
  // 插件自带的 MCP 服务归在插件名下，不单独列（电脑端也是这样）
  const [pr, st] = await Promise.all([rpc('GetAllPlugins', {}), freshJetbox().catch(() => null)]);
  const jbPlugins = st?.userConfig?.plugins || {};
  const out = [];
  const mine = (pr.plugins || []).filter(pl => !pl.isBuiltin && pl.name); // 内置插件（如 Swarm）不算你装的
  // 各插件的登录状态同时查（一个个查要等很久）
  const auths = await Promise.all(mine.map(pl =>
    rpc('ListPluginAuthProviders', { plugin: pl.name }, 8000).then(r => r.providers || []).catch(() => [])));
  for (const [n, pl] of mine.entries()) {
    const key = pl.name;
    const cfg = jbPlugins[key] || {};
    const auth = auths[n];
    out.push({
      key, kind: 'plugin',
      name: pl.displayName || key,
      description: pl.description || '',
      logo: logoRef(pl.logo), // 本地图标由 /api/logo 的 file-logo: 读
      enabled: (cfg.enabled ?? pl.userConfig?.enabled) !== false,
      connected: auth.length ? auth.some(a => a.connected) : null,
      account: auth.map(a => a.identity).filter(Boolean)[0] || '',
      needsAuth: auth.some(a => a.needsAuth && !a.optional),
      prompts: Array.isArray(pl.suggestedPrompts) ? pl.suggestedPrompts.map(String).slice(0, 10) : [],
      skills: (pl.skills || []).map(k => k.name).filter(Boolean),
    });
  }
  let mcp = [];
  try { mcp = (await rpc('GetMcpServerStates', {})).states || []; } catch {}
  for (const x of mcp) {
    if (x.spec?.pluginName) continue;
    out.push({
      key: x.spec?.serverName || x.spec?.name || x.serverInfo?.name || '', kind: 'mcp',
      name: x.spec?.serverName || x.spec?.name || x.serverInfo?.name || '',
      description: (x.tools || []).length ? `${x.tools.length} 个工具` : '', logo: '',
      enabled: !String(x.status || '').includes('DISABLED'), connected: null, account: '', needsAuth: false,
      error: x.error || '',
    });
  }
  return out;
}

async function toggleConnector(b) {
  if (b.kind === 'mcp') return rpc('ToggleMcpServer', { serverName: String(b.key), enabled: !!b.enabled });
  const st = await freshJetbox();
  const cfg = st.userConfig?.plugins?.[b.key];
  if (!cfg) throw Object.assign(new Error('找不到这个插件'), { status: 404 });
  // 明确写 true / false：Antigravity 保存设置是合并写入，删掉字段不会把 false 改回来（以前关了就打不开）
  cfg.enabled = !!b.enabled;
  await rpc('JetboxWriteState', { userConfig: st.userConfig });
}

// ---------------- 推送（SSE） ----------------
const clients = new Set();
let lastList = new Map(); // id -> "status|steps|updated"
let lastSubList = new Map();
let watcher = null;
let ticking = false;

function push(ev) {
  const line = `data: ${JSON.stringify(ev)}\n\n`;
  for (const c of clients) {
    try { c.write(line); } catch { clients.delete(c); }
  }
}

function scheduleTick(ms) {
  if (watcher) { clearTimeout(watcher); watcher = null; }
  if (clients.size) watcher = setTimeout(tick, ms);
}

async function tick() {
  if (ticking || !clients.size) return;
  ticking = true;
  let nextDelay = 900;
  try {
    const [list, allTraj] = await Promise.all([
      listConversations(),
      rpc('GetAllCascadeTrajectories', {}).catch(() => null),
    ]);
    const now = new Map(list.map(c => [c.id, `${c.status}|${c.steps}|${c.updated}|${c.title}|${c.pinned}|${c.archived}|${c.unread}|${c.waiting}`]));
    const changed = list.filter(c => lastList.get(c.id) !== now.get(c.id)).map(c => c.id);
    const removed = [...lastList.keys()].some(k => !now.has(k));
    const running = list.filter(c => c.status === 'running' || c.status === 'waiting').map(c => c.id);

    // 同步追踪子代理的运行状态与步数变化，让手机端打开子代理后也能实时流式刷新
    const subNow = new Map();
    const subChanged = [];
    const subRunning = [];
    for (const [id, s] of Object.entries(allTraj?.trajectorySummaries || {})) {
      const m = s.trajectoryMetadata || {};
      const isSub = (m.parentConversationId && m.parentConversationId !== id) || (m.rootConversationId && m.rootConversationId !== id);
      if (!isSub) continue;
      const st = runStatus(s.status);
      const sig = `${st}|${s.stepCount || 0}|${s.lastModifiedTime || s.createdTime || ''}|${(s.waitingSteps || []).length > 0}`;
      subNow.set(id, sig);
      if (lastSubList.get(id) !== sig) subChanged.push(id);
      if (st === 'running' || st === 'waiting') subRunning.push(id);
    }

    const allChanged = [...changed, ...subChanged];
    const allRunning = [...running, ...subRunning];
    if (allChanged.length || removed) push({ type: 'changed', ids: allChanged });
    else if (allRunning.length) push({ type: 'streaming', ids: allRunning });
    lastList = now;
    lastSubList = subNow;
    if (allRunning.length) nextDelay = 350;
    push({ type: 'alive', ls: true });
  } catch (e) {
    // 只有真的找不到 Antigravity（503）才告诉手机“没开”；超时、数据库被占用等临时错误不算
    push({ type: 'alive', ls: e.status !== 503, error: e.message });
  } finally {
    ticking = false;
    scheduleTick(nextDelay);
  }
}
function ensureWatcher() {
  if (clients.size && !watcher && !ticking) scheduleTick(350);
  if (!clients.size && watcher) { clearTimeout(watcher); watcher = null; }
}

// ---------------- HTTP ----------------
function send(res, code, obj) {
  if (res.headersSent) { try { res.destroy(); } catch {} return; }
  res.writeHead(code, { 'Content-Type': 'application/json; charset=utf-8' });
  res.end(JSON.stringify(obj));
}
function readBody(req, maxBytes = 64 << 20) {
  return new Promise((res, rej) => {
    let n = 0; const chunks = [];
    // 默认上限 64MB；带附件的新建对话/发消息接口会放宽到 2GB
    req.on('data', d => { n += d.length; if (n > maxBytes) { rej(new Error('附件太大')); req.destroy(); } else chunks.push(d); });
    req.on('end', () => { try { res(chunks.length ? JSON.parse(Buffer.concat(chunks).toString('utf8')) : {}); } catch (e) { rej(e); } });
    req.on('error', rej);
  });
}

const pairFails = new Map();
const logoCache = new Map();

// ---------------- 电脑网络代理（供手机内置浏览器走电脑网络） ----------------
let sysProxyCache = { at: 0, value: null };

function isLocalHost(host) {
  const h = String(host || '').toLowerCase().replace(/^\[|\]$/g, '');
  return h === 'localhost' || h === '::1' || h.startsWith('127.') || h.startsWith('10.') ||
    h.startsWith('192.168.') || /^100\.(6[4-9]|[7-9]\d|1[01]\d|12[0-7])\./.test(h);
}

function parseProxySpec(spec) {
  if (!spec) return null;
  let s = String(spec).trim();
  if (s.includes('=')) {
    const parts = Object.fromEntries(s.split(';').map(p => p.split('=')).filter(a => a.length === 2));
    s = parts.https || parts.http || '';
  }
  s = s.replace(/^https?:\/\//i, '').replace(/\/.*$/, '').trim();
  const idx = s.lastIndexOf(':');
  if (idx <= 0) return null;
  const host = s.slice(0, idx).replace(/^\[|\]$/g, '');
  const port = Number(s.slice(idx + 1));
  return host && port > 0 && port < 65536 ? { host, port } : null;
}

function getUpstreamProxy() {
  const envP = parseProxySpec(process.env.HTTPS_PROXY || process.env.HTTP_PROXY || process.env.https_proxy || process.env.http_proxy);
  if (envP) return Promise.resolve(envP);
  if (Date.now() - sysProxyCache.at < 15000) return Promise.resolve(sysProxyCache.value);
  return new Promise(resolve => {
    execFile('reg.exe', ['query', 'HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Internet Settings'], { windowsHide: true }, (err, out = '') => {
      let val = null;
      if (!err) {
        const en = /ProxyEnable\s+REG_DWORD\s+0x([0-9a-f]+)/i.exec(out);
        const srv = /ProxyServer\s+REG_SZ\s+([^\r\n]+)/i.exec(out);
        if (en && parseInt(en[1], 16) === 1 && srv) val = parseProxySpec(srv[1]);
      }
      sysProxyCache = { at: Date.now(), value: val };
      resolve(val);
    });
  });
}

async function handleHttpProxy(req, res) {
  let target;
  try { target = new URL(req.url); } catch { res.writeHead(400); return res.end('bad proxy url'); }
  // 不许借代理访问本服务自己（否则手机里的网页能绕过“只限本机”的配对页）
  const th = target.hostname.toLowerCase().replace(/^\[|\]$/g, '');
  if ((th === 'localhost' || th === '::1' || th.startsWith('127.')) && (Number(target.port) || 80) === PORT) {
    res.writeHead(403); return res.end('forbidden');
  }
  const up = isLocalHost(target.hostname) ? null : await getUpstreamProxy();
  const headers = { ...req.headers };
  delete headers['proxy-connection'];
  delete headers['proxy-authorization'];
  const opts = up
    ? { host: up.host, port: up.port, method: req.method, path: req.url, headers }
    : { host: target.hostname, port: Number(target.port) || 80, method: req.method, path: target.pathname + target.search, headers };
  const preq = http.request(opts, pres => {
    res.writeHead(pres.statusCode || 502, pres.headers);
    pres.pipe(res);
  });
  preq.on('error', e => {
    if (!res.headersSent) res.writeHead(502, { 'Content-Type': 'text/plain; charset=utf-8' });
    res.end('proxy error: ' + e.message);
  });
  req.pipe(preq);
}

const server = http.createServer(async (req, res) => {
  const ip = req.socket.remoteAddress || '';
  if (!allowedRemote(ip)) { res.destroy(); return; }
  if (/^http:\/\//i.test(req.url || '')) {
    if (!proxyAllowed(ip)) { res.writeHead(407, { 'Content-Type': 'text/plain' }); return res.end('not paired'); }
    return handleHttpProxy(req, res);
  }
  let url;
  try { url = new URL(req.url, 'http://x'); } catch { return send(res, 400, { error: 'bad url' }); }
  const path = url.pathname;
  try {
    if (path === '/api/ping') return send(res, 200, { ok: true, name: 'AG Remote', version: APP_VERSION });
    if (path === '/' || path === '/pair' || path === '/pair/' || path.startsWith('/admin/')) {
      if (!adminOk(req, ip)) return send(res, 403, { error: 'This page can only be opened on this computer.' });
      if (path === '/') { res.writeHead(302, { Location: '/pair' }); return res.end(); }
      if ((await handleAdmin(req, res, path)) !== false) return;
      return send(res, 404, { error: 'not found' });
    }
    if (path === '/dl' && req.method === 'GET') {
      const apk = apkPath();
      const sizeMb = existsSync(apk) ? (statSync(apk).size / 1048576).toFixed(2) : '?';
      const html = `<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>AGRemote.apk</title>
<style>body{font-family:system-ui,-apple-system,sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;margin:0;background:#111;color:#fff}
.card{background:#1e1e1e;padding:28px 24px;border-radius:20px;width:min(340px,88vw);text-align:center;box-shadow:0 8px 32px #0008}
h2{margin:0 0 8px;font-size:20px}p{margin:0 0 20px;color:#aaa;font-size:14px}
button,a.btn{display:block;width:100%;box-sizing:border-box;padding:14px;border-radius:14px;border:0;background:#4f8cff;color:#fff;font-size:16px;font-weight:600;text-decoration:none;cursor:pointer;margin-bottom:10px}
a.sec{background:#2d2d2d;color:#ddd;font-size:14px;font-weight:500}
#st{font-size:13px;color:#8ab4ff;min-height:20px;margin-top:8px}</style></head>
<body><div class="card"><h2>AGRemote.apk</h2><p>大小：${sizeMb} MB</p>
<button id="b" onclick="dl()">下载 AGRemote.apk</button>
<a class="btn sec" href="/AGRemote.apk" download="AGRemote.apk">直接链接下载（备用）</a>
<div id="st"></div></div>
<script>
async function dl(){
  const b=document.getElementById('b'), st=document.getElementById('st');
  b.disabled=true; st.textContent='正在通过浏览器下载…';
  try{
    const r=await fetch('/AGRemote.apk?t='+Date.now());
    if(!r.ok) throw new Error('HTTP '+r.status);
    const total=+r.headers.get('content-length')||0, reader=r.body.getReader(), chunks=[];
    let got=0;
    while(true){
      const {done,value}=await reader.read();
      if(done) break;
      chunks.push(value); got+=value.length;
      st.textContent=total?('下载中 '+Math.round(got*100/total)+'% ('+(got/1048576).toFixed(2)+' MB)'):('已下载 '+(got/1048576).toFixed(2)+' MB');
    }
    const blob=new Blob(chunks,{type:'application/vnd.android.package-archive'});
    const u=URL.createObjectURL(blob), a=document.createElement('a');
    a.href=u; a.download='AGRemote.apk'; document.body.appendChild(a); a.click(); a.remove();
    st.textContent='下载完成！请在浏览器下载记录里点击 AGRemote.apk 安装';
  }catch(e){ st.textContent='失败：'+e.message; }
  b.disabled=false;
}
</script></body></html>`;
      res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8', 'Cache-Control': 'no-store' });
      return res.end(html);
    }
    if ((path === '/apk' || path === '/AGRemote.apk' || path === '/agremote.apk') && (req.method === 'GET' || req.method === 'HEAD')) {
      const apk = apkPath();
      if (!existsSync(apk)) return send(res, 404, { error: '找不到安装包' });
      const data = readFileSync(apk);
      res.writeHead(200, {
        'Content-Type': 'application/vnd.android.package-archive',
        'Content-Disposition': 'attachment; filename="AGRemote.apk"',
        'Content-Length': data.length,
        'Accept-Ranges': 'bytes',
        'Cache-Control': 'no-store',
      });
      return req.method === 'HEAD' ? res.end() : res.end(data);
    }

    if (path === '/api/pair' && req.method === 'POST') {
      const f = pairFails.get(ip) || { n: 0, until: 0 };
      if (Date.now() < f.until) {
        // 告诉手机还要等多久（手机换基站后出口 IP 会变，锁定是按 IP 算的）
        const wait = Math.ceil((f.until - Date.now()) / 1000);
        res.setHeader('Retry-After', String(wait));
        return send(res, 429, { error: `尝试太多次，请 ${Math.ceil(wait / 60)} 分钟后再试`, retryAfter: wait });
      }
      const b = await readBody(req);
      if (String(b.code || '').trim() !== config.pairCode) {
        f.n++; if (f.n >= 5) { f.n = 0; f.until = Date.now() + 600000; }
        pairFails.set(ip, f);
        return send(res, 403, { error: '配对码不对' });
      }
      pairFails.delete(ip);
      const token = randomBytes(32).toString('hex');
      config.devices.push({ token, name: String(b.name || '手机').slice(0, 60), pairedAt: new Date().toISOString() });
      saveConfig();
      log(`新设备已配对：${b.name || '手机'}`);
      return send(res, 200, { token });
    }

    const auth = (req.headers.authorization || '').replace(/^Bearer\s+/i, '') || url.searchParams.get('token');
    const dev = deviceOf(auth);
    if (!dev) return send(res, 401, { error: '未配对' });
    trustedIps.set(normIp(ip), Date.now());
    if (dev.ip !== normIp(ip)) { dev.ip = normIp(ip); saveConfig(); }
    deviceSeen.set(deviceId(dev), { at: Date.now(), ip: normIp(ip) });

    // 大文件流式上传接口：直接把请求体写进电脑目录，不进 Node 内存
    if (path === '/api/upload' && req.method === 'POST') {
      const rawName = String(url.searchParams.get('name') || 'file');
      const cleanedName = rawName.replace(/[\\/:*?"<>|\x00-\x1f]/g, '_').trim();
      const safeName = (cleanedName || 'file').slice(0, 120);
      const now = new Date();
      const dayDir = `${now.getFullYear()}${String(now.getMonth() + 1).padStart(2, '0')}${String(now.getDate()).padStart(2, '0')}`;
      const uploadDir = join(process.env.USERPROFILE || '', '.gemini', 'antigravity', 'agremote_uploads', dayDir);
      mkdirSync(uploadDir, { recursive: true });
      const dest = resolve(uploadDir, `${randomUUID().slice(0, 8)}_${safeName}`);
      const ws = createWriteStream(dest);
      let wsClosed = false;
      let settled = false;
      let size = 0;
      ws.once('close', () => { wsClosed = true; });
      const removePartial = () => {
        const unlink = () => { try { if (existsSync(dest)) unlinkSync(dest); } catch {} };
        if (wsClosed) unlink();
        else { ws.once('close', unlink); ws.destroy(); }
      };
      const fail = (status, msg) => {
        if (settled) return;
        settled = true;
        removePartial();
        if (!res.headersSent && !res.writableEnded) send(res, status, { error: msg });
      };
      req.on('data', chunk => { size += chunk.length; });
      req.on('aborted', () => fail(499, '上传已取消'));
      req.on('error', e => fail(500, e?.message || '接收上传流失败'));
      req.on('close', () => { if (!req.complete && !settled) fail(499, '连接意外断开'); });
      ws.on('error', e => fail(500, e?.message || '写入上传文件失败'));
      ws.on('finish', () => {
        if (settled) return;
        settled = true;
        send(res, 200, { path: dest, size });
      });
      req.pipe(ws);
      return;
    }

    if (path === '/api/events') {
      res.writeHead(200, { 'Content-Type': 'text/event-stream', 'Cache-Control': 'no-cache', Connection: 'keep-alive' });
      res.socket?.setNoDelay?.(true);
      res.write(': hi\n\n');
      if (jetbox) res.write(`data: ${JSON.stringify({ type: 'sync', ...syncInfo() })}\n\n`);
      clients.add(res);
      ensureWatcher();
      tick();
      const did = deviceId(dev);
      deviceLive.set(did, (deviceLive.get(did) || 0) + 1);
      req.on('close', () => {
        clients.delete(res); ensureWatcher();
        deviceLive.set(did, Math.max(0, (deviceLive.get(did) || 1) - 1));
        deviceSeen.set(did, { at: Date.now(), ip: normIp(ip) }); // 断开时刷新“最近在线”
      });
      return;
    }
    if (path === '/api/conversations' && req.method === 'GET') {
      const all = await listConversations();
      const limit = Math.max(0, parseInt(url.searchParams.get('limit') || '0', 10) || 0);
      return send(res, 200, { conversations: limit > 0 ? all.slice(0, limit) : all, total: all.length });
    }
    if (path === '/api/models') return send(res, 200, await listModels());
    // 批量翻译不常变的内容（插件简介、技能说明…），译文会存到硬盘
    if (path === '/api/translate/many' && req.method === 'POST') {
      const b = await readBody(req);
      const to = String(b.to || 'zh-CN');
      const keep = b.keep !== false; // 插件简介这类要存；网页文字（keep=false）只翻不存，而且拼成整段一起翻
      const texts = [...new Set((Array.isArray(b.texts) ? b.texts : []).map(String).filter(Boolean))].slice(0, keep ? 500 : 3000);
      if (!keep) return send(res, 200, { map: await translateJoined(texts, to) });
      const map = {};
      await Promise.all(texts.map(async x => { try { map[x] = await translate(x, to, true); } catch {} }));
      return send(res, 200, { map });
    }
    // 检查更新：电脑去 GitHub 查最新发布（缓存 30 分钟），安装包也由电脑代下（走电脑网络）
    if (path === '/api/update' && req.method === 'GET') {
      const r = await latestRelease(url.searchParams.get('fresh') === '1'); // 手动检查更新不用缓存
      return r ? send(res, 200, { version: r.version, notes: r.notes, hasApk: !!r.apk }) : send(res, 502, { error: '查不到更新' });
    }
    if (path === '/api/update/apk' && req.method === 'GET') {
      const r = await latestRelease();
      if (!r?.apk) return send(res, 404, { error: '没有安装包' });
      const up = await fetch(r.apk, { headers: { 'User-Agent': 'AGRemote' }, signal: AbortSignal.timeout(300000) });
      if (!up.ok || !up.body) return send(res, 502, { error: `下载失败 HTTP ${up.status}` });
      res.writeHead(200, { 'Content-Type': 'application/vnd.android.package-archive', ...(up.headers.get('content-length') ? { 'Content-Length': up.headers.get('content-length') } : {}) });
      for await (const chunk of up.body) res.write(chunk);
      return res.end();
    }
    if (path === '/api/translate' && req.method === 'POST') {
      const b = await readBody(req);
      return send(res, 200, { text: await translate(String(b.text || ''), String(b.to || 'zh-CN')) });
    }
    if (path === '/api/stt/start' && req.method === 'POST') {
      const b = await readBody(req);
      return send(res, 200, { sid: await sttStart(b.languages) });
    }
    if (path === '/api/stt/chunk' && req.method === 'POST') {
      await sttChunk(url.searchParams.get('sid'), +url.searchParams.get('seq') || 0, await readRaw(req));
      return send(res, 200, { ok: true });
    }
    if (path === '/api/stt/end' && req.method === 'POST') {
      const b = await readBody(req);
      return send(res, 200, { text: await sttEnd(String(b.sid || ''), Number.isInteger(b.last) ? b.last : -1) });
    }
    if (path === '/api/account') return send(res, 200, await account());
    if (path === '/api/skills') {
      // 同电脑端 Customizations：技能和规则都带上归属插件和图标；插件带的归到插件名下
      const [r, cs, pr] = await Promise.all([
        rpc('GetAllSkills', {}),
        rpc('GetCustomizationStates', {}).catch(() => ({ states: [] })),
        rpc('GetAllPlugins', {}).catch(() => ({ plugins: [] })),
      ]);
      const plugs = new Map((pr.plugins || []).map(p => [p.name, p]));
      const pName = k => (k && (plugs.get(k)?.displayName || k)) || '';
      const pLogo = k => logoRef(plugs.get(k)?.logo);
      const seen = new Set();
      const skills = [];
      for (const k of (r.skills || [])) {
        const plugin = typeof k.pluginName === 'string' ? k.pluginName : (k.plugin?.name || '');
        const id = (plugin || '') + '/' + (k.name || '');
        if (!k.name || seen.has(id)) continue;
        seen.add(id);
        skills.push({
          name: k.name, description: k.description || '', builtin: !!k.isBuiltin,
          slash: !k.disableSlashCommand, plugin, pluginName: pName(plugin),
          logo: logoRef(k.logo || k.plugin?.logo) || (plugin ? pLogo(plugin) : ''), icon: k.icon || '',
        });
      }
      const rules = (cs.states || []).filter(x => /RULE$/.test(x.type || '')).map(x => {
        const fp = x.path ? uriPath(x.path) : '';
        const plugin = x.pluginName || '';
        return {
          name: x.name || fp.split(/[\\/]/).pop().replace(/\.md$/i, '') || '', path: fp, plugin, pluginName: pName(plugin),
          logo: plugin ? pLogo(plugin) : '', status: short(x.status, 'STATUS_'),
        };
      });
      return send(res, 200, { skills, rules });
    }
    if (path === '/api/mcp' && req.method === 'GET') {
      const r = await rpc('GetMcpServerStates', {});
      // 同电脑端 Customizations：插件自带的 MCP 服务归在插件里，这里只列用户自己加的
      return send(res, 200, { loading: !!r.isLoading, servers: (r.states || []).filter(x => !x.spec?.pluginName).map(x => ({
        name: x.spec?.serverName || x.spec?.name || x.serverInfo?.name || '',
        status: short(x.status, 'MCP_SERVER_STATUS_'),
        error: x.error || '',
        tools: (x.tools || []).length,
        enabled: !String(x.status || '').includes('DISABLED'),
        toolList: (() => {
          const name = x.spec?.serverName || x.spec?.name || x.serverInfo?.name || '';
          const off = new Set(readMcpConfig()?.mcpServers?.[name]?.disabledTools || []);
          return (x.tools || []).map(t => ({ name: t.name || '', description: t.description || '', enabled: !off.has(t.name) }));
        })(),
      })) });
    }
    // 单个 MCP 工具的开关：和电脑上一样写进 mcp_config.json 的 disabledTools，再让 Antigravity 重新加载
    if (path === '/api/mcp/tool' && req.method === 'POST') {
      const b = await readBody(req);
      const cfg = readMcpConfig();
      const srv = cfg?.mcpServers?.[String(b.server || '')];
      if (!srv) return send(res, 404, { error: '找不到这个 MCP 服务的配置' });
      let off = Array.isArray(srv.disabledTools) ? srv.disabledTools.filter(x => x !== b.tool) : [];
      if (!b.enabled) off.push(String(b.tool));
      if (off.length) srv.disabledTools = off; else delete srv.disabledTools;
      writeFileSync(MCP_CONFIG_FILE, JSON.stringify(cfg, null, 2));
      try { await rpc('RefreshMcpServers', {}); } catch {}
      return send(res, 200, { ok: true });
    }
    // 允许 AI 额度超限使用（基础额度用完后用 AI Credits 继续），和电脑上“Model Credits”开关是同一个设置
    if (path === '/api/credits' && req.method === 'POST') {
      const b = await readBody(req);
      const st = await freshJetbox();
      st.userConfig = { ...(st.userConfig || {}), userSettings: { ...(st.userConfig?.userSettings || {}), useAiCredits: !!b.on } };
      await rpc('JetboxWriteState', { userConfig: st.userConfig });
      jetbox = st;
      return send(res, 200, { useAiCredits: !!b.on });
    }
    if (path === '/api/mcp/toggle' && req.method === 'POST') {
      const b = await readBody(req);
      await rpc('ToggleMcpServer', { serverName: String(b.name || ''), enabled: !!b.enabled });
      return send(res, 200, { ok: true });
    }
    if (path === '/api/i18n') return send(res, 200, { zh: i18nTable() });
    if (path === '/api/connectors' && req.method === 'GET') return send(res, 200, { connectors: await listConnectors() });
    if (path === '/api/connectors/toggle' && req.method === 'POST') { await toggleConnector(await readBody(req)); return send(res, 200, { ok: true }); }
    if (path === '/api/sync' && req.method === 'GET') { await Promise.all([freshJetbox(), refreshServerConfig()]); return send(res, 200, syncInfo()); }
    if (path === '/api/sync' && req.method === 'POST') { await writeSync(await readBody(req)); return send(res, 200, { ok: true }); }
    if (path === '/api/pinned' && req.method === 'POST') {
      writePinnedPrefs(await readBody(req));
      pinnedSig = JSON.stringify(readPinnedPrefs());
      return send(res, 200, { ok: true, ...readPinnedPrefs() });
    }
    if (path === '/api/groups' && req.method === 'POST') return send(res, 200, await manageGroup(await readBody(req)));
    if (path === '/api/voice/config' && req.method === 'GET') return send(res, 200, await voiceConfig());
    // 手机没带对话发起通话时，电脑端会新建对话：手机用这个查到它，好读取电脑保存的语音记录
    if (path === '/api/voice/lastconv' && req.method === 'GET') return send(res, 200, { conversationId: lastVoiceConv.get(dev.token || dev.name || '') || '' });
    if (path === '/api/voice/settings' && req.method === 'POST') return send(res, 200, await writeVoiceSettings(await readBody(req)));
    if (path === '/api/voice/sample' && req.method === 'GET') {
      // 音色试听：转给 language_server 的 /voices/<名字>_<1-3>.mp3
      const name = String(url.searchParams.get('name') || '').toLowerCase();
      const n = Math.min(3, Math.max(1, Number(url.searchParams.get('n')) || 1));
      if (!/^[a-z]{2,16}$/.test(name)) return send(res, 400, { error: 'bad name' });
      if (!ls) await rpc('GetCascadeModelConfigData', {});
      const r = await fetch(`${ls.base}/voices/${name}_${n}.mp3`);
      if (!r.ok) return send(res, 404, { error: 'no sample' });
      const data = Buffer.from(await r.arrayBuffer());
      res.writeHead(200, { 'Content-Type': 'audio/mpeg', 'Content-Length': data.length, 'Cache-Control': 'max-age=86400' });
      return res.end(data);
    }
    if (path === '/api/drafts' && req.method === 'GET') return send(res, 200, { drafts });
    if (path === '/api/drafts' && req.method === 'POST') {
      const b = await readBody(req);
      const cid = String(b.cid || '__new__').slice(0, 100);
      const text = String(b.text || '');
      if (text) drafts[cid] = text;
      else delete drafts[cid];
      saveDrafts();
      push({ type: 'draft', cid, text });
      return send(res, 200, { ok: true });
    }

    // 项目
    if (path === '/api/projects' && req.method === 'GET') return send(res, 200, { projects: await listProjects() });
    if (path === '/api/projects' && req.method === 'POST') {
      const b = await readBody(req);
      return send(res, 200, { id: await createProject(b.name, b.folder) });
    }
    const pm = path.match(/^\/api\/projects\/([0-9a-f-]{36})\/(\w+)$/);
    if (pm && req.method === 'GET' && pm[2] === 'detail') {
      return send(res, 200, await getProjectDetail(pm[1]));
    }
    if (pm && req.method === 'POST') {
      const [, pid, act] = pm;
      const b = await readBody(req);
      if (act === 'delete') { await rpc('DeleteProject', { id: pid }); return send(res, 200, { ok: true }); }
      if (act === 'rename') {
        const full = await readProject(pid);
        full.name = String(b.name || full.name).slice(0, 100);
        await rpc('UpdateProject', { project: full, rename: true });
        return send(res, 200, { ok: true });
      }
      if (act === 'settings') {
        return send(res, 200, await updateProjectSettings(pid, b));
      }
    }
    if (path === '/api/plugins/toggle' && req.method === 'POST') {
      const b = await readBody(req);
      const id = String(b.id || '').trim();
      const enabled = !!b.enabled;
      const st = await freshJetbox();
      const plugs = { ...(st.userConfig?.plugins || {}) };
      const key = plugs[id] ? id : (Object.keys(plugs).find(k => plugs[k]?.installedFrom?.id === id || plugs[k]?.installedFrom?.id?.endsWith('/' + id)) || id);
      plugs[key] = { ...(plugs[key] || {}), disabled: !enabled };
      st.userConfig = { ...(st.userConfig || {}), plugins: plugs };
      await rpc('JetboxWriteState', { userConfig: st.userConfig });
      jetbox = st;
      push({ type: 'sync', ...syncInfo(st) });
      return send(res, 200, { ok: true });
    }
    // 对话移到某个项目（projectId 为空 = 移出项目）
    if (path === '/api/move' && req.method === 'POST') {
      const b = await readBody(req);
      await setConversationProject(String(b.cid), String(b.projectId || ''));
      push({ type: 'changed', ids: [] });
      return send(res, 200, { ok: true });
    }

    // 自动化
    if (path === '/api/automations' && req.method === 'GET') return send(res, 200, { automations: await listAutomations() });
    if (path === '/api/automations' && req.method === 'POST') return send(res, 200, { id: await saveAutomation(await readBody(req)) });
    // 运行记录：每次运行会新开一个对话（和电脑端 Antigravity 的自动化记录一样，来自 GetSidecarEvents）
    const ar = path.match(/^\/api\/automations\/([\w.\/-]+)\/runs$/);
    if (ar && req.method === 'GET') {
      const r = await rpc('GetSidecarEvents', { sidecarId: ar[1] }, 15000);
      const runs = (r.events || []).map(e => ({
        time: Number(e.timestampMs || e.commandInvocationTimestampMs || 0),
        conversationId: e.payload?.newConversation?.conversationId || '',
        error: e.error || '',
      })).filter(x => x.conversationId || x.error).sort((a, b) => b.time - a.time).slice(0, 30);
      return send(res, 200, { runs });
    }
    const am = path.match(/^\/api\/automations\/([\w.\/-]+)\/(enable|disable|delete|restart|run)$/);
    if (am && req.method === 'POST') {
      // run = 立即运行一次（电脑端 Antigravity 的 “Run now”）
      await rpc('ManageSidecar', { sidecarId: am[1], action: am[2] === 'run' ? 'SIDECAR_ACTION_RUN_NOW' : 'SIDECAR_ACTION_' + am[2].toUpperCase() });
      return send(res, 200, { ok: true });
    }

    // 插件：已安装的 + 插件市场
    if (path === '/api/plugins' && req.method === 'GET') {
      const [inst, market] = await Promise.all([rpc('GetAllPlugins', {}), rpc('GetAvailableCascadePlugins', {}, 30000)]);
      const installed = (inst.plugins || []).map(x => ({
        id: x.pluginId || x.id || x.name || '',
        title: x.title || x.displayName || x.name || x.pluginId || x.id || '',
        description: x.description || '',
        enabled: x.disabled !== true && x.forceDisabled !== true,
      }));
      const ids = new Set(installed.map(x => x.id));
      return send(res, 200, {
        installed,
        market: (market.plugins || []).map(x => ({
          id: x.id || '', title: x.title || x.id || '', description: x.description || '', link: x.link || '',
          trust: short(x.trustLevel, ''), kind: x.remote ? 'remote' : (x.local ? 'local' : ''), installed: ids.has(x.id),
        })),
      });
    }
    const plm = path.match(/^\/api\/plugins\/(install|delete)$/);
    if (plm && req.method === 'POST') {
      const b = await readBody(req);
      if (plm[1] === 'install') await rpc('InstallCascadePlugin', { pluginId: String(b.id || '') }, 60000);
      else await rpc('DeletePlugin', { pluginId: String(b.id || '') });
      log(`插件${plm[1] === 'install' ? '安装' : '删除'}：${b.id}`);
      return send(res, 200, { ok: true });
    }

    // 插件市场（跟电脑上 “自定义扩展” 页一样的数据）：分类、推荐、全部插件、哪些已装
    if (path === '/api/market' && req.method === 'GET') {
      const q = String(url.searchParams.get('q') || '');
      const [search, featured, states, plugs] = await Promise.all([
        rpc('SearchMarketplace', q ? { query: q } : {}, 30000),
        q ? Promise.resolve({}) : rpc('GetMarketplaceFeatured', {}, 30000).catch(() => ({})),
        rpc('GetCustomizationStates', {}).catch(() => ({})),
        rpc('GetAllPlugins', {}).catch(() => ({})),
      ]);
      // 已装但还没登录账号的插件（同电脑端 “Sign in to finish setting up this plugin.” 的判断）：按名字对上
      const needSignIn = new Set((plugs.plugins || []).filter(p => p.authRequired && !p.isAuthenticated && !p.disabled)
        .map(p => String(p.name || p.pluginId || '').toLowerCase()));
      const all = [...(search.customizations || []), ...(featured.customizations || [])];
      const seen = new Set();
      const items = all.filter(x => x.id && !seen.has(x.id) && seen.add(x.id)).map(x => ({
        id: x.id, name: x.displayName || x.id.split('/').pop(), description: x.description || '',
        logo: x.logo || '', author: x.author?.name || x.author || '', version: x.version || '',
        homepage: x.homepage || x.repository || '',
      }));
      // 已安装：自定义扩展状态里类型是插件的，按名字（id 最后一段）对上
      const installedIds = new Set(syncInfo().plugins);
      const installedNames = new Set((states.states || []).filter(x => /PLUGIN/.test(x.type || '')).map(x => String(x.name || '').toLowerCase()));
      return send(res, 200, {
        featured: (featured.featured?.[0]?.memberIds || []),
        groups: (search.groups || []).map(g => ({ id: g.id, name: g.displayName || g.id, description: g.description || '', members: g.memberIds || [] })),
        items,
        installed: items.filter(x => installedIds.has(x.id) || installedNames.has(x.id.split('/').pop().toLowerCase())).map(x => x.id),
        signIn: items.filter(x => needSignIn.has(x.id.split('/').pop().toLowerCase())).map(x => x.id),
      });
    }
    if (path === '/api/market/install' && req.method === 'POST') {
      const b = await readBody(req);
      const r = await rpc('InstallCustomization', { id: String(b.id || '') }, 120000);
      log(`安装插件 ${b.id}：${r.success ? '成功' : r.message}`);
      if (r.success === false) return send(res, 500, { error: r.message || '安装失败' });
      return send(res, 200, { ok: true, message: r.message || '' });
    }
    if (path === '/api/market/uninstall' && req.method === 'POST') {
      const b = await readBody(req);
      await rpc('DeletePlugin', { pluginId: String(b.id || '').split('/').pop() });
      log(`删除插件 ${b.id}`);
      return send(res, 200, { ok: true });
    }
    // 账号头像：Antigravity 的 profilePictureUrl（一般是 data: 图片，也可能是 https 地址）
    if (path === '/api/avatar') {
      const pic = String((await rpc('GetUserStatus', {})).userStatus?.profilePictureUrl || '');
      let type = '', data = null;
      const m = /^data:(image\/[\w.+-]+);base64,(.+)$/s.exec(pic);
      if (m) { type = m[1]; data = Buffer.from(m[2], 'base64'); }
      else if (/^https:\/\//.test(pic)) {
        const r = await pcFetch(pic, { timeoutMs: 15000 });
        if (r.ok && /^image\//.test(r.contentType || '')) { type = r.contentType; data = r.data; }
      }
      if (!data) return send(res, 404, { error: 'no avatar' });
      res.writeHead(200, { 'Content-Type': type, 'Content-Length': data.length, 'Cache-Control': 'max-age=3600' });
      return res.end(data);
    }
    // 插件图标：由电脑去取（走电脑网络 + 系统代理），只允许 https 图片
    if (path === '/api/logo') {
      const u = String(url.searchParams.get('u') || '');
      // 电脑上 .gemini 目录里的本地图标（插件、内置技能的 logo）
      const fl = /^file-logo:(.+)$/.exec(u);
      if (fl) {
        const base = join(process.env.USERPROFILE || '', '.gemini');
        const f = resolve(fl[1]);
        const ext = f.split('.').pop().toLowerCase();
        const type = { png: 'image/png', jpg: 'image/jpeg', jpeg: 'image/jpeg', svg: 'image/svg+xml', webp: 'image/webp', gif: 'image/gif' }[ext];
        if (!type || !f.toLowerCase().startsWith(base.toLowerCase() + sep) || !existsSync(f)) return send(res, 404, { error: 'no image' });
        const data = readFileSync(f);
        res.writeHead(200, { 'Content-Type': type, 'Content-Length': data.length, 'Cache-Control': 'max-age=86400' });
        return res.end(data);
      }
      if (!/^https:\/\//.test(u)) return send(res, 400, { error: 'bad url' });
      let hit = logoCache.get(u);
      if (!hit) {
        const r = await pcFetch(u, { timeoutMs: 15000 });
        const type = r.contentType || '';
        if (!r.ok || !/^image\//.test(type)) return send(res, 404, { error: 'no image' });
        hit = { type, data: r.data };
        if (hit.data.length < 2 << 20) { if (logoCache.size > 300) logoCache.clear(); logoCache.set(u, hit); }
      }
      res.writeHead(200, { 'Content-Type': hit.type, 'Content-Length': hit.data.length, 'Cache-Control': 'max-age=604800' });
      return res.end(hit.data);
    }

    // 自定义扩展（skills、rules、workflows、MCP…）
    if (path === '/api/customizations') {
      const r = await rpc('GetCustomizationStates', {});
      return send(res, 200, { items: (r.states || []).map(x => ({
        type: short(x.type, 'REFRESH_CUSTOMIZATION_TYPE_'),
        name: x.name || '',
        path: x.path || '',
        scope: short(x.scope, 'SCOPE_'),
        status: short(x.status, 'STATUS_'),
        error: x.error || x.errorMessage || '',
      })) });
    }
    if (path === '/api/media') {
      const cid = String(url.searchParams.get('cid') || '');
      const ref = String(url.searchParams.get('ref') || '');
      // 1) 回复里内嵌的数据（没有文件路径的）
      if (cid && ref) {
        const [i, k] = ref.split(':').map(Number);
        const r = await rpc('GetCascadeTrajectorySteps', { cascadeId: cid, stepOffset: i }, 30000);
        const m = r.steps?.[0]?.plannerResponse?.media?.[k];
        if (!m?.inlineData) return send(res, 404, { error: '找不到附件' });
        const data = Buffer.from(m.inlineData, 'base64');
        res.writeHead(200, { 'Content-Type': m.mimeType || 'application/octet-stream', 'Content-Length': data.length, 'Cache-Control': 'max-age=86400' });
        return res.end(data);
      }
      // 2) 文件：Antigravity 对话目录（brain）、上传附件目录（agremote_uploads）里的，或者这个对话的消息/工作区/历史记录里引用到的
      const f = String(url.searchParams.get('path') || '').replace(/\\/g, '/');
      const norm = f.toLowerCase();
      if (!f || norm.includes('..')) return send(res, 403, { error: '不允许读这个文件' });
      const root = join(process.env.USERPROFILE || '', '.gemini', 'antigravity', 'brain').replace(/\\/g, '/').toLowerCase();
      const uploadsRoot = join(process.env.USERPROFILE || '', '.gemini', 'antigravity', 'agremote_uploads').replace(/\\/g, '/').toLowerCase();
      let ok = (norm.startsWith(root + '/') && !norm.includes('/.system_generated/')) || norm.startsWith(uploadsRoot + '/');
      if (!ok && cid) {
        const { steps } = await getSteps(cid, 0);
        ok = steps.some(st =>
          (st.attachments || []).some(x => x.path && x.path.replace(/\\/g, '/').toLowerCase() === norm) ||
          (st.kind === 'file' && st.text && st.text.replace(/\\/g, '/').toLowerCase() === norm) ||
          fileRefs(st.text).some(x => x.path.replace(/\\/g, '/').toLowerCase() === norm));
      }
      if (!ok && cid && /^[0-9a-f-]{36}$/i.test(cid)) {
        // 兼容被上下文压缩的旧对话：检查本地 transcript.jsonl 是否提到该文件路径，或是否位于该对话工作区内
        const tf = join(process.env.USERPROFILE || '', '.gemini', 'antigravity', 'brain', cid, '.system_generated', 'logs', 'transcript.jsonl');
        if (existsSync(tf)) {
          try {
            const rawLower = readFileSync(tf, 'utf8').toLowerCase();
            if (rawLower.includes(norm) || rawLower.includes(norm.replace(/\//g, '\\\\'))) ok = true;
          } catch {}
        }
        if (!ok) {
          try {
            const conv = (await listConversations()).find(x => x.id === cid);
            const ws = String(conv?.workspace || '').replace(/\\/g, '/').replace(/\/+$/, '').toLowerCase();
            if (ws && (norm === ws || norm.startsWith(ws + '/'))) ok = true;
          } catch {}
        }
      }
      if (!ok) return send(res, 403, { error: '不允许读这个文件' }); // 先判断权限，免得能借此探测任意路径是否存在
      if (!existsSync(f) || !statSync(f).isFile()) return send(res, 404, { error: '文件已删除' });
      // 先看大小再读，免得把超大文件整个读进内存
      if (statSync(f).size > 50 << 20) return send(res, 413, { error: '文件太大' });
      const data = readFileSync(f);
      res.writeHead(200, { 'Content-Type': mimeOf(f), 'Content-Length': data.length, 'Cache-Control': 'max-age=3600' });
      return res.end(data);
    }
    if (path === '/api/browser/tabs' && req.method === 'GET') {
      const cid = String(url.searchParams.get('cid') || '');
      return send(res, 200, await getPcBrowserTabs(cid));
    }
    if (path === '/api/browser/tabs/close' && req.method === 'POST') {
      const b = await readBody(req);
      return send(res, 200, await closePcBrowserTab(String(b.tabCid || b.cid || ''), String(b.tabId || ''), String(b.curCid || b.cid || '')));
    }
    // 电脑实况视频流（MJPEG）：常驻 wincap 连续截屏推帧；网络跟不上时丢旧帧只发最新的，避免越来越延迟
    if (path === '/api/browser/stream/ack' && req.method === 'POST') {
      streamFlows.get(String(url.searchParams.get('sid') || ''))?.ack();
      res.writeHead(204); return res.end();
    }
    if (path === '/api/browser/stream' && req.method === 'GET') {
      if (!existsSync(WINCAP_EXE)) return send(res, 404, { error: 'NO_WINCAP' });
      const clamp = (v, lo, hi, d) => Math.min(hi, Math.max(lo, Number(v) || d));
      const fps = clamp(url.searchParams.get('fps'), 2, 60, 20);
      const width = clamp(url.searchParams.get('w'), 480, 3840, 1280);
      const quality = clamp(url.searchParams.get('q'), 30, 95, 65);
      const p = spawn(WINCAP_EXE, ['stream', String(quality), String(width), String(fps)], { windowsHide: true, stdio: ['ignore', 'pipe', 'pipe'] });
      p.stderr.resume(); // 必须读掉，否则管道塞满后截屏程序会卡住
      res.writeHead(200, { 'Content-Type': 'application/octet-stream', 'Cache-Control': 'no-store' });
      res.socket?.setNoDelay?.(true);
      // 流控：手机每收到一帧回一次 ack（/api/browser/stream/ack），最多 3 帧在途；网慢时只保留最新一帧，避免画面和操控被积压帧拖慢好几秒
      const sid = String(url.searchParams.get('sid') || '');
      const flow = { credits: 3, pending: null };
      const trySend = () => {
        if (!flow.pending || res.writableLength > 0 || (sid && flow.credits <= 0)) return;
        const f = flow.pending; flow.pending = null; if (sid) flow.credits--;
        res.write(f, () => trySend()); lastSent = Date.now();
      };
      flow.ack = () => { flow.credits = Math.min(3, flow.credits + 1); trySend(); };
      if (sid) streamFlows.set(sid, flow);
      req.on('close', () => { if (streamFlows.get(sid) === flow) streamFlows.delete(sid); });
      let buf = Buffer.alloc(0);
      let lastSent = Date.now();
      // 手机网络断了但连接没正常关闭时，帧会一直积压发不出去：15 秒没能发出任何一帧就停掉截图程序
      const stall = setInterval(() => { if (sid && flow.credits <= 0 && Date.now() - lastSent > 3000) flow.credits = 1; trySend(); if (Date.now() - lastSent > 15000) { try { p.kill(); } catch {} try { res.destroy(); } catch {} } }, 5000);
      p.on('exit', () => clearInterval(stall));
      p.on('error', () => { clearInterval(stall); try { res.destroy(); } catch {} });
      p.stdout.on('data', chunk => {
        buf = buf.length ? Buffer.concat([buf, chunk]) : chunk;
        let latest = null;
        while (buf.length >= 4) {
          const n = buf.readUInt32BE(0);
          if (buf.length < 4 + n) break;
          latest = buf.subarray(0, 4 + n);
          buf = buf.subarray(4 + n);
          flow.pending = Buffer.from(latest); // 旧的未发帧直接被最新帧替换
        }
        trySend();
      });
      p.on('exit', () => { try { res.end(); } catch {} });
      p.on('error', () => { try { res.end(); } catch {} });
      req.on('close', () => { try { p.kill(); } catch {} });
      return;
    }
    if (path === '/api/browser/screen' && req.method === 'GET') {
      const r = await captureAntigravityScreen();
      if (!r.ok) return send(res, 404, { error: r.reason || '窗口不可见' });
      res.writeHead(200, { 'Content-Type': 'image/jpeg', 'Content-Length': r.data.length, 'Cache-Control': 'no-store' });
      return res.end(r.data);
    }
    if (path === '/api/browser/activity' && req.method === 'GET') {
      const cid = String(url.searchParams.get('cid') || '');
      return send(res, 200, await getBrowserActivity(cid));
    }
    if (path === '/api/browser/input' && req.method === 'POST') {
      return send(res, 200, await sendAntigravityInput(await readBody(req)));
    }
    if (path === '/api/browser/cursor' && req.method === 'GET') {
      const last = String(url.searchParams.get('last') || '');
      return send(res, 200, await sendAntigravityInput({ action: 'cursor', text: last }));
    }
    if (path === '/api/files/search' && req.method === 'GET') {
      const cid = String(url.searchParams.get('cid') || '');
      return send(res, 200, { files: await searchFiles(String(url.searchParams.get('q') || '').slice(0, 200),
        /^[0-9a-f-]{36}$/.test(cid) ? cid : '', String(url.searchParams.get('project') || '')) });
    }
    if (path === '/api/conversations' && req.method === 'POST') {
      const b = await readBody(req, 2 * 1024 * 1024 * 1024);
      if (!String(b.text || '').trim() && !(Array.isArray(b.attachments) && b.attachments.length)) return send(res, 400, { error: '内容为空' });
      return send(res, 200, { id: await newConversation(String(b.text || ''), b.model || '', b.attachments, b.permissionPreset || '', b.projectId || '', b.mentions, b.orchestratorModel, b.orchestratorExecutorModel) });
    }
    const m = path.match(/^\/api\/conversations\/([0-9a-f-]{36})(?:\/(\w+))?$/);
    if (m) {
      const [, id, action] = m;
      // 实时语音记录（电脑上 Antigravity 实际保存的双方原话）：语音通话界面以它为准，和电脑保持一致
      if (action === 'voicechats' && req.method === 'GET') return send(res, 200, { voiceChats: await getVoiceChats(id) });
      if (!action && req.method === 'GET') {
        const offset = Math.max(0, parseInt(url.searchParams.get('offset') || '0', 10) || 0);
        const limit = Math.max(0, parseInt(url.searchParams.get('limit') || '0', 10) || 0);
        let [c, { steps, model }, live, voiceChats] = await Promise.all([
          getConversationMeta(id),
          getSteps(id, offset, limit),
          limit === 0 ? getAgentLiveState(id).catch(() => ({ queued: [], bgTasks: [], planArtifacts: [] })) : Promise.resolve({ queued: [], bgTasks: [], planArtifacts: [] }),
          limit === 0 ? getVoiceChats(id) : Promise.resolve([]),
        ]);
        // 读到的步数比对话总步数少：中间有超大步骤把结果截断了，按总步数补读。
        // 运行中的对话总步数常常暂时比读得到的多一步，不每次都补读；它下一次增量读取会正好从超大步骤开始，走报错那条路
        const total = Number(c?.steps) || 0;
        if (total > offset + steps.length && (limit === 0 || steps.length < limit)
            && (c?.status === 'idle' || tooBigConvs.has(id))) {
          ({ steps, model } = await getSteps(id, offset, limit, total));
        }
        return send(res, 200, { conversation: c || null, steps, model, queued: live.queued, voiceChats, bgTasks: live.bgTasks, planArtifacts: live.planArtifacts });
      }
      if (action === 'diffs' && req.method === 'GET') {
        return send(res, 200, { files: await getFileChanges(id, String(url.searchParams.get('path') || '')) });
      }
      if (action === 'overview' && req.method === 'GET') {
        return send(res, 200, await getOverview(id));
      }
      if (action === 'taskLog' && req.method === 'GET') {
        const raw = String(url.searchParams.get('taskId') || '').split('/').pop() || '';
        if (!/^task-\d+$/.test(raw)) return send(res, 400, { error: '无效任务 ID' });
        const f = join(process.env.USERPROFILE || '', '.gemini', 'antigravity', 'brain', id, '.system_generated', 'tasks', `${raw}.log`);
        if (!existsSync(f)) return send(res, 200, { log: '' });
        const buf = readFileSync(f);
        const text = (buf.length > 65536 ? buf.subarray(buf.length - 65536) : buf).toString('utf8');
        return send(res, 200, { log: text });
      }
      if (req.method === 'POST') {
        const b = await readBody(req, (action === 'send' || action === 'sendQueued') ? 2 * 1024 * 1024 * 1024 : 64 << 20);
        if (action === 'send') {
          if (!String(b.text || '').trim() && !(Array.isArray(b.attachments) && b.attachments.length)) return send(res, 400, { error: '内容为空' });
          let delivery = String(b.delivery || '');
          if (!delivery) {
            try {
              const cur = await getConversationMeta(id);
              if (cur && cur.status !== 'idle') delivery = 'queue';
            } catch {}
          }
          await sendMessage(id, String(b.text || ''), String(b.model || ''), b.attachments, b.mentions, delivery, b.orchestratorModel, b.orchestratorExecutorModel);
          push({ type: 'changed', ids: [id] });
          return send(res, 200, { ok: true });
        }
        // 停止子代理时连它的后台任务一起停（同电脑端 Antigravity 的 “Stop subagent”）
        if (action === 'cancel') { await cancel(id, /[?&]kill=1/.test(req.url || '')); return send(res, 200, { ok: true }); }
        // 一键停止整棵对话树（含全部子代理，同电脑端 “Stop All Subagents”）
        if (action === 'side' && req.method === 'POST') return send(res, 200, await askSideQuestion(id, b));
        if (action === 'sides') return send(res, 200, { sides: await listSideQuestions(id) });
        if (action === 'deleteSide') return send(res, 200, await deleteSideQuestion(id, String(b.sideId || '')));
        if (action === 'renameSide') return send(res, 200, await renameSideQuestion(id, String(b.sideId || ''), b.title));
        if (action === 'forceStop') {
          const r = await forceStopTree(id);
          push({ type: 'changed', ids: [id] });
          return send(res, 200, { ok: true, stoppedConversationIds: r?.stoppedConversationIds || [] });
        }
        // 计划产物一键“继续执行”（同电脑端 “Proceed with Plan”）
        if (action === 'proceed') {
          const uri = String(b.artifactUri || '').trim();
          if (!uri) return send(res, 400, { error: '缺少 artifactUri' });
          await proceedPlanArtifact(id, uri);
          push({ type: 'changed', ids: [id] });
          return send(res, 200, { ok: true });
        }
        if (action === 'sendQueued') {
          const mid = String(b.messageId || '');
          const text = String(b.text || '');
          // 排队时记下的附件按原文找；带 @ 提及的消息，电脑记录里文字前面会多出 “@名字 ”，去掉再找
          let qKey = `${id}\0${text.trim()}`;
          if (!queuedExtrasByConv.has(qKey)) {
            const bare = text.replace(/^(\s*@\S+\s+)+/, '').trim();
            const k2 = `${id}\0${bare}`;
            if (queuedExtrasByConv.has(k2)) qKey = k2;
            else for (const k of queuedExtrasByConv.keys()) if (k.startsWith(`${id}\0`) && k.length > id.length + 1 && text.trim().endsWith(k.slice(id.length + 1))) { qKey = k; break; }
          }
          const extra = queuedExtrasByConv.get(qKey);
          if (extra) queuedExtrasByConv.delete(qKey);
          if (mid) {
            try { await rpc('DeleteAgentMessage', { recipient: id, messageId: mid }); }
            catch (e) {
              if (/already been delivered|not found/i.test(String(e?.message || ''))) {
                push({ type: 'changed', ids: [id] });
                return send(res, 200, { ok: true });
              }
              throw e;
            }
          }
          const atts = extra?.attachments || (Array.isArray(b.attachments) ? b.attachments : []);
          if (text.trim() || atts.length) {
            await sendMessage(id, text, String(b.model || ''), atts, extra?.mentions || [], 'now', b.orchestratorModel, b.orchestratorExecutorModel);
          }
          push({ type: 'changed', ids: [id] });
          return send(res, 200, { ok: true });
        }
        if (action === 'deleteQueued') {
          const mid = String(b.messageId || '');
          if (mid) await rpc('DeleteAgentMessage', { recipient: id, messageId: mid });
          push({ type: 'changed', ids: [id] });
          return send(res, 200, { ok: true });
        }
        if (action === 'annotate') { await annotate(id, b); push({ type: 'changed', ids: [id] }); return send(res, 200, { ok: true }); }
        if (action === 'delete') {
          await rpc('DeleteCascadeTrajectory', { cascadeId: id });
          log(`已删除对话 ${id}`);
          push({ type: 'changed', ids: [] });
          return send(res, 200, { ok: true });
        }
        if (action === 'respond') { await respond(id, b); return send(res, 200, { ok: true }); }
        if (action === 'revert') {
          const stepIndex = Number(b.stepIndex);
          if (!Number.isInteger(stepIndex) || stepIndex < 0) return send(res, 400, { error: '无效步骤号' });
          const check = await rpc('GetCascadeTrajectorySteps', { cascadeId: id, stepOffset: stepIndex }, 15000);
          const rawTarget = check?.steps?.[0];
          if (!rawTarget || short(rawTarget.type, 'CORTEX_STEP_TYPE_') !== 'user_input') {
            return send(res, 409, { error: '该步骤不是用户消息，请刷新后重试' });
          }
          if (typeof b.expectedText === 'string' && b.expectedText.trim()) {
            const normTarget = normalizeStep(rawTarget, stepIndex);
            if (normTarget.text.trim() && normTarget.text.trim() !== b.expectedText.trim()) {
              return send(res, 409, { error: '消息位置已变化，请刷新后重试' });
            }
          }
          const conversationOnly = b.revertFiles === false || b.conversationOnly === true;
          // RevertToCascadeStep 会保留 stepIndex 这一步本身（只删它后面的）：要撤回这条消息就得回到它的前一步。
          // 第一条消息传 -1，等于清空整个对话。
          await rpc('RevertToCascadeStep', { cascadeId: id, stepIndex: stepIndex - 1, conversationOnly }, 30000);
          push({ type: 'changed', ids: [id] });
          return send(res, 200, { ok: true });
        }
        if (action === 'feedback') {
          const ack = b.vote === 1 ? 'ACKNOWLEDGEMENT_TYPE_ACCEPT'
            : b.vote === -1 ? 'ACKNOWLEDGEMENT_TYPE_REJECT' : 'ACKNOWLEDGEMENT_TYPE_CLEARED';
          try {
            await rpc('RecordInteractiveCascadeFeedback', {
              cascadeId: id, stepIndex: Number(b.stepIndex) || 0, chunkIndex: 0, acknowledgementType: ack,
            });
          } catch (e) { log('反馈上报跳过', e.message); }
          return send(res, 200, { ok: true });
        }
      }
    }
    send(res, 404, { error: 'not found' });
  } catch (e) {
    log('错误', path, e.message);
    send(res, e.status === 503 ? 503 : 500, { error: e.message });
  }
});

// ---------------- 实时语音通话（Antigravity 2.35+：language_server 的 /voice/ws） ----------------
// 手机连 /api/voice/ws，这里核对令牌后把 TCP 原样接到 language_server 的 /voice/ws（不解包音频，几乎不增加延迟）。
// 协议：子协议 jetski-voice-proto，二进制 protobuf；上行 VoiceClientMessage（mic_audio = 16 kHz s16le），
// 下行 VoiceServerMessage（voice_audio = 24 kHz s16le、识别文字、AI 说的文字、打断等）。播放速度由服务端处理。
const VOICE_SPEEDS = [0.75, 1, 1.25, 1.5, 1.75, 2];
const VOICE_FALLBACK = ['Fola', 'Arlo', 'Cleo', 'Finn', 'Gero', 'Lora', 'Neno', 'Olin', 'Tari'].map(name => ({ name, tone: '' }));
let uiMeta = null; // { at, voices: [{name, tone}], models: Map(name -> number) }，从 Antigravity 自己的界面代码里读

/** 极简 protobuf 读取：[{no, wt, val}]，只给解析内嵌的文件描述符用。 */
function pbParse(buf) {
  const out = []; let i = 0;
  const rv = () => { let r = 0, s = 0, c; do { c = buf[i++]; r += (c & 127) * 2 ** s; s += 7; } while (c & 128 && i < buf.length); return r; };
  while (i < buf.length) {
    const tag = rv(), no = Math.floor(tag / 8), wt = tag & 7;
    if (wt === 0) out.push({ no, wt, val: rv() });
    else if (wt === 2) { const l = rv(); out.push({ no, wt, val: buf.subarray(i, i + l) }); i += l; }
    else if (wt === 1) i += 8; else if (wt === 5) i += 4; else break;
  }
  return out;
}

/** 从 language_server 提供的界面脚本里读出：音色列表、模型枚举（名字 → 数字，语音通道要数字）。 */
async function loadUiMeta() {
  if (uiMeta && Date.now() - uiMeta.at < 3600_000) return uiMeta;
  if (!ls) await rpc('GetCascadeModelConfigData', {});
  const meta = { at: Date.now(), voices: [], models: new Map() };
  try {
    const r = await fetch(ls.base + '/main.js', { headers: { 'x-codeium-csrf-token': ls.token } });
    const js = await r.text();
    for (const m of js.matchAll(/\{name:"([A-Z][a-z]{1,15})",tone:"([^"]{1,60})",palette:/g)) {
      if (!meta.voices.some(v => v.name === m[1])) meta.voices.push({ name: m[1], tone: m[2] });
    }
    // 界面里内嵌了 protobuf 文件描述符（base64）；找 codeium_common.proto 里的 enum Model
    for (const m of js.matchAll(/"(C[A-Za-z0-9+/]{400,}={0,2})"/g)) {
      const head = Buffer.from(m[1].slice(0, 200), 'base64').toString('latin1');
      if (!head.includes('codeium_common')) continue;
      const file = pbParse(Buffer.from(m[1], 'base64'));
      for (const e of file.filter(f => f.no === 5)) {           // FileDescriptorProto.enum_type
        const ef = pbParse(e.val);
        if (Buffer.from(ef.find(f => f.no === 1)?.val || []).toString() !== 'Model') continue;
        for (const v of ef.filter(f => f.no === 2)) {            // EnumDescriptorProto.value
          const vf = pbParse(v.val);
          const name = Buffer.from(vf.find(f => f.no === 1)?.val || []).toString();
          const num = vf.find(f => f.no === 2)?.val;
          if (name && typeof num === 'number') meta.models.set(name, num);
        }
      }
      if (meta.models.size) break;
    }
  } catch (e) { log('读取语音/模型信息失败', e.message); }
  if (!meta.voices.length) meta.voices = VOICE_FALLBACK;
  uiMeta = meta;
  return meta;
}

/** 模型枚举名 → 数字；读不到表时按 MODEL_PLACEHOLDER_Mxxx = 1000 + xxx 的规律，再不行给 0（服务端用默认模型）。 */
async function modelNumber(name) {
  if (!name) return 0;
  if (/^\d+$/.test(name)) return Number(name);
  const meta = await loadUiMeta();
  if (meta.models.has(name)) return meta.models.get(name);
  const m = /^MODEL_PLACEHOLDER_M(\d+)$/.exec(name);
  return m ? 1000 + Number(m[1]) : 0;
}

function voiceSettings(st = jetbox) {
  const us = st?.userConfig?.userSettings || {};
  return { voiceName: us.voiceName || '', voiceSpeed: Number(us.voiceSpeed) || 1, voiceVolume: us.voiceVolume ?? 100 };
}

async function voiceConfig() {
  let health = null;
  try {
    if (!ls) await rpc('GetCascadeModelConfigData', {});
    const r = await fetch(ls.base + '/voice/health', { signal: AbortSignal.timeout(5000) });
    health = r.ok ? await r.json() : { ready: false, state: `HTTP ${r.status}` };
  } catch (e) { health = { ready: false, state: e.status === 503 ? 'no_antigravity' : 'unsupported' }; }
  const meta = await loadUiMeta().catch(() => ({ voices: VOICE_FALLBACK }));
  await freshJetbox().catch(() => {});
  // 通话中切换模型要发枚举数字：把当前可选模型的数字一起给手机
  const models = {};
  try { for (const m of (await listModels()).models) if (m.model) models[m.model] = await modelNumber(m.model); } catch {}
  return { available: !!health?.ready, state: health?.state || '', voices: meta.voices, speeds: VOICE_SPEEDS, settings: voiceSettings(), models };
}

async function writeVoiceSettings(b) {
  const st = await freshJetbox();
  const us = { ...(st.userConfig?.userSettings || {}) };
  const meta = await loadUiMeta();
  if (typeof b.voiceName === 'string' && meta.voices.some(v => v.name === b.voiceName)) us.voiceName = b.voiceName;
  if (b.voiceSpeed !== undefined && VOICE_SPEEDS.includes(Number(b.voiceSpeed))) us.voiceSpeed = Number(b.voiceSpeed);
  if (b.voiceVolume !== undefined) us.voiceVolume = Math.max(0, Math.min(100, Math.round(Number(b.voiceVolume) || 0)));
  st.userConfig = { ...(st.userConfig || {}), userSettings: us };
  await rpc('JetboxWriteState', { userConfig: st.userConfig });
  jetbox = st;
  push({ type: 'sync', ...syncInfo(st) });
  return voiceSettings(st);
}

/** 这个对话里的实时语音记录（每次通话一段：开始/结束时间 + 双方说的每句话）。没有语音功能的版本返回空。 */
/**
 * Antigravity 语音服务日志里的事件：voice_asr_fallback = 识别漏了/错了，按 AI 实际听到的内容补记了一句；
 * voice_barge_in = 你在 AI 说话时打断了它。手机靠这个判断哪句是补记的（要放回 AI 回答前面），
 * 哪句是打断时说的（保持原位），不用再按时间猜。读不到日志（别的电脑）时返回 null。
 */
function voiceLogEvents(id) {
  try {
    const p = join(process.env.APPDATA || '', 'Antigravity', 'logs', 'language_server.log');
    const size = statSync(p).size;
    const len = Math.min(size, 6 << 20);
    const buf = Buffer.alloc(len);
    const fd = openSync(p, 'r');
    try { readSync(fd, buf, 0, len, size - len); } finally { closeSync(fd); }
    const year = new Date().getFullYear();
    const out = [];
    const re = /I(\d\d)(\d\d) (\d\d:\d\d:\d\d\.\d{3})\d*[^\n]*?event (voice_asr_fallback|voice_barge_in|voice_activity) map\[conversation_id:([0-9a-f-]{36})([^\n]*)/g;
    for (const m of buf.toString('utf8').matchAll(re)) {
      if (m[5] !== id) continue;
      const heard = Number((m[6].match(/talker_heard_chars:(\d+)/) || [])[1] || 0); // AI 实际听到的内容的字节数
      const turn = Number((m[6].match(/turn_index:(\d+)/) || [])[1] ?? -1); // 你的第几轮话（同一轮里可以停顿好几次）
      const sess = (m[6].match(/session_id:(\S+)/) || [])[1] || ''; // 每次语音会话（重连/再次通话）轮次从头数，要带上会话区分
      out.push({ t: new Date(`${year}-${m[1]}-${m[2]}T${m[3]}`).getTime(), kind: m[4], heard, turn, sess }); // 日志是本地时间
    }
    return out;
  } catch { return null; }
}

/** a 比 b 新（按点分的数字逐段比） */
function newerVer(a, b) {
  const x = String(a).split('.').map(n => parseInt(n) || 0), y = String(b).split('.').map(n => parseInt(n) || 0);
  for (let i = 0; i < Math.max(x.length, y.length); i++) { const d = (x[i] || 0) - (y[i] || 0); if (d) return d > 0; }
  return false;
}

let releaseCache = null; // { at, data }
async function latestRelease(fresh = false) {
  if (!fresh && releaseCache && Date.now() - releaseCache.at < 30 * 60000) return releaseCache.data;
  try {
    const r = await fetch('https://api.github.com/repos/GXGLoveYoimiya/AG-Remote/releases/latest',
      { headers: { 'User-Agent': 'AGRemote', Accept: 'application/vnd.github+json' }, signal: AbortSignal.timeout(15000) });
    if (!r.ok) return releaseCache?.data || null;
    const j = await r.json();
    const apk = (j.assets || []).find(a => /\.apk$/i.test(a.name || ''));
    const pc = (j.assets || []).find(a => /pc.*\.zip$/i.test(a.name || ''));
    const data = { version: String(j.tag_name || '').replace(/^v/i, ''), notes: String(j.body || ''), apk: apk?.browser_download_url || '', pc: pc?.browser_download_url || '' };
    releaseCache = { at: Date.now(), data };
    return data;
  } catch { return releaseCache?.data || null; }
}

async function getVoiceChats(id) {
  try {
    if (!ls) return [];
    const r = await fetch(`${ls.base}/voice/chats?conversation_id=${encodeURIComponent(id)}`,
      { headers: { 'x-codeium-csrf-token': ls.token }, signal: AbortSignal.timeout(5000) });
    if (!r.ok) return [];
    const j = await r.json();
    const ev = voiceLogEvents(id);
    // 补记的那句：日志里的 voice_asr_fallback 事件会在补记后几秒内写出，对应它之前最近的一句你的话
    const lateTimes = new Set();
    if (ev) for (const e of ev.filter(x => x.kind === 'voice_asr_fallback')) {
      // 事件比补记的文字晚几秒到十几秒才写；优先找字节数和“AI 听到的内容”一致的那句，找不到再取之前最近的一句
      let best = null, bestScore = Infinity;
      for (const c of j.chats || []) for (const l of c.lines || []) {
        if (l.role !== 'ROLE_USER') continue;
        const t = Date.parse(l.time || '');
        if (t > e.t + 1000 || e.t - t > 20000) continue;
        const diff = e.heard ? Math.abs(Buffer.byteLength(String(l.text || '').trim()) - e.heard) : 0;
        if (e.heard && diff > 8) continue; // 日志给了字节数就必须对得上，避免标错
        const score = e.t - t;
        if (score < bestScore) { bestScore = score; best = t; }
      }
      if (best) lateTimes.add(best);
    }
    // 轮次看日志里的 voice_activity（说话开始/结束）：某句文字属于它记下之前最近的那次说话所在的轮（会话 + 轮次）
    const acts = (ev || []).filter(x => x.kind === 'voice_activity' && x.turn >= 0);
    const turnOf = t => { let r = null; for (const a of acts) if (a.t <= t + 300) r = `${a.sess}:${a.turn}`; return r; };
    const turnStart = k => acts.find(a => `${a.sess}:${a.turn}` === k)?.t;
    // 补记只说明识别漏了，不说明它在 AI 回答之前：只有这句话开始说的时间早于它前面那句 AI 回答，才算“AI 先听到才回答”
    for (const c of j.chats || []) {
      let lastAi = null;
      for (const l of c.lines || []) {
        const t = Date.parse(l.time || '');
        if (l.role !== 'ROLE_USER') { lastAi = t; continue; }
        if (!lateTimes.has(t)) continue;
        const start = turnStart(turnOf(t));
        if (lastAi == null || start == null || start >= lastAi) lateTimes.delete(t);
      }
    }
    const isLate = l => lateTimes.has(Date.parse(l.time || ''));
    // 补记的那句是 AI 对“你这一整轮话”实际听到的内容；同一轮里先前识别出来的文字就是识别错的版本，用补记的替换掉。
    const superseded = new Set();
    for (const c of j.chats || []) {
      const us = (c.lines || []).filter(l => l.role === 'ROLE_USER');
      for (const L of us) {
        if (!isLate(L)) continue;
        const tl = Date.parse(L.time || ''), turn = turnOf(tl);
        if (turn == null) continue;
        for (const U of us) {
          const tu = Date.parse(U.time || '');
          if (U !== L && !isLate(U) && tu < tl && turnOf(tu) === turn) superseded.add(U);
        }
      }
    }
    return (j.chats || []).filter(c => (c.lines || []).length).map(c => ({
      startedAt: c.startedAt || '', stoppedAt: c.stoppedAt || '', summary: c.summary || '',
      lines: c.lines.filter(l => !superseded.has(l)).map(l => {
        const user = l.role === 'ROLE_USER';
        const o = { user, text: String(l.text || '').trim(), time: l.time || '' };
        if (user && ev) o.late = !!isLate(l);
        return o;
      }).filter(l => l.text),
    }));
  } catch { return []; }
}

/** 手机的 WebSocket 升级请求：/api/voice/ws?conversation_id=&model=&voice=&sample_rate=16000 */
async function handleVoiceUpgrade(req, socket, head) {
  const fail = (code, text) => { try { socket.end(`HTTP/1.1 ${code} ${text}\r\nContent-Length: 0\r\n\r\n`); } catch {} };
  const url = new URL(req.url, 'http://x');
  const dev = deviceOf((req.headers.authorization || '').replace(/^Bearer\s+/i, '') || url.searchParams.get('token'));
  if (!dev) return fail(401, 'Unauthorized');
  try {
    if (!ls) await rpc('GetCascadeModelConfigData', {});
    let conv = url.searchParams.get('conversation_id') || '';
    if (!conv) { // 没有对话就先开一个空对话（和电脑上直接点语音按钮一样）
      const body = { source: 'CORTEX_TRAJECTORY_SOURCE_CASCADE_CLIENT', trajectoryType: 'CORTEX_TRAJECTORY_TYPE_CASCADE' };
      const pid = url.searchParams.get('project_id');
      if (pid) body.projectEnvConfig = { projectId: pid, defaultProjectEnvironment: {} };
      conv = (await rpc('StartCascade', body)).cascadeId;
    }
    const q = new URLSearchParams({ conversation_id: conv, plan_model: String(await modelNumber(url.searchParams.get('model') || '')),
      sample_rate: String(Number(url.searchParams.get('sample_rate')) || 16000) });
    const voice = url.searchParams.get('voice') || voiceSettings().voiceName;
    if (voice) q.set('voice', voice);
    const port = Number(new URL(ls.base).port);
    const up = net.connect(port, '127.0.0.1');
    up.setNoDelay(true); socket.setNoDelay(true);
    up.on('connect', () => {
      up.write([`GET /voice/ws?${q} HTTP/1.1`, `Host: 127.0.0.1:${port}`, 'Upgrade: websocket', 'Connection: Upgrade',
        `Sec-WebSocket-Key: ${req.headers['sec-websocket-key']}`, `Sec-WebSocket-Version: ${req.headers['sec-websocket-version'] || 13}`,
        'Sec-WebSocket-Protocol: jetski-voice-proto', '', ''].join('\r\n'));
      if (head?.length) up.write(head);
      up.pipe(socket); socket.pipe(up);
    });
    const close = () => { up.destroy(); socket.destroy(); };
    up.on('error', close); socket.on('error', close); up.on('close', close); socket.on('close', close);
    deviceSeen.set(deviceId(dev), { at: Date.now(), ip: normIp(socket.remoteAddress || '') });
    log(`语音通话：${dev.name || ''} → 对话 ${conv}`);
    lastVoiceConv.set(dev.token || dev.name || '', conv);
  } catch (e) {
    log('语音通话连接失败', e.message);
    fail(e.status === 503 ? 503 : 502, 'Voice Unavailable');
  }
}

server.on('upgrade', (req, socket, head) => {
  socket.on('error', () => {}); // 握手期间手机断开不让服务崩溃
  if (!allowedRemote(socket.remoteAddress || '')) return socket.destroy();
  let pathname = '';
  try { pathname = new URL(req.url, 'http://x').pathname; } catch {}
  if (pathname === '/api/voice/ws') return handleVoiceUpgrade(req, socket, head).catch(() => { try { socket.destroy(); } catch {} });
  socket.end('HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\n\r\n');
});

server.on('connect', async (req, clientSocket, head) => {
  clientSocket.on('error', () => {}); // 代理连接中途断开不让服务崩溃
  clientSocket.pause();
  clientSocket.setNoDelay(true);
  const ip = clientSocket.remoteAddress || '';
  if (!allowedRemote(ip)) { clientSocket.destroy(); return; }
  if (!proxyAllowed(ip)) { clientSocket.write('HTTP/1.1 407 Proxy Authentication Required\r\n\r\n'); clientSocket.destroy(); return; }
  const raw = String(req.url || '');
  const idx = raw.lastIndexOf(':');
  const host = (idx > 0 ? raw.slice(0, idx) : raw).replace(/^\[|\]$/g, '');
  const port = Number(idx > 0 ? raw.slice(idx + 1) : 443) || 443;
  if (!host || (isLocalHost(host) && port === PORT)) {
    clientSocket.write('HTTP/1.1 403 Forbidden\r\n\r\n');
    clientSocket.destroy();
    return;
  }

  const connectDirect = () => {
    const sock = net.connect(port, host, () => {
      sock.setNoDelay(true);
      clientSocket.write('HTTP/1.1 200 Connection Established\r\n\r\n');
      if (head && head.length) sock.write(head);
      sock.pipe(clientSocket);
      clientSocket.pipe(sock);
      clientSocket.resume();
    });
    sock.on('error', () => { try { clientSocket.write('HTTP/1.1 502 Bad Gateway\r\n\r\n'); } catch {} clientSocket.destroy(); });
    clientSocket.on('error', () => sock.destroy());
    clientSocket.on('close', () => sock.destroy());
    sock.on('close', () => clientSocket.destroy());
  };

  const up = isLocalHost(host) ? null : await getUpstreamProxy();
  if (!up) return connectDirect();

  const targetAddr = host.includes(':') ? `[${host}]:${port}` : `${host}:${port}`;
  let established = false;
  let fellBack = false;
  const fallbackDirect = () => {
    if (established || fellBack || clientSocket.destroyed) return;
    fellBack = true;
    connectDirect();
  };

  const sock = net.connect(up.port, up.host, () => {
    sock.setNoDelay(true);
    sock.write(`CONNECT ${targetAddr} HTTP/1.1\r\nHost: ${targetAddr}\r\nProxy-Connection: keep-alive\r\n\r\n`);
  });
  let buf = Buffer.alloc(0);
  const onData = chunk => {
    buf = Buffer.concat([buf, chunk]);
    const end = buf.indexOf('\r\n\r\n');
    if (end < 0) return;
    sock.off('data', onData);
    const statusLine = buf.subarray(0, end).toString('latin1').split('\r\n')[0] || '';
    if (!/ 200\b/.test(statusLine)) {
      sock.destroy();
      fallbackDirect();
      return;
    }
    established = true;
    clientSocket.write('HTTP/1.1 200 Connection Established\r\n\r\n');
    const rest = buf.subarray(end + 4);
    if (rest.length) clientSocket.write(rest);
    if (head && head.length) sock.write(head);
    sock.pipe(clientSocket);
    clientSocket.pipe(sock);
    clientSocket.resume();
  };
  sock.on('data', onData);
  sock.on('error', () => {
    if (!established) { fallbackDirect(); return; }
    clientSocket.destroy();
  });
  clientSocket.on('error', () => sock.destroy());
  clientSocket.on('close', () => sock.destroy());
  sock.on('close', () => {
    if (!established && !fellBack) { fallbackDirect(); return; }
    if (established) clientSocket.destroy();
  });
});

watchJetbox();
// 端口被占（通常是已经有一个 AG Remote 在跑）：退出码 3，守护脚本看到 3 就不再反复重启
server.on('error', e => {
  if (e.code === 'EADDRINUSE') { log(`端口 ${PORT} 已被占用，可能已经有一个 AG Remote 在运行，本次退出`); process.exit(3); }
  if (e.code === 'EACCES') {
    // Windows 的 WinNAT/Hyper-V 开机时会随机保留一段端口，正好盖住本端口时监听会被拒绝；
    // 进程不退出（避免守护脚本 3 秒一次刷日志），每 30 秒重试，保留解除后自动恢复
    if (!listenRetrying) log(`端口 ${PORT} 被 Windows 保留（可用 netsh interface ipv4 show excludedportrange protocol=tcp 查看），每 30 秒重试一次`);
    listenRetrying = true;
    setTimeout(startListen, 30 * 1000);
    return;
  }
  throw e;
});
process.on('uncaughtException', e => log('未处理的异常（已忽略，服务继续运行）：', e?.stack || e));
process.on('unhandledRejection', e => log('未处理的异常（已忽略，服务继续运行）：', e?.stack || e));

// 实时推送的独立心跳：手机 20 秒收不到任何数据就当断线重连，而常规推送要等查询 Antigravity，
// 查询卡住时会超过 20 秒，所以每 10 秒单独发一行注释保活，不依赖业务轮询
setInterval(() => {
  for (const c of clients) { try { c.write(': ping\n\n'); } catch {} }
}, 10000).unref();

// 每 10 分钟清理一次：排队消息的附件超过 30 分钟没被用掉就丢掉；每个对话的发送设置最多留最近 300 个
setInterval(() => {
  const now = Date.now();
  for (const [k, v] of queuedExtrasByConv) if (now - v.at > 30 * 60 * 1000) queuedExtrasByConv.delete(k);
  while (lastUserConfigByConv.size > 300) lastUserConfigByConv.delete(lastUserConfigByConv.keys().next().value);
}, 10 * 60 * 1000).unref();

server.requestTimeout = 0; // 允许大文件流式上传长时间运行而不被 5 分钟默认超时掐断
let listenRetrying = false;
function startListen() { server.listen(PORT, '0.0.0.0'); }
server.on('listening', () => {
  listenRetrying = false;
  log(`AG Remote 已启动，端口 ${PORT}`);
  log(`配对码：${config.pairCode}（也写在 data\\pairing-code.txt）`);
  log(`配对页（只能在这台电脑上打开）：http://127.0.0.1:${PORT}/pair`);
});
startListen();
