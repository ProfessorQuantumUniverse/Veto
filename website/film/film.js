// The launch film. Every frame is a pure function of time: window.seek(seconds) draws it.
// 96 bpm, so one beat is 0.625 s and one bar 2.5 s. music.py uses the same cue times.
import { createRing, SCENES, SEATS, C, put, seat, file, seatAngle, live, votesFor } from '../../docs/assets/ring.js';

export const LENGTH = 42.5;
const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
const span = (a, b, t) => clamp((t - a) / (b - a));
const inOut = t => t < .5 ? 8 * t ** 4 : 1 - 8 * (1 - t) ** 4;
const out = t => 1 - (1 - t) ** 4;
const lerp = (a, b, t) => a + (b - a) * t;

// ---- two scenes that only the film needs
function far(o, i) { const a = seatAngle(i), j = (i * 37 % 72) / 72; put(o, i, Math.sin(a) * (5.5 + j), Math.cos(a) * (5.5 + j), 1 + j, j * 4, j * 3, -a + 2, .0315, .13, .07, 1.1, C.indigo); }
SCENES.lone = { k: 1, shadow: .62, draw(o, p) {
  const drop = out(span(0, .3, p));
  for (let i = 0; i < SEATS; i++) far(o, i);
  // One single engine joins the file.
  const one = out(span(.62, .8, p));
  seat(o, 63, seatAngle(63), { r: lerp(5.5, .87, one), z: (1 - one) * .8, col: C.indigo });
  file(o, 0, lerp(1.6, .04, drop), lerp(1.5, 1.15, drop), C.white, C.indigo);
  return [-.42, .34 - p * .1, (1 - drop) * .5];
} };
SCENES.gather = { k: 1, shadow: .62, draw(o, p) {
  for (let i = 0; i < SEATS; i++) seat(o, i, seatAngle(i), { col: C.indigo });
  file(o, 0, .04, 1.15, C.white, C.indigo);
  return [-.42 - p * .1, .24 - p * .2, p * -.25];
} };

