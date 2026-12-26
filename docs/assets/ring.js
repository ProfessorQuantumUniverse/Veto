// The ring: 72 blocks, one per engine, that rearrange themselves as the page scrolls.
// Plain WebGL2, no libraries, nothing loaded from other servers.
//
// How it fits together
//   [data-scene="name"]  a section; its scroll position drives the scene's progress p (0..1)
//   [data-stage]         an empty box inside it; the ring is drawn centred on that box
// While one section hands over to the next, the blocks travel between the two scenes.

export const SEATS = 72;
const EXTRA = 4;                 // the file: one sheet and three lines of text on it
const N = SEATS + EXTRA;
const F = 16;                    // floats per block: pos3 quat4 half3 taper1 colour3 hollow1 pad1
const TAU = Math.PI * 2;
const PITCH = TAU / SEATS;

const hex = h => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16) / 255);
export const C = {
  indigo: hex('#5B62E6'), lavender: hex('#C0C1FF'), pale: hex('#E1E0FF'),
  white: hex('#FFFFFF'), night: hex('#33376F'), mid: hex('#8388F2'),
  veto: hex('#FF5D73'), doubt: hex('#F0A02E'), mute: hex('#A5A6CC'),
};
const clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));
const lerp = (a, b, t) => a + (b - a) * t;
const smooth = (a, b, x) => { const t = clamp((x - a) / (b - a)); return t * t * (3 - 2 * t); };
const mix3 = (a, b, t) => [lerp(a[0], b[0], t), lerp(a[1], b[1], t), lerp(a[2], b[2], t)];
const wrap = a => { a = (a + Math.PI) % TAU; return (a < 0 ? a + TAU : a) - Math.PI; };

// ---------------------------------------------------------------- votes
// Same scattering as the app's demo reports, so the picture matches Veto itself.
const ORDER = Array.from({ length: SEATS }, (_, i) => i).sort((a, b) => (a * 29 + 11) % SEATS - (b * 29 + 11) % SEATS);
export function votesFor(vetoes, doubts, abstained) {
  const v = new Array(SEATS).fill('clear');
  ORDER.forEach((seat, rank) => {
    if (rank < vetoes) v[seat] = 'veto';
    else if (rank < vetoes + doubts) v[seat] = 'doubt';
    else if (rank < vetoes + doubts + abstained) v[seat] = 'abstained';
  });
  return v;
}

// ---------------------------------------------------------------- shield outline
const SHIELD = (() => {
  const pts = [[0, 1.02], [.74, .74], [.74, .02]];
  for (let k = 1; k <= 16; k++) {
    const t = k / 16, u = 1 - t;
    pts.push([u ** 3 * .74 + 3 * u * u * t * .74 + 3 * u * t * t * .42, u ** 3 * .02 + 3 * u * u * t * -.46 + 3 * u * t * t * -.82 + t ** 3 * -1.02]);
  }
  const all = pts.concat(pts.slice(1, -1).reverse().map(([x, y]) => [-x, y]), [pts[0]]);
  return walk(all, 60);
})();
const CHECK = walk([[-.36, .02], [-.08, -.27], [.42, .27]], 12);
function walk(pts, n) {
  const len = []; let total = 0;
  for (let i = 1; i < pts.length; i++) { const l = Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]); len.push(l); total += l; }
  return Array.from({ length: n }, (_, k) => {
    let d = (k + .5) / n * total, i = 0;
    while (i < len.length - 1 && d > len[i]) d -= len[i++];
    const t = d / len[i], a = pts[i], b = pts[i + 1];
    return [lerp(a[0], b[0], t), lerp(a[1], b[1], t), Math.atan2(b[1] - a[1], b[0] - a[0]), total / n];
  });
}

// ---------------------------------------------------------------- writing one block
export function put(o, i, x, y, z, rx, ry, rz, hx, hy, hz, taper, col, hollow = 0) {
  const k = i * F;
  const cx = Math.cos(rx / 2), sx = Math.sin(rx / 2), cy = Math.cos(ry / 2), sy = Math.sin(ry / 2), cz = Math.cos(rz / 2), sz = Math.sin(rz / 2);
  o[k] = x; o[k + 1] = y; o[k + 2] = z;
  o[k + 3] = sx * cy * cz + cx * sy * sz; o[k + 4] = cx * sy * cz - sx * cy * sz;
  o[k + 5] = cx * cy * sz + sx * sy * cz; o[k + 6] = cx * cy * cz - sx * sy * sz;
  o[k + 7] = hx; o[k + 8] = hy; o[k + 9] = hz; o[k + 10] = taper;
  o[k + 11] = col[0]; o[k + 12] = col[1]; o[k + 13] = col[2]; o[k + 14] = hollow;
}
export function seat(o, i, a, { r = .87, z = 0, hx = .0315, hy = .13, hz = .07, col, hollow = 0, tilt = 0 }) {
  put(o, i, Math.sin(a) * r, Math.cos(a) * r, z, tilt, 0, -a, hx * r / .87, hy, hz, 1 / r, col, hollow);
}
export function file(o, y, z, s, sheet, ink) {
  put(o, SEATS, 0, y, z, 0, 0, 0, .25 * s, .33 * s, .028 * s, 0, sheet);
  [[-.03, .14, .15], [.0, .02, .18], [-.06, -.10, .12]].forEach(([x, dy, w], k) =>
    put(o, SEATS + 1 + k, x * s, y + dy * s, z + .034 * s, 0, 0, 0, w * s, .022 * s, .012 * s, 0, ink));
}
export const seatAngle = i => (i + .5) * PITCH;

