// 需要基础库 2.9.0 及以上（canvas 2d）
// 例子：钱包 App 的「我的银行卡」。四张色块卡片横向弹性滑切（滑得快时卡片会倾斜、被挤扁）；
// 卡片背后藏着一条深色「抽屉」，停稳时从左边探出来；点卡片，抽屉铺满整屏变成输卡号的数字键盘，往下拉收起。
// 5.5 秒自动循环；一碰就接管，停手 3.2 秒回到自动。颜色、弹簧、布局照搬参考实现
const SW = 393, SH = 852, LOOP = 5.5;
const L = { W: SW, H: SH };
L.cardW = L.W * 0.70; L.cardH = L.cardW * 1.15; L.spacing = L.cardW + L.W * 0.055; L.slotX = L.W * 0.525; L.slotY = L.H * 0.47;
L.radius = L.cardW * 0.088; L.peekOut = L.W * 0.092; L.tabW = L.cardW * 0.55; L.tabH = L.cardH * 0.70;
L.keyCenter = k => k === 0 ? [L.W * 0.5, L.H * (0.335 + 3 * 0.128)] : [L.W * (0.17 + 0.33 * ((9 - k) % 3)), L.H * (0.335 + 0.128 * Math.floor((9 - k) / 3))];
const CARDS = [[[0.933, 0.510, 0.220], '8279', '¥2750.32'], [[0.376, 0.863, 0.784], '4108', '¥4279.91'], [[0.365, 0.498, 0.518], '5949', '¥1845.63'], [[0.655, 0.520, 0.600], '3360', '¥962.47']];
const NAVY = 'rgb(7,3,51)', MONO = 'ui-monospace,"SF Mono",Menlo,Consolas,monospace', SANS = '"PingFang SC","Noto Sans SC",system-ui,sans-serif';
const clamp01 = x => Math.min(1, Math.max(0, x)), lerp = (a, b, t) => a + (b - a) * t, smooth = (a, b, x) => { const t = clamp01((x - a) / (b - a)); return t * t * (3 - 2 * t); };
const rgba = (c, a = 1) => `rgba(${Math.round(c[0] * 255)},${Math.round(c[1] * 255)},${Math.round(c[2] * 255)},${clamp01(a).toFixed(4)})`;
const spring = x => ({ x, v: 0, target: x });
const sstep = (s, h, w, z) => { const a = -w * w * (s.x - s.target) - 2 * z * w * s.v; s.v += a * h; s.x += s.v * h; };

