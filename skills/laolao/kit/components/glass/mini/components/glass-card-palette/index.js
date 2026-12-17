// 需要基础库 2.9.0 及以上（canvas type="webgl" 同层渲染）
// 例子：会员卡换卡面。四套卡面颜色、卡号尾号、余额都跟着换；颜色、着色器、时序照搬参考实现，只把文字换成中文
// 一轮 5.5 秒：每套卡面停 0.38 秒，再用 0.92 秒从左往右「洗」成下一套；用户点了之后 3 秒内不自动换
const SKINS = [
  { c: [0x1E8C88, 0xC6D062, 0xE2A47C, 0x2A7F6E], seed: 0.0, last4: 4808, balance: 1046.20, tier: '金卡' },
  { c: [0x8DF2D3, 0xE6F3EC, 0xB7A6CC, 0xD24C9C], seed: 1.9, last4: 8308, balance: 2196.29, tier: '珍珠卡' },
  { c: [0x8FB8FA, 0x8A66F2, 0x58F6E8, 0xF54FB2], seed: 3.7, last4: 4289, balance: 9454.00, tier: '银卡' },
  { c: [0xF6CDD6, 0xDD4A72, 0xF9B894, 0xD9C2F0], seed: 5.3, last4: 6120, balance: 5730.85, tier: '玫瑰卡' },
];
const SEG = 1.375, LEAD = 0.38, TRANS = 0.92, LOOP = SEG * 4, HOLD = 3.0;
const rgb = v => [((v >> 16) & 255) / 255, ((v >> 8) & 255) / 255, (v & 255) / 255];
const smoother = x => { const t = Math.min(1, Math.max(0, x)); return t * t * t * (t * (t * 6 - 15) + 10); };
const money = v => '¥' + v.toFixed(2).replace(/\B(?=(\d{3})+(?!\d))/g, ',');

function makeGlass({ autoplay = true } = {}) {
  const clock = () => Date.now() / 1000, t0 = clock();
  const M = { t0, base: t0, manual: null, cur: 0, tilt: [0, 0], vel: [0, 0], target: [0, 0], last: t0, now: clock };
  // 现在从哪套洗到哪套、洗到几成
  M.phase = now => {
    const m = M.manual;
    if (m) {
      if (now < m.until) return { from: m.from, to: m.to, raw: Math.min(1, (now - m.start) / TRANS) };
      M.base = m.until - m.to * SEG; M.cur = m.to; M.manual = null;
    }
    if (!autoplay) return { from: M.cur, to: M.cur, raw: 1 };
    const tau = Math.max(0, now - M.base), k = Math.floor(tau / SEG), local = tau - k * SEG;
    return { from: k % 4, to: (k + 1) % 4, raw: Math.min(1, Math.max(0, (local - LEAD) / TRANS)) };
  };
  // 换到第 idx 套；卡片顺势晃一下（给倾斜弹簧一个初速度）
  M.select = (idx, now = clock()) => {
    const p = M.phase(now), shown = p.raw > 0.5 ? p.to : p.from;
    if (idx === shown) return false;
    M.manual = { from: shown, to: idx, start: now, until: now + HOLD };
    M.vel[0] += 2.4; M.vel[1] -= 1.0;
    return true;
  };
  M.next = (now = clock()) => { const p = M.phase(now); return M.select(((p.raw > 0.5 ? p.to : p.from) + 1) % 4, now); };
  // 倾斜弹簧：刚度 150、阻尼 13，按 1/240 秒细分
  M.step = (now = clock()) => {
    let dt = now - M.last; M.last = now;
    if (dt <= 0) return; dt = Math.min(dt, 1 / 20);
    const n = Math.max(1, Math.ceil(dt * 240)), h = dt / n;
    for (let i = 0; i < n; i++) for (let a = 0; a < 2; a++) {
      const acc = (M.target[a] - M.tilt[a]) * 150 - M.vel[a] * 13;
      M.vel[a] += acc * h; M.tilt[a] += M.vel[a] * h;
    }
  };
  M.drag = (dx, dy) => { M.target = [Math.max(-0.9, Math.min(0.9, dx / 150)), Math.max(-0.9, Math.min(0.9, dy / 150))]; };
  M.release = () => { M.target = [0, 0]; };
  // 这一帧要画的全部数值
  M.view = (now = clock()) => {
    const ph = M.phase(now), p = smoother(ph.raw), a = SKINS[ph.from], b = SKINS[ph.to];
    const th = (now - M.t0) / LOOP * 2 * Math.PI, kick = Math.sin(p * Math.PI);
    const tl = [0.05 * Math.sin(th) + 0.10 * kick + M.tilt[0], 0.03 * Math.cos(th) - 0.04 * kick + M.tilt[1]];   // 轻微循环摆动 + 换色时的倾身 + 弹簧
    const np = 1 - Math.pow(1 - Math.min(1, ph.raw * 1.7), 3);   // 数字先滚完，颜色后到
    const rp = 1 - Math.pow(1 - Math.min(1, ph.raw * 2.6), 3);   // 选中圈在前三分之一就落到位
    return {
      ph, p, tl, a, b, theta: ((now - M.t0) / LOOP % 1) * 2 * Math.PI,
      bal: money(a.balance + (b.balance - a.balance) * np),
      l4: String(Math.round(a.last4 + (b.last4 - a.last4) * np)).padStart(4, '0'),
      tier: p < 0.5 ? a.tier : b.tier, tierOp: 0.2 + 0.8 * Math.abs(p - 0.5) * 2,
      ring: rp, press: Math.sin(Math.min(1, ph.raw * 3.2) * Math.PI),
    };
  };
  return M;
}