// ---------------------------------------------------------------- live state the page can change
export const live = {
  lift: new Float32Array(SEATS), vel: new Float32Array(SEATS), grow: new Float32Array(SEATS),
  votes: votesFor(0, 0, 5), hover: -1, lit: 0,
};
const LIFT = { clear: 0, doubt: .5, veto: 1, abstained: 0 };

// ---------------------------------------------------------------- scenes
// Each one writes all blocks for progress p and returns its rotation.
// k: size inside the stage, shadow: strength of the shadow on the page behind.
export const SCENES = {
  scatter: {
    k: 1, shadow: .62, draw(o) {
      for (let i = 0; i < SEATS; i++) {
        const a = seatAngle(i) - .9, j = (i * 37 % 72) / 72;
        put(o, i, Math.sin(a) * (1.5 + j), Math.cos(a) * (1.5 + j), 1.2 + j * 2.2, j * 5, j * 3, -a + 2, .0315, .13, .07, 1.1, C.lavender);
      }
      file(o, 0, 0, 0, C.white, C.indigo);
      return [-.75, -.5, .4];
    },
  },
  hero: {
    k: .92, shadow: .62, draw(o, p) {
      for (let i = 0; i < SEATS; i++) {
        const v = i === 63;
        seat(o, i, seatAngle(i), { r: v ? 1 : .87, z: v ? .07 : 0, col: v ? C.veto : C.pale, hz: .085 });
      }
      file(o, 0, 0, 0, C.white, C.indigo);
      return [-.5 - p * .2, -.42, .12 - p * .5];
    },
  },
  submit: {
    k: .66, shadow: .62, draw(o, p) {
      const g = .5 * (1 - smooth(.82, .97, p));
      const sweep = smooth(.3, .56, p) * (TAU + .8) - .4;
      const asking = smooth(.28, .33, p) * (1 - smooth(.54, .6, p));
      for (let i = 0; i < SEATS; i++) {
        const f = wrap(seatAngle(i) - Math.PI), a = Math.PI + Math.sign(f) * (g + (Math.PI - g) * Math.abs(f) / Math.PI);
        const d = (seatAngle(i) + Math.PI) % TAU - sweep, glow = asking * Math.exp(-d * d * 7);
        seat(o, i, a, { hx: .0315 * (1 - g / Math.PI), z: glow * .1, col: mix3(C.indigo, C.mid, glow) });
      }
      file(o, lerp(-1.36, 0, smooth(.6, .82, p)), .04, 1, C.white, C.indigo);
      return [-.42, .3, 0];
    },
  },
  deliberate: {
    k: 1, shadow: .62, live: true, draw(o, p, T) {
      const L = T * TAU / 14;
      live.lit = Math.floor(((L % TAU) + TAU) % TAU / PITCH) % SEATS;
      for (let i = 0; i < SEATS; i++) {
        const a = seatAngle(i), d = wrap(a - L), lit = Math.exp(-d * d * 60);
        const h = .11 + .035 * Math.sin(a * 5 - T * 1.7) + .02 * Math.sin(a * 11 + T * 1.1) + lit * .13;
        seat(o, i, a, { hy: .09, hz: h, z: h, col: mix3(C.indigo, C.pale, lit) });
      }
      file(o, 0, .03, .95, C.pale, C.indigo);
      return [-1.06, 0, .5 - p * 1.1];
    },
  },
  verdict: {
    k: .9, shadow: .62, draw(o) {
      for (let i = 0; i < SEATS; i++) {
        const v = live.votes[i], l = live.lift[i], g = live.grow[i];
        const tone = v === 'veto' ? C.veto : v === 'doubt' ? C.doubt : v === 'abstained' ? C.mute : C.indigo;
        seat(o, i, seatAngle(i), {
          r: .87 + l * .1 + g * .04, z: l * .1 + g * .05, hy: .13 + g * .03,
          col: LIFT[v] ? mix3(C.indigo, tone, clamp(l / LIFT[v])) : tone, hollow: v === 'abstained' ? 1 : 0,
        });
      }
      file(o, 0, 0, 0, C.white, C.indigo);
      return [0, 0, 0];
    },
  },
  wall: {
    k: .98, shadow: .62, draw(o, p) {
      const front = p * 1.5 - .2;
      for (let i = 0; i < SEATS; i++) {
        const c = i % 9, r = Math.floor(i / 9), u = (c / 8 + r / 7) / 2;
        const on = smooth(u - .06, u + .12, front), crest = Math.exp(-((front - u) ** 2) * 60);
        put(o, i, (c - 4) * .2, (3.5 - r) * .225, .03 + on * .03 + crest * .22, 0, 0, 0, .088, .1, .035 + on * .035, 0, mix3(mix3(C.night, C.indigo, on), C.pale, crest * .8));
      }
      file(o, 0, 0, 0, C.white, C.indigo);
      return [-.72, .16, .52 - p * .2];
    },
  },
  phone: {
    k: .98, shadow: 0, phone: 1, draw(o, p) {
      const h = lerp(.62, -.62, p);
      for (let i = 0; i < SEATS; i++) {
        const a = seatAngle(i);
        seat(o, i, a, { r: .8, hy: .05, hz: .085, z: h, col: i % 9 === 0 ? C.white : C.lavender });
      }
      file(o, 0, 0, 0, C.white, C.indigo);
      return [-1.33, .1, p * 2.4];
    },
  },
  line: {
    k: .95, shadow: 0, draw(o, p, T, ax) {
      const front = lerp(-.05, 1.05, p), step = 2 * ax / SEATS;
      for (let i = 0; i < SEATS; i++) {
        const u = (i + .5) / SEATS, d = u - front, crest = Math.exp(-d * d * 260), on = u < front ? 1 : 0;
        put(o, i, -ax + (i + .5) * step, crest * .1, crest * .25, 0, 0, 0, step * .36, .1 + crest * .24, .1, 0, mix3(on ? C.mid : C.night, C.pale, crest));
      }
      file(o, 0, 0, 0, C.white, C.indigo);
      return [-.35, .16, 0];
    },
  },
  shield: {
    k: .9, shadow: .62, draw(o, p) {
      for (let i = 0; i < SEATS; i++) {
        if (i % 6 === 5) {
          const j = (i / 6) | 0, [x, y, a, s] = CHECK[j], up = smooth(j / 16, j / 16 + .2, p * 1.2 + .15);
          put(o, i, x, y, .02 + .14 * (1 - up), 0, 0, a, s * .43, .075, .07, 0, C.lavender);
        } else {
          const [x, y, a, s] = SHIELD[i - ((i / 6) | 0)];
          put(o, i, x, y, 0, 0, 0, a, s * .41, .085, .07, 0, C.indigo);
        }
      }
      file(o, 0, 0, 0, C.white, C.indigo);
      return [-.22, lerp(.5, -.25, p), 0];
    },
  },
  rail: {
    k: 1, shadow: 0, draw(o, p, T, ax, ay) {
      const step = 2 * ay / SEATS;
      for (let i = 0; i < SEATS; i++) {
        const d = i / (SEATS - 1) - p, crest = Math.exp(-d * d * 900), on = d <= 0;
        const w = .34 + crest * .5;
        put(o, i, -.9 + w, ay - (i + .5) * step, 0, 0, 0, 0, w, step * .3, .16, 0, crest > .3 ? C.pale : on ? C.indigo : C.night);
      }
      file(o, 0, 0, 0, C.white, C.indigo);
      return [0, 0, 0];
    },
  },
  close: {
    k: .94, shadow: .62, draw(o, p) {
      const q = p * 1.7;
      for (let i = 0; i < SEATS; i++) {
        const t = smooth(i / SEATS, i / SEATS + .35, q);
        seat(o, i, seatAngle(i), { z: (1 - t) * .55, r: .87 + (1 - t) * .12, tilt: (1 - t) * .9, col: mix3(C.mid, C.pale, t), hz: .085 });
      }
      file(o, 0, 0, 0, C.white, C.indigo);
      return [-.62 + p * .3, .22 - p * .22, -.5 + p * .5];
    },
  },
  onev: {
    k: .9, shadow: .62, draw(o, p) {
      for (let i = 0; i < SEATS; i++) {
        const v = i === 66, ab = i % 17 === 4;
        seat(o, i, seatAngle(i), { r: v ? .98 : .87, z: v ? .08 : 0, col: v ? C.veto : ab ? C.lavender : C.pale, hollow: ab ? 1 : 0 });
      }
      file(o, 0, 0, 0, C.white, C.indigo);
      return [-.4 - p * .4, .34, p * .5];
    },
  },
};
// The guide pages sit on a deep indigo, where light blocks read best.
function lighten(o) {
  for (let i = 0; i < SEATS; i++) {
    const k = i * F + 11, l = (o[k] + o[k + 1] + o[k + 2]) / 3, c = l < .62 ? C.pale : C.lavender;
    if (o[k] - o[k + 1] > .3) continue;          // a veto stays red
    o[k] = c[0]; o[k + 1] = c[1]; o[k + 2] = c[2];
  }
}