// —— 模拟：脚本自动演示 / 手动 ——
function makePeel({ onTick, onSnap, onOpen } = {}) {
  const script = [[0.45, 'p', 1], [1.05, 'p', 2], [1.65, 'p', 1], [2.25, 'p', 0], [2.90, 'open'], [3.55, 'k', 8], [3.80, 'k', 2], [4.05, 'k', 7], [4.30, 'k', 9], [4.62, 'close']];
  const S = { page: spring(0), peek: spring(1), open: spring(0), keyTimes: new Array(10).fill(-100), typed: '', now: 0, last: -1, autoStart: -1, auto: true, evIndex: 0, lastLoopT: 0,
    touching: false, dragPage: false, dragOpen: false, startP: 0, lastTouch: 0, returning: false, x0: 0, y0: 0, vx: 0, vy: 0, lx: 0, ly: 0, lt: 0 };
  const isOpenT = () => S.open.target > 0.5;
  const press = k => { S.keyTimes[k] = S.now; if (S.typed.length >= 16) S.typed = ''; S.typed += k; };
  const fire = e => { if (e[1] === 'p') S.page.target = e[2]; else if (e[1] === 'open') S.open.target = 1; else if (e[1] === 'close') S.open.target = 0; else press(e[2]); };
  S.step = t => {
    S.now = t; if (S.last < 0) { S.last = t; S.autoStart = t + 0.85; }
    let dt = Math.min(t - S.last, 0.05); S.last = t;
    if (S.auto && t >= S.autoStart) {
      const lt = (t - S.autoStart) % LOOP;
      if (lt < S.lastLoopT) { S.evIndex = 0; S.typed = ''; }
      S.lastLoopT = lt;
      while (S.evIndex < script.length && script[S.evIndex][0] <= lt) { fire(script[S.evIndex]); S.evIndex++; }
    } else if (!S.auto && !S.touching) {
      if (!S.returning && t - S.lastTouch > 3.2) { S.returning = true; S.page.target = 0; S.open.target = 0; }
      if (S.returning && Math.abs(S.page.x) < 0.003 && Math.abs(S.page.v) < 0.01 && Math.abs(S.open.x) < 0.003 && Math.abs(S.open.v) < 0.01 && Math.abs(S.peek.x - 1) < 0.01) {
        S.auto = true; S.returning = false; S.autoStart = t; S.evIndex = 0; S.lastLoopT = 0; S.typed = '';
      }
    }
    const moving = S.dragPage || Math.abs(S.page.x - S.page.target) > 0.10;
    S.peek.target = moving ? 0 : 1;
    while (dt > 1e-6) {
      const h = Math.min(1 / 240, dt);
      if (!S.dragPage) sstep(S.page, h, 13.5, 0.66);
      sstep(S.peek, h, S.peek.target > 0.5 ? 17 : 26, S.peek.target > 0.5 ? 0.42 : 0.9);
      if (!S.dragOpen) { if (S.open.target > 0.5) sstep(S.open, h, 11.5, 0.74); else sstep(S.open, h, 13.5, 0.64); }
      dt -= h;
    }
  };
  const rubber = d => 0.45 * (1 - Math.exp(-d * 1.6));
  S.down = (x, y, t) => { S.touching = true; S.auto = false; S.returning = false; S.dragPage = false; S.dragOpen = false; S.startP = S.page.x; S.lastTouch = S.now; S.x0 = x; S.y0 = y; S.lx = x; S.ly = y; S.lt = t; S.vx = 0; S.vy = 0; };
  S.move = (x, y, t) => {
    if (!S.touching) return; S.lastTouch = S.now;
    if (t > S.lt) { const k = 0.5; S.vx = S.vx * (1 - k) + (x - S.lx) / (t - S.lt) * k; S.vy = S.vy * (1 - k) + (y - S.ly) / (t - S.lt) * k; S.lx = x; S.ly = y; S.lt = t; }
    const tw = x - S.x0, th = y - S.y0;
    if (isOpenT() || S.dragOpen) {
      if (S.dragOpen || (th > 12 && Math.abs(th) > Math.abs(tw))) { S.dragOpen = true; S.open.x = 1 - Math.max(0, th - 12) / (L.H * 0.62); S.open.v = 0; }
    } else if (S.open.x < 0.3) {
      if (S.dragPage || Math.abs(tw) > 8) {
        S.dragPage = true; let p = S.startP - tw / L.spacing; const maxP = CARDS.length - 1;
        if (p < 0) p = -rubber(-p); if (p > maxP) p = maxP + rubber(p - maxP);
        S.page.v = 0; S.page.x = p;
      }
    }
  };
  S.up = (x, y, t) => {
    if (!S.touching) return; S.touching = false; S.lastTouch = S.now;
    if (t - S.lt > 0.08) { S.vx = 0; S.vy = 0; }   // 停住再松手：没有惯性
    const maxP = CARDS.length - 1, tw = x - S.x0;
    if (S.dragOpen) {
      S.dragOpen = false; const closing = S.open.x < 0.72 || S.vy > 500;
      S.open.target = closing ? 0 : 1; S.open.v = -S.vy / (L.H * 0.62); if (closing) onOpen && onOpen(false); return;
    }
    if (S.dragPage) {
      S.dragPage = false; const base = Math.round(S.startP), proj = S.startP - (tw + S.vx * 0.25) / L.spacing;
      let tg = Math.min(Math.max(Math.round(proj), base - 1), base + 1); tg = Math.min(Math.max(tg, 0), maxP);
      if (tg !== base) onSnap && onSnap();
      S.page.target = tg; S.page.v = -S.vx / L.spacing; return;
    }
    if (isOpenT()) {   // 点数字 / 点上下空白收起
      let best = -1, bestD = 1e9;
      for (let k = 0; k <= 9; k++) { const c = L.keyCenter(k), d = Math.hypot(c[0] - x, c[1] - y); if (d < bestD) { bestD = d; best = k; } }
      if (bestD < L.W * 0.15) { press(best); onTick && onTick(); }
      else if (y < L.H * 0.13 || y > L.H * 0.88) { S.open.target = 0; onOpen && onOpen(false); }
    } else {
      const cur = S.page.target, cardLeft = L.slotX - L.cardW / 2, cardRight = L.slotX + L.cardW / 2;
      if (x > cardRight + 4) { if (cur < maxP) onSnap && onSnap(); S.page.target = Math.min(cur + 1, maxP); }
      else if (x < cardLeft - L.peekOut - 6) { if (cur > 0) onSnap && onSnap(); S.page.target = Math.max(cur - 1, 0); }
      else { S.open.target = 1; onOpen && onOpen(true); }
    }
  };
  return S;
}