const VERT = 'attribute vec2 a; void main() { gl_Position = vec4(a, 0.0, 1.0); }';
const FRAG = `
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
uniform vec2 uSize;
uniform vec3 uA[4];
uniform vec3 uB[4];
uniform vec4 uP;   // theta, progress
uniform vec4 uQ;   // tilt.x, tilt.y, seedA, seedB

float hash21(vec2 p) {
  p = fract(p * vec2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}
float blob(vec2 d, float k) {
  vec2 n = normalize(vec2(1.0, -0.42));
  float al = dot(d, n), pr = dot(d, vec2(-n.y, n.x));
  return exp(-k * (al * al * 0.42 + pr * pr * 1.75));
}
// 五团斜着拉长的色斑，位置随 theta 缓慢绕圈，再把坐标扭一扭
vec3 field(vec2 uv, float th, float sd, vec2 tilt, vec3 c0, vec3 c1, vec3 c2, vec3 c3) {
  vec2 w = uv + 0.075 * vec2(sin(uv.y * 3.1 + th + sd), cos(uv.x * 2.7 - th + sd * 1.7));
  w += 0.035 * vec2(sin(uv.x * 5.3 - 2.0 * th + sd * 0.6), cos(uv.y * 4.7 + 2.0 * th));
  w += tilt * vec2(-0.16, 0.12);
  vec2 p0 = vec2(0.10, 0.16) + 0.17 * vec2(cos(th + sd), sin(th + sd));
  vec2 p1 = vec2(0.60, 0.56) + 0.21 * vec2(cos(-th + 1.7 + sd), sin(2.0 * th + 0.6));
  vec2 p2 = vec2(0.96, 0.12) + 0.16 * vec2(sin(th + 3.1), cos(th + 0.9 + sd));
  vec2 p3 = vec2(0.20, 0.98) + 0.19 * vec2(cos(2.0 * th + 2.2), sin(-th + 4.0 + sd));
  vec2 p4 = vec2(1.02, 0.95) + 0.14 * vec2(cos(th + 5.0 + sd), sin(th + 1.1));
  float w0 = blob(w - p0, 5.0);
  float w1 = blob(w - p1, 5.5) * 1.15;
  float w2 = blob(w - p2, 6.0);
  float w3 = blob(w - p3, 5.0);
  float w4 = blob(w - p4, 6.0) * 0.8;
  vec3 c = c0 * w0 + c1 * w1 + c2 * w2 + c3 * w3 + mix(c0, c3, 0.35) * w4;
  return c / (w0 + w1 + w2 + w3 + w4 + 1e-4);
}
void main() {
  vec2 uv = vec2(gl_FragCoord.x / uSize.x, 1.0 - gl_FragCoord.y / uSize.y);
  float th = uP.x, pr = uP.y;
  vec2 tilt = uQ.xy;
  vec3 ca = field(uv, th, uQ.z, tilt, uA[0], uA[1], uA[2], uA[3]);
  vec3 cb = field(uv, th, uQ.w, tilt, uB[0], uB[1], uB[2], uB[3]);
  // 斜着推过去的一道「洗色」波
  float s = uv.x * 0.74 + (1.0 - uv.y) * 0.26;
  s += 0.07 * sin(uv.y * 4.2 + th * 2.0 + 1.3) + 0.04 * sin(uv.x * 7.0 - th);
  s = clamp(s, -0.1, 1.1) / 1.2 + 0.083;
  float e = pr * 1.62;
  float m = 1.0 - smoothstep(e - 0.62, e, s);
  vec3 col = mix(ca, cb, m);
  // 波峰上一层磨砂白
  float f = 4.0 * m * (1.0 - m);
  vec3 frost = mix(vec3(1.0), 0.5 * (ca + cb), 0.18);
  col = mix(col, frost, f * 0.42);
  // 一道跟着倾斜走的玻璃反光，上沿再亮一点
  float band = uv.x * 0.80 + uv.y * 0.36 - 0.52 - tilt.x * 1.6 + tilt.y * 0.5;
  col += exp(-band * band * 7.0) * 0.045;
  col += 0.035 * (1.0 - smoothstep(0.0, 0.6, uv.y));
  // 磨砂颗粒
  vec2 px = gl_FragCoord.xy;
  float g = hash21(px) + hash21(px * 0.5 + 17.0) - 1.0;
  col += g * 0.014;
  gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}`;

