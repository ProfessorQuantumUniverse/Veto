import { createRing, votesFor, SEATS } from './ring.js';

const $ = (s, r = document) => r.querySelector(s), $$ = (s, r = document) => [...r.querySelectorAll(s)];

// Real engine names in alphabetical order, as in the app's demo reports.
const ENGINES = ('Acronis,AhnLab-V3,Alibaba,AliCloud,ALYac,Antiy-AVL,APEX,Arcabit,Arctic Wolf,Avast,AVG,Avira,Baidu,BitDefender,BitDefenderFalx,Bkav,' +
  'CAT-QuickHeal,ClamAV,CMC,CrowdStrike,CTX,Cylance,Cynet,DeepInstinct,DrWeb,Elastic,Emsisoft,eScan,ESET-NOD32,Fortinet,GData,Google,Gridinsoft,Huorong,' +
  'Ikarus,Jiangmin,K7AntiVirus,K7GW,Kaspersky,Kingsoft,Lionic,Malwarebytes,MaxSecure,McAfee,Microsoft,NANO-Antivirus,Palo Alto,Panda,QuickHeal,Rising,' +
  'Sangfor,SecureAge,SentinelOne,Skyhigh,Sophos,SUPERAntiSpyware,Symantec,TACHYON,Tencent,Trapmine,Trellix,TrendMicro,TrendMicro-HouseCall,Trustlook,' +
  'Varist,VBA32,VIPRE,VirIT,ViRobot,Webroot,Xcitium,Zillya').split(',');

const canvas = $('#ring'), page = document.body.dataset.page === 'guide';

// ---------------------------------------------------------------- verdict
const CASES = {
  none: { votes: votesFor(0, 0, 5), title: 'No vetoes.', text: '67 engines had no objection.' },
  one: { votes: votesFor(1, 0, 5), title: 'One veto.', text: '66 of 67 had no objection. This can be a false alarm.' },
  many: { votes: votesFor(41, 0, 5), title: '41 vetoes.', text: 'Best not to open this.' },
  doubt: { votes: votesFor(0, 2, 5), title: 'Some doubts.', text: '2 engines found something suspicious.' },
};
const SAYS = { clear: 'No objection', veto: 'Veto', doubt: 'Suspicious', abstained: 'Abstained' };
const dial = $('#dial'); let current = 'none', ring = null, act = -1;

function show(key) {
  current = key; const c = CASES[key];
  ring?.vote(c.votes);
  $$('[data-case]').forEach(b => b.setAttribute('aria-pressed', b.dataset.case === key));
  if (dial) { read(-1); drawFlat(c.votes); }
}
function read(i) {
  ring?.hover(i); act = i;
  const c = CASES[current], v = i < 0 ? null : c.votes[i];
  $('#dial-title').textContent = i < 0 ? c.title : ENGINES[i];
  $('#dial-text').textContent = i < 0 ? c.text : SAYS[v];
  dial.dataset.vote = v || '';
  dial.setAttribute('aria-valuenow', Math.max(0, i) + 1);
  dial.setAttribute('aria-valuetext', i < 0 ? `${c.title} ${c.text}` : `${ENGINES[i]}: ${SAYS[v]}`);
}
if (dial) {
  let back; const later = () => { clearTimeout(back); back = setTimeout(() => read(-1), 900); };
  dial.addEventListener('pointermove', e => {
    const b = dial.getBoundingClientRect(), x = e.clientX - b.left - b.width / 2, y = b.top + b.height / 2 - e.clientY, r = Math.hypot(x, y) / (b.width / 2);
    if (r < .5 || r > 1.12) { if (act >= 0) later(); return; }
    clearTimeout(back); const i = Math.floor(((Math.atan2(x, y) + Math.PI * 2) % (Math.PI * 2)) / (Math.PI * 2) * SEATS) % SEATS;
    if (i !== act) read(i);
  });
  dial.addEventListener('pointerleave', later);
  dial.addEventListener('blur', () => read(-1));
  dial.addEventListener('keydown', e => {
    const d = { ArrowRight: 1, ArrowUp: 1, ArrowLeft: -1, ArrowDown: -1 }[e.key];
    if (d) { e.preventDefault(); clearTimeout(back); read(act < 0 ? (d > 0 ? 0 : SEATS - 1) : (act + d + SEATS) % SEATS); }
    else if (e.key === 'Home') { e.preventDefault(); read(0); } else if (e.key === 'End') { e.preventDefault(); read(SEATS - 1); } else if (e.key === 'Escape') read(-1);
  });
  $$('[data-case]').forEach(b => b.addEventListener('click', () => show(b.dataset.case)));
}