// —— 绘制 ——
function rrect(c, x, y, w, h, r) { r = Math.max(0, Math.min(r, w / 2, h / 2)); c.beginPath(); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r); c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath(); }
// 数字键盘（画在 W × H 的坐标里）
function drawKeypad(c, S, bright) {
  const W = L.W, H = L.H, fg = 0.38 + 0.62 * bright, empty = S.typed === '';
  const title = empty ? '输入卡号' : S.typed.replace(/(\d{4})(?=\d)/g, '$1 ');
  c.font = empty ? `400 ${W * 0.040}px ${SANS}` : `500 ${W * 0.052}px ${MONO}`; c.textAlign = 'center'; c.textBaseline = 'middle';
  c.fillStyle = `rgba(255,255,255,${((empty ? 0.72 : 1) * fg).toFixed(3)})`; c.fillText(title, W * 0.5, H * 0.215);
  const prog = Math.min(S.typed.length, 16) / 16;   // 输入进度细线
  rrect(c, W * 0.28, H * 0.252 - 1, W * 0.44, 2, 1); c.fillStyle = `rgba(255,255,255,${(0.10 * fg).toFixed(3)})`; c.fill();
  if (prog > 0) { rrect(c, W * 0.28, H * 0.252 - 1, W * 0.44 * prog, 2, 1); c.fillStyle = rgba([0.933, 0.510, 0.220], 0.95 * fg); c.fill(); }
  for (let k = 0; k <= 9; k++) {
    const [x, y] = L.keyCenter(k), age = S.now - S.keyTimes[k], pulse = age < 0 ? 0 : Math.exp(-age * 5.5), ring = age < 0 ? 0 : Math.min(age * 3.2, 1);
    if (pulse > 0.003) { c.beginPath(); c.arc(x, y, W * 0.105 * (0.72 + 0.42 * ring), 0, Math.PI * 2); c.fillStyle = `rgba(255,255,255,${(0.16 * pulse).toFixed(3)})`; c.fill(); }
    const sc = 1 - 0.20 * Math.exp(-Math.max(age, 0) * 11) + 0.10 * pulse;
    c.save(); c.translate(x, y); c.scale(sc, sc); c.font = `400 ${W * 0.078}px ${MONO}`; c.fillStyle = `rgba(255,255,255,${fg.toFixed(3)})`; c.fillText(String(k), 0, 0); c.restore();
  }
}
// 一张卡：先按速度挤扁，再绕 y 轴倾斜（带透视，透视距离 = 卡片长边 / 0.55）
function drawCard(c, i, cx, cy, active, squish, tilt, dpr) {
  const [col, num, bal] = CARDS[i], m = 0.26 + 0.74 * active, fill = [1 + (col[0] - 1) * m, 1 + (col[1] - 1) * m, 1 + (col[2] - 1) * m];
  const sx = squish, sy = 1 - (1 - squish) * 0.4, th = tilt * Math.PI / 180, cs = Math.cos(th), sn = Math.sin(th), D = Math.max(L.cardW, L.cardH) / 0.55;
  const P = (lx, ly) => { lx *= sx; ly *= sy; const z = -lx * sn, s = D / (D - z); return [cx + lx * cs * s, cy + ly * s]; };
  const w2 = L.cardW / 2, h2 = L.cardH / 2, r = L.radius;
  c.beginPath();
  for (const [ox, oy, a0] of [[w2 - r, -h2 + r, -90], [w2 - r, h2 - r, 0], [-w2 + r, h2 - r, 90], [-w2 + r, -h2 + r, 180]])
    for (let j = 0; j <= 6; j++) { const a = (a0 + 15 * j) * Math.PI / 180, p = P(ox + Math.cos(a) * r, oy + Math.sin(a) * r); j || a0 !== -90 ? c.lineTo(p[0], p[1]) : c.moveTo(p[0], p[1]); }
  c.closePath();
  c.save();
  if (active > 0.01) { c.shadowColor = rgba(col, 0.22 * active); c.shadowBlur = 16 * dpr; c.shadowOffsetY = 10 * dpr; }
  c.fillStyle = rgba(fill); c.fill(); c.restore();
  // 文字：在文字位置按投影求一个局部仿射，跟着卡片一起歪
  const text = (s, ax, ay, size, align, base, alpha) => {
    const p0 = P(ax, ay), p1 = P(ax + 1, ay), p2 = P(ax, ay + 1);
    c.save(); c.setTransform((p1[0] - p0[0]) * dpr, (p1[1] - p0[1]) * dpr, (p2[0] - p0[0]) * dpr, (p2[1] - p0[1]) * dpr, p0[0] * dpr, p0[1] * dpr);
    c.font = `700 ${size}px ${MONO}`; c.textAlign = align; c.textBaseline = base; c.fillStyle = `rgba(255,255,255,${alpha})`; c.fillText(s, 0, 0); c.restore();
  };
  text('**** **** **** ' + num, w2 - L.cardW * 0.11, -h2 + L.cardH * 0.075, L.W * 0.031, 'right', 'top', 0.95);
  text(bal, -w2 + L.cardW * 0.11, h2 - L.cardH * 0.075, L.W * 0.049, 'left', 'bottom', 1);
}
function drawPeel(c, S, dpr) {
  const W = L.W, H = L.H, p = S.page.x, pv = S.page.v, o = S.open.x, peek = S.peek.x;
  const tilt = Math.max(-12, Math.min(12, -pv * 3.4)), squish = 1 - 0.035 * Math.min(Math.abs(pv) / 5, 1), slide = o * W * 1.02, cardsOpacity = 1 - smooth(0.25, 1.0, o);
  c.setTransform(dpr, 0, 0, dpr, 0, 0); c.fillStyle = '#fff'; c.fillRect(0, 0, W, H);
  // 抽屉：从当前卡片背后的小标签，长到铺满整屏
  const n = Math.min(Math.max(Math.round(p), 0), CARDS.length - 1), ownerX = L.slotX + (n - p) * L.spacing, cardLeft = ownerX - L.cardW / 2;
  const tabLeft = cardLeft + lerp(L.cardW * 0.07, -L.peekOut, peek), tabTop = L.slotY - L.tabH / 2, bleed = 3, e = o;
  const rx = lerp(tabLeft, -bleed, e), ry = lerp(tabTop, -bleed, e), rw = Math.max(8, lerp(L.tabW, W + bleed * 2, e)), rh = Math.max(8, lerp(L.tabH, H + bleed * 2, e));
  const rr = lerp(L.radius, 0, smooth(0.0, 0.92, o)), contentScale = Math.min(1, rw / W), contentOpacity = smooth(0.30, 0.80, o), bright = smooth(0.80, 1.0, o);
  c.save(); rrect(c, rx, ry, rw, rh, rr); c.fillStyle = NAVY; c.fill(); c.clip();
  if (contentOpacity > 0.003) { c.globalAlpha = contentOpacity; c.translate(rx + rw / 2, ry + rh / 2); c.scale(contentScale, contentScale); c.translate(-W / 2, -H / 2); drawKeypad(c, S, bright); }
  c.restore();
  // 卡片
  if (cardsOpacity > 0.003) {
    c.save(); c.globalAlpha = cardsOpacity;
    for (let i = 0; i < CARDS.length; i++) { const d = i - p; drawCard(c, i, L.slotX + d * L.spacing + slide, L.slotY, 1 - Math.min(1, Math.abs(d)), squish, tilt, dpr); }
    c.restore();
  }
}
function peelFit(W, H) { const k = Math.min((H - 24) / SH, (W * 0.9) / SW, 1); return { k, ox: (W - SW * k) / 2, oy: (H - SH * k) / 2 }; }