// 编译着色器，返回 draw(宽, 高, 这一帧的 view)；不支持 WebGL 时返回 null
function makeGL(gl) {
  if (!gl) return null;
  const sh = (type, src) => { const s = gl.createShader(type); gl.shaderSource(s, src); gl.compileShader(s); if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s)); return s; };
  const prog = gl.createProgram();
  gl.attachShader(prog, sh(gl.VERTEX_SHADER, VERT)); gl.attachShader(prog, sh(gl.FRAGMENT_SHADER, FRAG));
  gl.linkProgram(prog); gl.useProgram(prog);
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
  gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW);   // 一个盖满画布的大三角形
  const loc = gl.getAttribLocation(prog, 'a'); gl.enableVertexAttribArray(loc); gl.vertexAttribPointer(loc, 2, gl.FLOAT, false, 0, 0);
  const U = n => gl.getUniformLocation(prog, n), uSize = U('uSize'), uA = U('uA'), uB = U('uB'), uP = U('uP'), uQ = U('uQ');
  const cols = s => new Float32Array([].concat(...s.c.map(rgb)));
  return (W, H, v) => {
    gl.viewport(0, 0, W, H);
    gl.uniform2f(uSize, W, H);
    gl.uniform3fv(uA, cols(v.a)); gl.uniform3fv(uB, cols(v.b));
    gl.uniform4f(uP, v.theta, v.p, W / Math.max(1, H), 0);
    gl.uniform4f(uQ, v.tl[0], v.tl[1], v.a.seed, v.b.seed);
    gl.drawArrays(gl.TRIANGLES, 0, 3);
  };
}

// 放得下的卡片尺寸：参考实现是 min(屏宽 - 44, 420)，高 = 宽 × 0.62；这里再按容器高度收一收，卡片 + 色块整体居中
// 小预览里卡片很小时，色块一排也跟着缩（不超过卡宽太多）
function glassLayout(W, H) {
  const w0 = Math.min(W - 44, 420, (H - 96) / 0.62), k = Math.max(0.5, Math.min(1, (W - 16) / 248, (w0 + 60) / 300));
  const w = Math.max(120, Math.min(W - 44, 420, (H - 22 - 74 * k) / 0.62)), h = w * 0.62;
  const top = Math.max(8, (H - (h + 74 * k)) / 2), cy = top + h / 2;
  return { w, h, cx: W / 2, cy, palY: cy + h / 2 + 46 * k, palK: k };
}