// ---------------------------------------------------------------- flat ring (no WebGL, and reading progress)
function segments(votes, r0 = 74, r1 = 98) {
  const g = document.createElementNS('http://www.w3.org/2000/svg', 'g'), n = votes.length, gap = .012;
  votes.forEach((v, i) => {
    const o = v === 'veto' ? 8 : v === 'doubt' ? 4 : 0, a = i / n * Math.PI * 2 + gap, b = (i + 1) / n * Math.PI * 2 - gap;
    const pt = (r, t) => `${((r + o) * Math.sin(t)).toFixed(2)} ${(-(r + o) * Math.cos(t)).toFixed(2)}`;
    const p = document.createElementNS('http://www.w3.org/2000/svg', 'path');
    p.setAttribute('d', `M${pt(r0, a)}L${pt(r1, a)}L${pt(r1, b)}L${pt(r0, b)}Z`); p.setAttribute('class', v); g.append(p);
  });
  return g;
}
function drawFlat(votes) { const s = $('#dial-flat'); if (s && !ring) s.replaceChildren(segments(votes)); }

// ---------------------------------------------------------------- start the ring
const steps = $$('#submit li'), shots = $$('#phone li'), tag = $('#tag');
let auto = '', name = -1;
function onFrame({ scene, p, lit, t }) {
  if (page) return;
  const s = p.submit < .3 ? 0 : p.submit < .58 ? 1 : 2; steps.forEach((el, i) => el.classList.toggle('on', i === s));
  const n = Math.round(p.phone * (shots.length - 1)); shots.forEach((el, i) => el.classList.toggle('on', i === n));
  const want = p.verdict < .3 ? 'none' : p.verdict < .66 ? 'one' : 'many';
  if (want !== auto) { auto = want; show(want); }
  if (tag) {
    const on = scene === 'deliberate' && ring?.tip(); tag.classList.toggle('on', !!on);
    if (on) { const q = ring.tip(); tag.style.transform = `translate(${q.x.toFixed(1)}px,${q.y.toFixed(1)}px) translate(-50%,-100%)`; if (lit !== name) { name = lit; tag.textContent = ENGINES[lit]; } }
  }
}
if (canvas) {
  ring = createRing(canvas, { page, onFrame, screens: $$('#phone img').map(i => i.dataset.src || i.src) });
  document.documentElement.classList.toggle('gl', !!ring);
  if (!ring) {
    canvas.remove();
    // Without WebGL2 every chapter still gets its ring, just a flat one.
    $$('[data-scene]').filter(s => !['verdict', 'phone', 'line', 'rail'].includes(s.dataset.scene)).forEach(s => {
      const v = document.createElementNS('http://www.w3.org/2000/svg', 'svg'), votes = votesFor(0, 0, 0); v.setAttribute('viewBox', '-110 -110 220 220'); v.setAttribute('class', 'flat'); v.setAttribute('aria-hidden', 'true');
      if (['hero', 'onev'].includes(s.dataset.scene)) votes[63] = 'veto';
      v.append(segments(votes)); $('[data-stage]', s)?.append(v);
    });
    $$('#phone img[data-src]').forEach(i => { i.src = i.dataset.src; }); }
}
if (dial) show('none');

// ---------------------------------------------------------------- guide: table of contents with a progress ring
const dialSmall = $('#progress');
if (dialSmall) {
  const links = $$('#toc a'), heads = links.map(a => document.getElementById(a.hash.slice(1))), body = $('article');
  const n = 72; dialSmall.append(segments(new Array(n).fill('open'))); const seg = $$('path', dialSmall);
  const run = () => {
    const b = body.getBoundingClientRect(), p = Math.min(1, Math.max(0, (innerHeight * .6 - b.top) / b.height));
    seg.forEach((s, i) => s.setAttribute('class', i < p * n ? 'clear' : 'open'));
    let k = 0; heads.forEach((h, i) => { if (h && h.getBoundingClientRect().top < innerHeight * .35) k = i; });
    links.forEach((a, i) => i === k ? a.setAttribute('aria-current', 'true') : a.removeAttribute('aria-current'));
  };
  addEventListener('scroll', run, { passive: true }); addEventListener('resize', run); run();
}

// ---------------------------------------------------------------- copy buttons
$$('[data-copy]').forEach(b => b.addEventListener('click', async () => {
  const label = b.textContent;
  try { await navigator.clipboard.writeText($(b.dataset.copy).textContent.trim()); b.textContent = 'Copied'; } catch { b.textContent = 'Select and copy by hand'; }
  setTimeout(() => { b.textContent = label; }, 1600);
}));