// ---------------------------------------------------------------- shaders
const VS = `#version 300 es
layout(location=0) in vec3 aS; layout(location=1) in vec3 aN;
layout(location=2) in vec3 iP; layout(location=3) in vec4 iQ; layout(location=4) in vec4 iH; layout(location=5) in vec4 iC;
uniform mat4 uM, uVP, uL; out vec3 vN, vW, vL, vC; out vec4 vS; flat out vec3 vH;
vec3 rot(vec4 q, vec3 v){ return v + 2.*cross(q.xyz, cross(q.xyz, v) + q.w*v); }
void main(){
  float b = min(.012, .95*min(iH.x, min(iH.y, iH.z)));
  vec3 p = aS*(iH.xyz - b) + aN*b; vL = p; p.x *= 1. + p.y*iH.w;
  vec4 w = uM*vec4(rot(iQ, p) + iP, 1.);
  vN = mat3(uM)*rot(iQ, aN); vW = w.xyz; vC = iC.rgb; vH = vec3(iH.xy, iC.a);
  vS = uL*w; gl_Position = uVP*w;
}`;
const LIGHT = `
uniform highp sampler2DShadow uS;
float lit(vec4 s, float bias){
  vec3 c = s.xyz/s.w*.5 + .5; if(any(lessThan(c, vec3(0))) || any(greaterThan(c, vec3(1)))) return 1.;
  float r = 0.; for(int x=-1;x<=1;x++) for(int y=-1;y<=1;y++) r += texture(uS, vec3(c.xy + vec2(x,y)*1.3/1536., c.z - bias)); return r/9.;
}`;
const HOLLOW = `if(vH.z > .01){ vec2 e = vH.xy - abs(vL.xy); if(min(e.x, e.y) > mix(.14, .011, vH.z)) discard; }`;
const FS = `#version 300 es
precision highp float; in vec3 vN, vW, vL, vC; in vec4 vS; flat in vec3 vH; uniform vec3 uD, uE; out vec4 o; ${LIGHT}
void main(){
  ${HOLLOW}
  vec3 n = normalize(vN); if(!gl_FrontFacing) n = -n;
  float d = max(dot(n, uD), 0.), s = lit(vS, .0022), k = d*s;
  vec3 c = pow(vC, vec3(2.2)), v = normalize(uE - vW), h = normalize(v + uD);
  vec3 col = c*(mix(vec3(.30,.29,.44), vec3(.50,.50,.54), n.y*.5+.5) + k*.78);
  col += pow(max(dot(n, h), 0.), 48.)*s*.16 + pow(1. - max(dot(n, v), 0.), 4.)*c*.25;
  o = vec4(pow(min(col, 1.), vec3(1./2.2)), 1.);
}`;
const DEPTH_FS = `#version 300 es
precision highp float; in vec3 vL; flat in vec3 vH; void main(){ ${HOLLOW} }`;
const FLOOR_VS = `#version 300 es
layout(location=0) in vec2 p; uniform mat4 uM, uVP, uL; out vec4 vS; out vec2 vP;
void main(){ vP = p; vec4 w = uM*vec4(p*2.4, -.12, 1.); vS = uL*w; gl_Position = uVP*w; }`;
const FLOOR_FS = `#version 300 es
precision highp float; in vec4 vS; in vec2 vP; uniform float uA; out vec4 o; ${LIGHT}
void main(){ float a = (1. - lit(vS, .001))*uA*smoothstep(1., .7, length(vP)); o = vec4(vec3(.004,.004,.02)*a, a); }`;
const PHONE_VS = `#version 300 es
layout(location=0) in vec2 p; uniform mat4 uM, uVP; uniform vec3 uB; out vec2 vP;
void main(){ vP = p*uB.xy; gl_Position = uVP*uM*vec4(vP, uB.z, 1.); }`;
const PHONE_FS = `#version 300 es
precision highp float; in vec2 vP; uniform vec3 uB; uniform float uF, uX; uniform sampler2D uT, uT2; out vec4 o;
float box(vec2 p, vec2 b, float r){ vec2 q = abs(p) - b + r; return length(max(q, 0.)) + min(max(q.x, q.y), 0.) - r; }
void main(){
  float d = box(vP, uB.xy, .075), aa = fwidth(d); if(d > aa) discard;
  vec3 c = mix(vec3(.055,.06,.09), vec3(.36,.37,.5), smoothstep(.012, .0, abs(d + .004))*.8);
  if(uF > .5){
    vec2 s = uB.xy - .022; float e = box(vP, s, .056); vec2 uv = vec2(vP.x/s.x, -vP.y/s.y)*.5 + .5;
    vec3 t = mix(texture(uT, uv).rgb, texture(uT2, uv).rgb, uX);
    c = mix(t, c, smoothstep(-aa, aa, e));
  }
  float a = 1. - smoothstep(-aa, aa, d); o = vec4(c*a, a);
}`;

