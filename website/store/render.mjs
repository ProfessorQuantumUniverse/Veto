// Renders the store pictures into fastlane/metadata/android/en-US/images/.
//   node website/store/render.mjs
// Sources are docs/store/screenshots/*.png, texts are in index.html. Needs Chrome, CHROME=/path/to/chrome overrides the default.
import { spawn } from 'node:child_process';
import http from 'node:http';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..'), out = path.join(root, 'fastlane/metadata/android/en-US/images');
const CHROME = process.env.CHROME || (process.platform === 'win32' ? 'C:/Program Files/Google/Chrome/Application/chrome.exe' : process.platform === 'darwin' ? '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome' : 'google-chrome');
const tmp = fs.mkdtempSync(path.join(os.tmpdir(), 'veto-store-'));
const types = { html: 'text/html', js: 'text/javascript', png: 'image/png', woff2: 'font/woff2' };
const server = await new Promise(r => { const s = http.createServer((q, a) => {
  const f = path.join(root, decodeURIComponent(q.url.split('?')[0]));
  if (!f.startsWith(root) || !fs.existsSync(f)) { a.writeHead(404); return a.end(); }
  a.writeHead(200, { 'content-type': types[f.split('.').pop()] || 'application/octet-stream' }); fs.createReadStream(f).pipe(a);
}).listen(0, '127.0.0.1', () => r(s)); });

const chrome = spawn(CHROME, ['--headless=new', '--remote-debugging-port=0', `--user-data-dir=${tmp}`, '--no-first-run', '--hide-scrollbars', '--ignore-gpu-blocklist', '--force-color-profile=srgb', 'about:blank'], { stdio: ['ignore', 'ignore', 'pipe'] });
const ws = await new Promise((r, j) => { let b = ''; chrome.on('error', j); chrome.stderr.on('data', d => { b += d; const m = b.match(/ws:\/\/\S+/); if (m) r(m[0]); }); });
async function picture(name, width, height, file) {
  const tab = await (await fetch(`http://127.0.0.1:${new URL(ws).port}/json/new?about:blank`, { method: 'PUT' })).json();
  const s = new WebSocket(tab.webSocketDebuggerUrl); await new Promise(r => { s.onopen = r; });
  let id = 0; const wait = new Map(); s.onmessage = e => { const d = JSON.parse(e.data), w = wait.get(d.id); if (w) { wait.delete(d.id); d.error ? w[1](new Error(d.error.message)) : w[0](d.result); } };
  const send = (method, params = {}) => new Promise((r, j) => { wait.set(++id, [r, j]); s.send(JSON.stringify({ id, method, params })); });
  const run = async x => { const r = await send('Runtime.evaluate', { expression: x, awaitPromise: true, returnByValue: true }); if (r.exceptionDetails) throw new Error(r.exceptionDetails.exception?.description); return r.result.value; };
  await send('Emulation.setDeviceMetricsOverride', { width, height, deviceScaleFactor: 1, mobile: false });
  await send('Page.enable'); await send('Page.navigate', { url: `http://127.0.0.1:${server.address().port}/website/store/index.html#${name}` });
  for (let i = 0; !await run('!!window.ready'); i++) { if (i > 150) throw new Error(`Picture ${name} did not load`); await new Promise(r => setTimeout(r, 100)); }
  await run('new Promise(r => requestAnimationFrame(() => { draw(); requestAnimationFrame(r); }))');
  const { data } = await send('Page.captureScreenshot', { format: 'png' }); fs.writeFileSync(path.join(out, file), Buffer.from(data, 'base64'));
  const count = await run('COUNT'); s.close(); return count;
}

try {
  fs.mkdirSync(path.join(out, 'phoneScreenshots'), { recursive: true });
  const count = await picture('feature', 1024, 500, 'featureGraphic.png');
  for (let i = 1; i <= count; i++) await picture(i, 1080, 2160, `phoneScreenshots/${i}.png`);
  console.log(`Done: feature graphic and ${count} screenshots.`);
} finally { chrome.kill(); server.close(); }
await new Promise(r => setTimeout(r, 800));
try { fs.rmSync(tmp, { recursive: true, force: true }); } catch { console.log('Temporary files are still in', tmp); }
process.exit();
