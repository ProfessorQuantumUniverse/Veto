// Renders the launch film into docs/launch/.
//   node website/film/render.mjs
// Needs Chrome, ffmpeg and Python with numpy. CHROME=/path/to/chrome overrides the default.
import { spawn, spawnSync } from 'node:child_process';
import http from 'node:http';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const here = path.dirname(fileURLToPath(import.meta.url)), root = path.resolve(here, '../..'), out = path.join(root, 'docs/launch');
const FPS = 60, WORKERS = 6, POSTER = 39;
const CHROME = process.env.CHROME || (process.platform === 'win32' ? 'C:/Program Files/Google/Chrome/Application/chrome.exe' : process.platform === 'darwin' ? '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome' : 'google-chrome');
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'veto-film-'));
const types = { html: 'text/html', js: 'text/javascript', webp: 'image/webp', woff2: 'font/woff2' };
const server = await new Promise(r => { const s = http.createServer((q, a) => {
  const f = path.join(root, decodeURIComponent(q.url.split('?')[0]));
  if (!f.startsWith(root) || !fs.existsSync(f)) { a.writeHead(404); return a.end(); }
  a.writeHead(200, { 'content-type': types[f.split('.').pop()] || 'application/octet-stream' }); fs.createReadStream(f).pipe(a);
}).listen(0, '127.0.0.1', () => r(s)); });
const url = `http://127.0.0.1:${server.address().port}/website/film/index.html#render`;

async function open(k) {
  const p = spawn(CHROME, ['--headless=new', '--remote-debugging-port=0', `--user-data-dir=${path.join(tmp, 'p' + k)}`, '--no-first-run', '--hide-scrollbars', '--ignore-gpu-blocklist', '--force-color-profile=srgb', 'about:blank'], { stdio: ['ignore', 'ignore', 'pipe'] });
  const ws = await new Promise((r, j) => { let b = ''; p.on('error', j); p.stderr.on('data', d => { b += d; const m = b.match(/ws:\/\/\S+/); if (m) r(m[0]); }); });
  const tab = await (await fetch(`http://127.0.0.1:${new URL(ws).port}/json/new?about:blank`, { method: 'PUT' })).json();
  const s = new WebSocket(tab.webSocketDebuggerUrl); await new Promise(r => { s.onopen = r; });
  let id = 0; const wait = new Map(); s.onmessage = e => { const d = JSON.parse(e.data), w = wait.get(d.id); if (w) { wait.delete(d.id); d.error ? w[1](new Error(d.error.message)) : w[0](d.result); } };
  const send = (method, params = {}) => new Promise((r, j) => { wait.set(++id, [r, j]); s.send(JSON.stringify({ id, method, params })); });
  const run = async x => { const r = await send('Runtime.evaluate', { expression: x, awaitPromise: true, returnByValue: true }); if (r.exceptionDetails) throw new Error(r.exceptionDetails.exception?.description); return r.result.value; };
  await send('Emulation.setDeviceMetricsOverride', { width: 1920, height: 1080, deviceScaleFactor: 1, mobile: false });
  await send('Page.enable'); await send('Page.navigate', { url });
  while (!await run('!!window.seek')) await new Promise(r => setTimeout(r, 100));
  await run('window.ready');
  return { run, close: () => p.kill(), async frame(t, file) {
    await run(`new Promise(r => requestAnimationFrame(() => { seek(${t}); requestAnimationFrame(r); }))`);
    const { data } = await send('Page.captureScreenshot', { format: 'jpeg', quality: 97 }); fs.writeFileSync(file, Buffer.from(data, 'base64'));
  } };
}
const sh = (cmd, args) => { const r = spawnSync(cmd, args, { stdio: ['ignore', 'inherit', 'inherit'] }); if (r.status) throw new Error(`${cmd} failed`); };

const pages = await Promise.all(Array.from({ length: WORKERS }, (_, k) => open(k)));
const total = Math.round(await pages[0].run('LENGTH') * FPS); let next = 0;
await Promise.all(pages.map(async p => { while (next < total) { const i = next++; await p.frame(i / FPS, path.join(tmp, `f${String(i).padStart(5, '0')}.jpg`)); } }));
await pages[0].frame(POSTER, path.join(tmp, 'poster.jpg'));
pages.forEach(p => p.close()); server.close();

const wav = path.join(tmp, 'music.wav'); sh(process.env.PYTHON || 'python', [path.join(here, 'music.py'), wav]);
fs.mkdirSync(out, { recursive: true });
sh('ffmpeg', ['-v', 'error', '-y', '-framerate', String(FPS), '-i', path.join(tmp, 'f%05d.jpg'), '-i', wav,
  '-vf', 'scale=in_range=pc:out_range=tv:in_color_matrix=bt601:out_color_matrix=bt709:flags=accurate_rnd+full_chroma_int,format=yuv420p', '-c:v', 'libx264', '-preset', 'slow', '-crf', '19', '-colorspace', 'bt709', '-color_primaries', 'bt709', '-color_trc', 'bt709',
  '-af', 'loudnorm=I=-16:TP=-1.5:LRA=11', '-ar', '48000', '-c:a', 'aac', '-b:a', '192k', '-shortest', '-movflags', '+faststart', path.join(out, 'veto-launch.mp4')]);
sh('ffmpeg', ['-v', 'error', '-y', '-i', path.join(tmp, 'poster.jpg'), '-q:v', '3', path.join(out, 'poster.jpg')]);
await new Promise(r => setTimeout(r, 800));
try { fs.rmSync(tmp, { recursive: true, force: true }); } catch { console.log('Temporary files are still in', tmp); }
console.log(`Done: ${total} frames.`);
process.exit();