// ---------------------------------------------------------------- tiny matrix kit
const mul = (a, b) => { const o = new Float32Array(16); for (let c = 0; c < 4; c++) for (let r = 0; r < 4; r++) { let s = 0; for (let k = 0; k < 4; k++) s += a[k * 4 + r] * b[c * 4 + k]; o[c * 4 + r] = s; } return o; };
function model(x, y, z, s, [rx, ry, rz]) {
  const a = Math.cos(rx), b = Math.sin(rx), c = Math.cos(ry), d = Math.sin(ry), e = Math.cos(rz), f = Math.sin(rz);
  return new Float32Array([s * c * e, s * (a * f + b * d * e), s * (b * f - a * d * e), 0, -s * c * f, s * (a * e - b * d * f), s * (b * e + a * d * f), 0, s * d, -s * b * c, s * a * c, 0, x, y, z, 1]);
}
const FOV = 28 * Math.PI / 180, DIST = 1 / Math.tan(FOV / 2);
function camera(aspect) {
  const f = DIST, n = .5, r = 14;
  const P = new Float32Array([f / aspect, 0, 0, 0, 0, f, 0, 0, 0, 0, (r + n) / (n - r), -1, 0, 0, 2 * r * n / (n - r), 0]);
  return mul(P, new Float32Array([1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, -DIST, 1]));
}
const SUN = (() => { const v = [-.46, .62, .74], l = Math.hypot(...v); return v.map(x => x / l); })();
function sunView(x, y, s) {
  const z = SUN, u = [z[2], 0, -z[0]], ul = Math.hypot(...u), X = u.map(v => v / ul);
  const Y = [z[1] * X[2] - z[2] * X[1], z[2] * X[0] - z[0] * X[2], z[0] * X[1] - z[1] * X[0]];
  const R = 1.75 * s, D = 2.6 * s, dot = a => a[0] * x + a[1] * y;
  return new Float32Array([X[0] / R, Y[0] / R, -z[0] / D, 0, X[1] / R, Y[1] / R, -z[1] / D, 0, X[2] / R, Y[2] / R, -z[2] / D, 0, -dot(X) / R, -dot(Y) / R, dot(z) / D, 1]);
}