// ---- timeline: when a scene starts, how long the blocks travel, its field and the stage it stands on
const CUES = [
  { at: 0, go: 0, name: 'lone', bg: '#101218', ink: '#F1EFFA', stage: [1010, 130, 820, 820], p: t => span(0, 3.9, t) },
  { at: 3.75, go: 1.5, name: 'gather', bg: null, ink: '#F1EFFA', stage: [1010, 130, 820, 820], p: t => span(3.75, 7.5, t) },
  { at: 6.4, go: 1.4, name: 'deliberate', bg: '#0B0D12', ink: '#F1EFFA', stage: [460, 300, 1000, 760], p: t => span(6.2, 12, t) },
  { at: 11.2, go: 1.3, name: 'verdict', bg: '#1D1F2B', ink: '#F1EFFA', stage: [460, 40, 1000, 1000], p: () => 0 },
  { at: 19.4, go: 1.3, name: 'wall', bg: '#101218', ink: '#F1EFFA', stage: [1030, 110, 860, 860], p: t => lerp(.1, 1, span(20.2, 23.2, t)) },
  { at: 22.9, go: 1.3, name: 'phone', bg: '#171A45', ink: '#F1EFFA', stage: [1130, 90, 780, 900], p: t => { const s = span(24.1, 28.4, t); return (Math.floor(s * 2.999) + inOut(clamp((s * 2.999 % 1) * 2.2 - 1.2))) / 3; } },
  { at: 28.1, go: 1.3, name: 'line', bg: '#0B0D12', ink: '#F1EFFA', stage: [110, 400, 1700, 340], p: t => span(29.2, 32.8, t) },
  { at: 33.1, go: 1.4, name: 'close', bg: '#171A45', ink: '#F1EFFA', stage: [410, 0, 1100, 1080], p: t => inOut(span(33.6, 36.4, t)) },
];
// ---- words: [scene, in, out, text, style, small?]
const WORDS = [
  ['lone', .5, 2.3, 'A new app.', 'left:120px;top:380px'], ['lone', 1.0, 2.3, 'Is it okay?', 'left:120px;top:530px'],
  ['lone', 2.65, 3.95, 'Ask one engine?', 'left:120px;top:455px;font-size:112px'],
  ['lone', 4.35, 99, 'VirusTotal', 'left:120px;top:380px'], ['lone', 4.6, 99, 'asks 70.', 'left:120px;top:530px'],
  ['deliberate', 7.3, 99, '70 engines vote.', 'top:96px;font-size:118px', 'c'],
  ['verdict', 12.75, 14.85, 'No vetoes.', 'top:462px;font-size:98px', 'c'], ['verdict', 13.0, 14.85, '67 engines had no objection.', 'top:578px;font-size:32px', 'c s'],
  ['verdict', 15.0, 17.35, 'One veto.', 'top:462px;font-size:98px', 'c'], ['verdict', 15.35, 17.35, 'Could be a false alarm.', 'top:578px;font-size:32px', 'c s'],
  ['verdict', 17.5, 99, '41 vetoes.', 'top:462px;font-size:98px', 'c'], ['verdict', 17.9, 99, 'Best not to open this.', 'top:578px;font-size:32px', 'c s'],
  ['wall', 20.2, 99, 'The full report,', 'left:120px;top:390px;font-size:128px'], ['wall', 20.5, 99, 'in plain words.', 'left:120px;top:520px;font-size:128px'],
  ['phone', 23.8, 99, 'An open source', 'left:120px;top:250px;font-size:128px'], ['phone', 24.4, 99, 'VirusTotal client', 'left:120px;top:385px;font-size:128px'], ['phone', 25.0, 99, 'for Android.', 'left:120px;top:520px;font-size:128px'],
  ['phone', 25.7, 99, 'For links, files and installed apps,', 'left:126px;top:730px', 's'], ['phone', 25.9, 99, 'with your own free key.', 'left:126px;top:794px', 's'],
  ['line', 29.0, 99, 'Nobody in between.', 'left:120px;top:140px'],
  ['line', 29.7, 99, 'Your phone', 'left:120px;top:810px', 's'], ['line', 31.9, 99, 'virustotal.com', 'right:120px;top:810px', 's'],
  ['close', 36.2, 99, 'Veto', 'top:404px;font-size:190px', 'c'], ['close', 36.7, 99, 'VirusTotal client for Android', 'top:626px;font-size:38px', 'c s'],
  ['close', 37.8, 99, 'Free and open source', 'top:690px;font-size:32px', 'c s'],
];

const fields = {}, words = [];
for (const c of CUES) {
  const s = document.createElement('div'); s.dataset.scene = c.name; s.innerHTML = '<div data-stage></div>';
  const [x, y, w, h] = c.stage; s.style.cssText = `left:${x}px;top:${y}px;width:${w}px;height:${h}px`; document.body.append(s);
  if (c.bg) {
    const f = document.createElement('div'), t = document.createElement('div'); f.className = 'field'; t.className = 'words'; f.style.background = c.bg; t.style.color = c.ink;
    document.body.append(f, t); fields[c.name] = { f, t, c };
  }
}
for (const [scene, a, b, text, css, cls = ''] of WORDS) {
  const e = document.createElement('div'); e.className = 't ' + cls; e.style.cssText = css;
  e.innerHTML = text.split(' ').map(w => `<i><b>${w}</b></i>`).join(' '); fields[scene].t.append(e); words.push({ e, a, b, parts: [...e.querySelectorAll('b')] });
}
fields.close.t.insertAdjacentHTML('beforeend', '<svg id="logo" viewBox="7 6 34 40"><path fill="#fff" fill-rule="evenodd" d="M24 7.5 38 12.8q1.5.6 1.5 2.2v10.6C39.5 34.5 33 40.5 24 44 15 40.5 8.5 34.5 8.5 25.6V15q0-1.6 1.5-2.2ZM20.8 31.9 14.4 25.5l2.300-2.300 4.100 4.100L31.700 16.400l2.300 2.300Z"/></svg>');