// —— 小程序接线 ——
Component({
  properties: { height: { type: Number, value: 420 }, autoplay: { type: Boolean, value: true } },
  data: { h: 420, cardSt: '', cardTf: 'none', cardBg: '', txtSt: '', rowSt: '', starSt: '', l4St: '', lbSt: '', balSt: '', tierSt: '', palSt: '',
    l4: '4808', bal: '¥1,046.20', tier: '金卡', tierOp: 1, swTf: ['none', 'none', 'none', 'none'], ringX: 5 },
  lifetimes: {
    ready() {
      this.M = makeGlass({ autoplay: this.data.autoplay });
      this.prev = {};
      this.createSelectorQuery().select('.c-gc').boundingClientRect(r => {
        const H = this.data.height, L = glassLayout(r.width, H), { w, h } = L;
        this.L = L;
        // 文字都按卡宽算：参考实现的字号、留白比例
        this.setData({
          h: H,
          cardSt: `width: ${w}px; height: ${h}px; border-radius: ${w * 0.062}px`,
          txtSt: `padding-left: ${w * 0.062}px`,
          rowSt: `margin-top: ${h * 0.115}px`,
          starSt: `font-size: ${w * 0.028}px`, l4St: `font-size: ${w * 0.043}px; margin-left: ${w * 0.022}px`,
          lbSt: `font-size: ${w * 0.033}px; margin-top: ${h * 0.135}px`, balSt: `font-size: ${w * 0.074}px; margin-top: ${h * 0.005}px`,
          tierSt: `font-size: ${w * 0.030}px; margin-bottom: ${h * 0.095}px`,
          palSt: `transform: translate(${L.cx - 124}px, ${L.palY - 28}px) scale(${L.palK})`,
        }, () => {
          this.createSelectorQuery().select('#gc-gl').fields({ node: true }).exec(res => {
            const canvas = res[0] && res[0].node;
            const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync();
            const dpr = Math.min(2, info.pixelRatio || 2);
            this.canvas = canvas;
            if (canvas) {
              canvas.width = Math.round(w * dpr); canvas.height = Math.round(h * dpr);
              try { this.draw = makeGL(canvas.getContext('webgl')); } catch (e) { this.draw = null; }
            }
            this.loop();
          });
        });
      }).exec();
    },
    detached() { this.dead = true; }
  },
  methods: {
    loop() {
      if (this.dead) return;
      const now = this.M.now(); this.M.step(now);
      const v = this.M.view(now), L = this.L, sx = i => i * 62;
      if (this.draw) this.draw(this.canvas.width, this.canvas.height, v);
      const d = {
        // 倾斜：绕竖轴 tilt.x × 14°、绕横轴 −tilt.y × 14°（透视距离 = 卡宽 × 2）
        cardTf: `translate(${(L.cx - L.w / 2).toFixed(1)}px, ${(L.cy - L.h / 2).toFixed(1)}px) perspective(${(L.w * 2).toFixed(0)}px) rotateY(${(v.tl[0] * 14).toFixed(2)}deg) rotateX(${(-v.tl[1] * 14).toFixed(2)}deg)`,
        l4: v.l4, bal: v.bal, tier: v.tier, tierOp: v.tierOp.toFixed(2),
        ringX: (5 + sx(v.ph.from) + (sx(v.ph.to) - sx(v.ph.from)) * v.ring).toFixed(1),
      };
      if (!this.draw) {   // 没有 WebGL：用三段渐变代替
        const c = i => { const x = rgb(v.a.c[i]), y = rgb(v.b.c[i]); return 'rgb(' + x.map((q, k) => Math.round((q + (y[k] - q) * v.p) * 255)).join(',') + ')'; };
        d.cardBg = `background: linear-gradient(135deg, ${c(0)}, ${c(1)} 55%, ${c(2)})`;
      }
      for (let i = 0; i < 4; i++) d[`swTf[${i}]`] = i === v.ph.to ? `scale(${(1 - 0.07 * v.press).toFixed(3)})` : 'none';
      // 只把变了的 setData 过去
      const out = {}; let n = 0;
      for (const k in d) if (this.prev[k] !== d[k]) { this.prev[k] = d[k]; out[k] = d[k]; n++; }
      if (n) this.setData(out);
      if (this.canvas && this.canvas.requestAnimationFrame) this.canvas.requestAnimationFrame(() => this.loop());
      else setTimeout(() => this.loop(), 16);
    },
    // 拖动卡片 = 倾斜（松手弹回）；轻点 = 换下一套
    onCardStart(e) { const t = e.touches[0]; this.x0 = t.clientX; this.y0 = t.clientY; this.dx = 0; this.dy = 0; this.M.drag(0, 0); },
    onCardMove(e) { const t = e.touches[0]; this.dx = t.clientX - this.x0; this.dy = t.clientY - this.y0; this.M.drag(this.dx, this.dy); },
    onCardEnd(e) {
      this.M.release();
      if (e.type === 'touchend' && Math.abs(this.dx) + Math.abs(this.dy) < 8 && this.M.next()) wx.vibrateShort({ type: 'light' });
    },
    onSwatch(e) { if (this.M.select(+e.currentTarget.dataset.i)) wx.vibrateShort({ type: 'light' }); }
  }
})