// ---------------------------------------------------------------- engine
export function createRing(canvas, { page = false, manual = false, ratio = 2, screens = [], onFrame = () => {} } = {}) {
  const gl = canvas.getContext('webgl2', { alpha: true, antialias: true, premultipliedAlpha: true, powerPreference: 'low-power' });
  if (!gl) return null;
  const still = matchMedia('(prefers-reduced-motion: reduce)');

  const program = (vs, fs) => {
    const p = gl.createProgram();
    for (const [t, s] of [[gl.VERTEX_SHADER, vs], [gl.FRAGMENT_SHADER, fs]]) {
      const o = gl.createShader(t); gl.shaderSource(o, s); gl.compileShader(o);
      if (!gl.getShaderParameter(o, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(o));
      gl.attachShader(p, o);
    }
    gl.linkProgram(p);
    if (!gl.getProgramParameter(p, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(p));
    const u = {}; for (let i = 0; i < gl.getProgramParameter(p, gl.ACTIVE_UNIFORMS); i++) { const n = gl.getActiveUniform(p, i).name; u[n] = gl.getUniformLocation(p, n); }
    return { p, u };
  };
  let main, depth, floor, phone;
  try { main = program(VS, FS); depth = program(VS, DEPTH_FS); floor = program(FLOOR_VS, FLOOR_FS); phone = program(PHONE_VS, PHONE_FS); }
  catch (e) { console.warn('Ring disabled:', e.message); return null; }

  // A box with softened edges: corner sign + normal per vertex, sized in the shader.
  const verts = [], idx = [], K = 2, S = 2 * K + 2;
  for (let ax = 0; ax < 3; ax++) for (const side of [-1, 1]) {
    const base = verts.length / 6, b = (ax + 1) % 3, c = (ax + 2) % 3;
    const lane = i => i <= K ? [-1, i / K - 1] : [1, (i - K - 1) / K];
    for (let i = 0; i < S; i++) for (let j = 0; j < S; j++) {
      const [sb, nb] = lane(i), [sc, nc] = lane(j), l = Math.hypot(1, nb, nc), s = [], n = [];
      s[ax] = side; s[b] = sb; s[c] = sc; n[ax] = side / l; n[b] = nb / l; n[c] = nc / l;
      verts.push(...s, ...n);
      if (i < S - 1 && j < S - 1) {
        const q = base + i * S + j;
        side > 0 ? idx.push(q, q + S, q + 1, q + 1, q + S, q + S + 1) : idx.push(q, q + 1, q + S, q + 1, q + S + 1, q + S);
      }
    }
  }
  const vao = gl.createVertexArray(); gl.bindVertexArray(vao);
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(verts), gl.STATIC_DRAW);
  for (const [l, o] of [[0, 0], [1, 12]]) { gl.enableVertexAttribArray(l); gl.vertexAttribPointer(l, 3, gl.FLOAT, false, 24, o); }
  gl.bindBuffer(gl.ELEMENT_ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ELEMENT_ARRAY_BUFFER, new Uint16Array(idx), gl.STATIC_DRAW);
  const inst = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, inst); gl.bufferData(gl.ARRAY_BUFFER, N * F * 4, gl.DYNAMIC_DRAW);
  for (const [l, n, o] of [[2, 3, 0], [3, 4, 12], [4, 4, 28], [5, 4, 44]]) { gl.enableVertexAttribArray(l); gl.vertexAttribPointer(l, n, gl.FLOAT, false, F * 4, o); gl.vertexAttribDivisor(l, 1); }
  const quad = gl.createVertexArray(); gl.bindVertexArray(quad);
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
  gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);

  const SM = 1536, shadowTex = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, shadowTex);
  gl.texStorage2D(gl.TEXTURE_2D, 1, gl.DEPTH_COMPONENT24, SM, SM);
  for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.LINEAR], [gl.TEXTURE_MAG_FILTER, gl.LINEAR], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE], [gl.TEXTURE_COMPARE_MODE, gl.COMPARE_REF_TO_TEXTURE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
  const fbo = gl.createFramebuffer(); gl.bindFramebuffer(gl.FRAMEBUFFER, fbo);
  gl.framebufferTexture2D(gl.FRAMEBUFFER, gl.DEPTH_ATTACHMENT, gl.TEXTURE_2D, shadowTex, 0); gl.drawBuffers([gl.NONE]); gl.readBuffer(gl.NONE);

  // Screenshots become textures only once the phone is about to be needed.
  let shots = null;
  const loadShots = () => {
    shots = screens.map(src => {
      const t = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, t); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, 1, 1, 0, gl.RGBA, gl.UNSIGNED_BYTE, new Uint8Array([16, 18, 24, 255]));
      const im = new Image(); im.onload = () => {
        gl.activeTexture(gl.TEXTURE1); gl.bindTexture(gl.TEXTURE_2D, t); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, im);
        gl.generateMipmap(gl.TEXTURE_2D); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR); wake();
      }; im.src = src; return t;
    });
  };

  // ---- where we are on the page
  const scenes = [...document.querySelectorAll('[data-scene]')].map(el => ({ el, stage: el.querySelector('[data-stage]') || el, name: el.dataset.scene, p: 0 }));
  if (!scenes.length) return null;
  let W = 0, H = 0, raf = 0, last = 0, T = 0, intro = still.matches ? 1 : 0, first = true;
  const px = { x: 0, y: 0, tx: 0, ty: 0 };
  const A = new Float32Array(N * F), B = new Float32Array(N * F), O = new Float32Array(N * F);

  function resize() {
    const w = canvas.clientWidth, h = canvas.clientHeight, d = manual ? ratio : Math.min(devicePixelRatio || 1, ratio);
    if (w === W && h === H && canvas.width === Math.round(w * d)) return;
    W = w; H = h; canvas.width = Math.round(w * d); canvas.height = Math.round(h * d);
  }
  function locate() {
    if (page) { const h = scenes[0].el.offsetHeight; return { i: 0, t: 0, p: [clamp(scrollY / h)] }; }
    const r = scenes.map(s => s.el.getBoundingClientRect());
    let i = 0; while (i < r.length - 1 && r[i + 1].top <= 0) i++;
    const over = r[i].bottom - H, t = i < r.length - 1 && over < 0 ? clamp(-over / H) : 0;
    return { i, t, p: r.map(b => b.height > H * 1.3 ? clamp(-b.top / (b.height - H)) : clamp(.5 - b.top / H / 2)) };
  }
  function stageOf(s) {
    const b = s.stage.getBoundingClientRect(), o = page ? canvas.getBoundingClientRect() : { left: 0, top: 0 }, m = Math.min(b.width, b.height) || 1;
    return { x: b.left - o.left + b.width / 2, y: b.top - o.top + b.height / 2, m, ax: b.width / m, ay: b.height / m };
  }
  function blend(a, b, t, stagger) {
    for (let i = 0; i < N; i++) {
      const j = i < SEATS ? i / SEATS : .5, u = clamp(t * (1 + stagger) - j * stagger), e = u * u * (3 - 2 * u), k = i * F;
      const flip = a[k + 3] * b[k + 3] + a[k + 4] * b[k + 4] + a[k + 5] * b[k + 5] + a[k + 6] * b[k + 6] < 0 ? -1 : 1;
      for (let n = 0; n < 15; n++) O[k + n] = lerp(a[k + n], n > 2 && n < 7 ? b[k + n] * flip : b[k + n], e);
      const l = Math.hypot(O[k + 3], O[k + 4], O[k + 5], O[k + 6]) || 1; for (let n = 3; n < 7; n++) O[k + n] /= l;
      if (i < SEATS) O[k + 2] += Math.sin(Math.PI * e) * .3;
    }
  }

  function step(now) {
    raf = 0; const dt = Math.min(.05, (now - last) / 1000 || .016); last = now;
    resize(); if (!W || !H) return;
    const at = locate(), calm = still.matches; let busy = false;
    scenes.forEach((s, i) => {
      const goal = calm ? .98 : at.p[i], d = goal - s.p;
      if (Math.abs(d) < .0004 || first) s.p = goal; else { s.p += d * (1 - Math.exp(-dt * 9)); if (i === at.i || i === at.i + 1) busy = true; }
    });
    first = false;
    if (intro < 1) { intro = Math.min(1, intro + dt / 1.9); busy = true; }
    px.x += (px.tx - px.x) * (1 - Math.exp(-dt * 5)); px.y += (px.ty - px.y) * (1 - Math.exp(-dt * 5));
    if (Math.abs(px.tx - px.x) + Math.abs(px.ty - px.y) > .002) busy = true;

    for (let i = 0; i < SEATS; i++) {
      const goal = LIFT[live.votes[i]], x = live.lift[i] - goal;
      const near = live.hover < 0 ? 9 : Math.abs(wrap((i - live.hover) * PITCH)) / PITCH, g = near < .5 ? 1 : near < 1.5 ? .5 : 0;
      if (calm) { live.lift[i] = goal; live.grow[i] = g; continue; }
      if (Math.abs(x) > .001 || Math.abs(live.vel[i]) > .001) { live.vel[i] += (-260 * x - 17 * live.vel[i]) * dt; live.lift[i] += live.vel[i] * dt; busy = true; }
      const dg = g - live.grow[i]; if (Math.abs(dg) > .003) { live.grow[i] += dg * (1 - Math.exp(-dt * 22)); busy = true; } else live.grow[i] = g;
    }

    const a = scenes[at.i], b = at.t > 0 ? scenes[at.i + 1] : null, t = calm ? +(at.t > .5) : at.t;
    if (!calm && (SCENES[a.name].live || (b && SCENES[b.name].live))) { T += dt; busy = true; }
    render(a, b, t);
    onFrame({ scene: b && t > .5 ? b.name : a.name, p: Object.fromEntries(scenes.map(s => [s.name, s.p])), lit: live.lit, t });
    if (busy && !document.hidden) wake();
  }

  let tip = null;
  function render(a, b, t) {
    const sa = stageOf(a), sb = b ? stageOf(b) : sa, da = SCENES[a.name], db = b ? SCENES[b.name] : da;
    const e = t * t * (3 - 2 * t);
    let ra = da.draw(A, a.p, T, sa.ax, sa.ay), rb = ra;
    if (page && a.name !== 'onev') lighten(A);
    if (b) { rb = db.draw(B, b.p, T, sb.ax, sb.ay); blend(A, B, t, .55); }
    else if (intro < 1) { rb = ra; B.set(A); ra = SCENES.scatter.draw(A); blend(A, B, 1 - (1 - intro) ** 3, .5); }
    else O.set(A);
    const q = b ? e : intro < 1 ? 1 - (1 - intro) ** 3 : 0;
    const R = [0, 1, 2].map(i => lerp(ra[i], rb[i], q)); R[0] += px.y * .09; R[1] += px.x * .13;
    const unit = lerp(sa.m * da.k, sb.m * db.k, e) / H, x = (lerp(sa.x, sb.x, e) - W / 2) * 2 / H, y = (H / 2 - lerp(sa.y, sb.y, e)) * 2 / H;
    const M = model(x, y, 0, unit, R), VP = camera(W / H), L = sunView(x, y, unit), sh = lerp(da.shadow, db.shadow, e);
    const seen = !b ? da.phone || 0 : da.phone ? 1 - smooth(.15, .7, t) : db.phone ? smooth(.35, .75, t) : 0;

    gl.bindVertexArray(vao); gl.bindBuffer(gl.ARRAY_BUFFER, inst); gl.bufferSubData(gl.ARRAY_BUFFER, 0, O);
    gl.enable(gl.DEPTH_TEST); gl.disable(gl.BLEND);
    gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, null);
    gl.bindFramebuffer(gl.FRAMEBUFFER, fbo); gl.viewport(0, 0, SM, SM); gl.clear(gl.DEPTH_BUFFER_BIT);
    gl.useProgram(depth.p); gl.uniformMatrix4fv(depth.u.uM, false, M); gl.uniformMatrix4fv(depth.u.uVP, false, L);
    gl.drawElementsInstanced(gl.TRIANGLES, idx.length, gl.UNSIGNED_SHORT, 0, N);

    gl.bindFramebuffer(gl.FRAMEBUFFER, null); gl.viewport(0, 0, canvas.width, canvas.height); gl.clearColor(0, 0, 0, 0); gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
    gl.bindTexture(gl.TEXTURE_2D, shadowTex);
    if (sh > .005) {
      gl.bindVertexArray(quad); gl.useProgram(floor.p); gl.depthMask(false);
      gl.uniformMatrix4fv(floor.u.uM, false, M); gl.uniformMatrix4fv(floor.u.uVP, false, VP); gl.uniformMatrix4fv(floor.u.uL, false, L); gl.uniform1i(floor.u.uS, 0); gl.uniform1f(floor.u.uA, sh);
      gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4); gl.depthMask(true);
    }
    gl.bindVertexArray(vao); gl.useProgram(main.p);
    gl.uniformMatrix4fv(main.u.uM, false, M); gl.uniformMatrix4fv(main.u.uVP, false, VP); gl.uniformMatrix4fv(main.u.uL, false, L);
    gl.uniform3fv(main.u.uD, SUN); gl.uniform3f(main.u.uE, 0, 0, DIST); gl.uniform1i(main.u.uS, 0);
    gl.drawElementsInstanced(gl.TRIANGLES, idx.length, gl.UNSIGNED_SHORT, 0, N);

    const near = scenes.findIndex(s => s.name === 'phone'), here = scenes.indexOf(a);
    if (!shots && near >= 0 && here >= near - 2 && screens.length) loadShots();
    if (seen > .01 && shots) {
      const ph = (da.phone ? a : b).p * (shots.length - 1), n = Math.min(shots.length - 2, Math.floor(ph)), f = smooth(.46, .54, ph - n);
      const PM = model(x, y - (1 - seen) * 1.4 * unit, 0, unit * lerp(.7, 1, seen), [.03 + px.y * .06, -.34 + (da.phone ? a : b).p * .5 + px.x * .1 + (1 - seen) * 1.2, 0]);
      gl.useProgram(phone.p); gl.bindVertexArray(quad); gl.enable(gl.BLEND); gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
      gl.uniformMatrix4fv(phone.u.uM, false, PM); gl.uniformMatrix4fv(phone.u.uVP, false, VP); gl.uniform1i(phone.u.uT, 1); gl.uniform1i(phone.u.uT2, 2); gl.uniform1f(phone.u.uX, f);
      gl.activeTexture(gl.TEXTURE1); gl.bindTexture(gl.TEXTURE_2D, shots[n]); gl.activeTexture(gl.TEXTURE2); gl.bindTexture(gl.TEXTURE_2D, shots[n + 1]); gl.activeTexture(gl.TEXTURE0);
      for (let z = 0; z <= 12; z++) { gl.uniform1f(phone.u.uF, z === 12 ? 1 : 0); gl.uniform3f(phone.u.uB, .444, .96, -.036 + z * .006); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4); }
    }

    // Where the lit engine is on screen, for its name tag.
    const k = live.lit * F, w = mul(mul(VP, M), new Float32Array([1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, O[k], O[k + 1], O[k + 2] + O[k + 9] + .06, 1]));
    tip = { x: (w[12] / w[15] * .5 + .5) * W, y: (.5 - w[13] / w[15] * .5) * H };
  }

  // The launch film sets every frame itself instead of following the scroll position.
  if (manual) {
    if (screens.length) loadShots();
    const find = n => scenes.find(s => s.name === n);
    return {
      tip: () => tip,
      frame({ from, to = null, t = 0, time = 0, progress = {} }) {
        resize(); T = time; intro = 1;
        for (const s of scenes) if (s.name in progress) s.p = progress[s.name];
        render(find(from), to && find(to), t);
      },
    };
  }

  function wake() { if (manual) return; if (!raf) raf = requestAnimationFrame(step); }
  addEventListener('scroll', wake, { passive: true }); addEventListener('resize', wake); document.addEventListener('visibilitychange', wake); still.addEventListener('change', wake);
  new ResizeObserver(wake).observe(document.body);
  if (matchMedia('(hover: hover)').matches) addEventListener('pointermove', e => { if (still.matches) return; px.tx = e.clientX / innerWidth * 2 - 1; px.ty = e.clientY / innerHeight * 2 - 1; wake(); }, { passive: true });
  canvas.addEventListener('webglcontextlost', () => { document.documentElement.classList.remove('gl'); canvas.remove(); });
  wake();
  return {
    vote(v) { live.votes = v; if (!still.matches) for (let i = 0; i < SEATS; i++) if (!LIFT[v[i]]) live.vel[i] *= .3; wake(); },
    hover(i) { if (live.hover !== i) { live.hover = i; wake(); } },
    tip: () => tip,
  };
}