// —— 小程序接线 ——
Component({
  properties: { height: { type: Number, value: 640 } },
  data: { h: 640, scr: '' },
  lifetimes: {
    ready() {
      this.S = makePeel({ onTick: () => wx.vibrateShort({ type: 'light' }), onSnap: () => wx.vibrateShort({ type: 'light' }), onOpen: () => wx.vibrateShort({ type: 'medium' }) });
      this.createSelectorQuery().select('.c-pel').boundingClientRect(r => {
        const H = this.data.height, F = peelFit(r.width, H);
        this.F = F;
        this.setData({ h: H, scr: `width: ${SW}px; height: ${SH}px; transform: translate(${F.ox}px, ${F.oy}px) scale(${F.k})` }, () => {
          this.measureRect();
          this.createSelectorQuery().select('#pl-cv').fields({ node: true }).exec(res => {
            const canvas = res[0] && res[0].node; if (!canvas) return;
            const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync();
            this.dpr = Math.max(0.5, Math.min(2, info.pixelRatio || 2) * F.k);
            canvas.width = Math.round(SW * this.dpr); canvas.height = Math.round(SH * this.dpr);
            this.canvas = canvas; this.ctx = canvas.getContext('2d');
            this.loop();
          });
        });
      }).exec();
    },
    detached() { this.dead = true; }
  },
  methods: {
    now() { return Date.now() / 1000; },
    loop() {
      if (this.dead) return;
      this.S.step(this.now());
      drawPeel(this.ctx, this.S, this.dpr);
      this.canvas.requestAnimationFrame(() => this.loop());
    },
    measureRect() { this.createSelectorQuery().select('.pl-scr').boundingClientRect(r => { if (r) this.rect = r; }).exec(); },
    pt(t) { const r = this.rect || { left: 0, top: 0 }, k = this.F.k; return [(t.clientX - r.left) / k, (t.clientY - r.top) / k]; },
    onStart(e) { this.measureRect(); if (this.ctx) this.S.down(...this.pt(e.touches[0]), this.now()); },
    onMove(e) { if (this.ctx) this.S.move(...this.pt(e.touches[0]), this.now()); },
    onEnd(e) { if (this.ctx) this.S.up(...this.pt(e.changedTouches[0]), this.now()); }
  }
})