const shots = ['dashboard', 'detailed', 'settings', 'saved'].map(n => `../../docs/assets/screens/${n}.webp`);
const ring = createRing(document.getElementById('ring'), { manual: true, ratio: 2, screens: shots });
const tag = document.getElementById('tag'), logo = document.getElementById('logo');
const NAMES = 'Acronis,AhnLab-V3,Alibaba,AliCloud,ALYac,Antiy-AVL,APEX,Arcabit,Arctic Wolf,Avast,AVG,Avira,Baidu,BitDefender,BitDefenderFalx,Bkav,CAT-QuickHeal,ClamAV,CMC,CrowdStrike,CTX,Cylance,Cynet,DeepInstinct,DrWeb,Elastic,Emsisoft,eScan,ESET-NOD32,Fortinet,GData,Google,Gridinsoft,Huorong,Ikarus,Jiangmin,K7AntiVirus,K7GW,Kaspersky,Kingsoft'.split(',');

// ---- votes: a spring in closed form, so any frame can be drawn on its own
const spring = t => t <= 0 ? 0 : 1 - Math.exp(-8.5 * t) * (Math.cos(13.7 * t) + .62 * Math.sin(13.7 * t));
const one = votesFor(1, 0, 5), many = votesFor(41, 0, 5), none = votesFor(0, 0, 5);
function vote(t) {
  live.votes = t < 15 ? none : t < 17.5 ? one : many;
  for (let i = 0; i < SEATS; i++) {
    const from = one[i] === 'veto' ? 15 : many[i] === 'veto' ? 17.5 + ((i * 29 + 11) % SEATS) / SEATS * .4 : 99;
    live.lift[i] = spring(t - from);
  }
}

window.LENGTH = LENGTH;
window.ready = Promise.all([document.fonts.load('640 100px "Work Sans"'), document.fonts.load('420 50px "Work Sans"'), ...shots.map(s => { const i = new Image(); i.src = s; return i.decode(); })]).then(() => new Promise(r => setTimeout(r, 500)));
window.seek = time => {
  let k = 0; while (k < CUES.length - 1 && CUES[k + 1].at <= time) k++;
  const cur = CUES[k], prev = CUES[k - 1], t = cur.go ? span(cur.at, cur.at + cur.go, time) : 1;
  vote(time);
  const progress = Object.fromEntries(CUES.map(c => [c.name, c.p(time)]));
  // The council's light starts at the back and moves about one seat per eighth note.
  const T = (time - 7.4) * .95 + 1;
  ring.frame(prev && t < 1 ? { from: prev.name, to: cur.name, t, time: T, progress } : { from: cur.name, time: T, progress });

  // A new field rises like the next chapter of the website.
  for (const { f, t: w, c } of Object.values(fields)) {
    const u = c.go ? inOut(span(c.at, c.at + c.go, time)) : 1, later = Object.values(fields).find(x => x.c.at > c.at)?.c;
    const gone = later ? inOut(span(later.at, later.at + later.go, time)) : 0;
    f.style.clipPath = `inset(${(1 - u) * 100}% 0 0 0)`; w.style.clipPath = `inset(${(1 - u) * 100}% 0 ${gone * 100}% 0)`;
    f.style.visibility = w.style.visibility = u > 0 && gone < 1 ? 'visible' : 'hidden';
  }
  for (const { e, a, b, parts } of words) {
    e.style.visibility = time >= a && time < b + .3 ? 'visible' : 'hidden';
    parts.forEach((p, i) => { const u = out(span(a + i * .07, a + i * .07 + .55, time)), v = span(b, b + .28, time) ** 2; p.style.transform = `translateY(${(1 - u) * 125 - v * 125}%)`; });
  }
  const l = out(span(35.9, 36.6, time)); logo.style.opacity = l; logo.style.transform = `translateY(${(1 - l) * 40}px)`;
  const q = ring.tip(), on = span(7.7, 7.95, time) * (1 - span(10.95, 11.15, time)); tag.style.opacity = on;
  if (on) { tag.textContent = NAMES[live.lit] || ''; tag.style.transform = `translate(${q.x}px,${q.y - 6}px) translate(-50%,-100%)`; }
};
window.ready.then(() => { if (!location.hash) { const s = performance.now(); (function go() { window.seek(((performance.now() - s) / 1000) % LENGTH); requestAnimationFrame(go); })(); } });
