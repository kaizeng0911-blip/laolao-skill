// 需要基础库 2.9.0 及以上（canvas 2d）
// 时长沿用参考实现：按满 1.9 秒，松手 0.45 秒退空，成功停 1.45 秒；演示循环 5.2 秒
const T = { hold: 1.9, drain: 0.45, success: 1.45, leadIn: 0.7, afterPress: 4.5, userPause: 3.0 };
const BTN_H = 64;
const HEAT = ['#8b5cf6', '#d946ef', '#ec4899'];   // 按住时灌进去的颜色：紫 → 品红 → 粉
const SEAL = ['#34d399', '#10b981'], SEAL_INK = '#053b26';
const COPY = {
  idle: { chip: '待提交', state: '待提交', hint: '按住 2 秒提交' },
  charging: { chip: '按住中', state: '待提交', hint: '中途松手就会取消' },
  success: { chip: '已提交', state: '已提交', hint: '已提交审核 · 随时可以撤回' }
};
COPY.draining = COPY.idle;
const clock = () => Date.now() / 1000;
const clamp01 = v => Math.min(1, Math.max(0, v)), lerp = (a, b, t) => a + (b - a) * t;
const sleep = s => new Promise(r => setTimeout(r, s * 1000));
const easeIn = t => clamp01(t) ** 2, easeOut = t => 1 - (1 - clamp01(t)) ** 2;
const easeInOut = t => { const x = clamp01(t); return x < 0.5 ? 2 * x * x : 1 - 2 * (1 - x) * (1 - x); };
// 有阻尼弹簧从 a 回到 b（SwiftUI Spring(response, dampingRatio)，起始速度 0）
const springAt = (a, b, resp, z, t) => {
  const w = 2 * Math.PI / resp, wd = w * Math.sqrt(1 - z * z);
  return b + (a - b) * Math.exp(-z * w * t) * (Math.cos(wd * t) + (z * w / wd) * Math.sin(wd * t));
};

function makeHold({ autoplay = true, onPress, onSuccess, onPhase } = {}) {
  const S = { phase: 'idle', anchorAt: 0, anchorP: 0, token: 0, touch: false, cancelled: false, pauseUntil: -Infinity, popAt: -10, dead: false };
  const chan = v => ({ v, vel: 0, mode: 'still', to: v, start: 0 });
  const C = { wk: chan(1), cs: chan(1), seal: chan(0), l0: chan(1), l1: chan(0), l2: chan(0), check: chan(0) };
  S.C = C;
  let last = clock();
  const spring = (c, to, [resp, damp]) => Object.assign(c, { mode: 'spring', to, k: (2 * Math.PI / resp) ** 2, d: 4 * Math.PI * damp / resp, start: clock() });
  const tween = (c, to, dur, ease, delay = 0) => Object.assign(c, { mode: 'tween', to, dur, ease, start: clock() + delay, from: null });
  function stepChan(c, dt, now) {
    if (c.mode === 'still' || now < c.start) return;
    if (c.mode === 'tween') {
      if (c.from === null) c.from = c.v;
      const u = (now - c.start) / c.dur; c.v = lerp(c.from, c.to, c.ease(u));
      if (u >= 1) { c.v = c.to; c.mode = 'still'; }
      return;
    }
    const h = dt / 4;
    for (let i = 0; i < 4; i++) { c.vel += (-c.k * (c.v - c.to) - c.d * c.vel) * h; c.v += c.vel * h; }
    if (Math.abs(c.v - c.to) < 1e-4 && Math.abs(c.vel) < 1e-3) { c.v = c.to; c.vel = 0; c.mode = 'still'; }
  }
  const raw = t => {
    const dt = t - S.anchorAt;
    if (S.phase === 'charging') return clamp01(S.anchorP + dt / T.hold);
    if (S.phase === 'draining') return Math.max(0, S.anchorP - dt / T.drain);
    return S.phase === 'success' ? 1 : 0;
  };
  // 进度不是纯匀速：62% 线性 + 38% smoothstep，开头和结尾稍微缓一点
  S.progress = t => { const p = raw(t), s = p * p * (3 - 2 * p); return 0.62 * p + 0.38 * s; };
  function setPhase(p) {
    S.phase = p;
    const ok = p === 'success', sp = ok ? [0.42, 0.58] : [0.50, 0.82];
    spring(C.wk, ok ? 0.76 : 1, sp); spring(C.cs, p === 'charging' ? 0.968 : 1, sp);   // 成功时缩到 76% 宽；按住时整体缩到 0.968
    tween(C.seal, ok ? 1 : 0, ok ? 0.12 : 0.4, ok ? easeOut : easeInOut);
    tween(C.l0, p === 'idle' || p === 'draining' ? 1 : 0, 0.18, easeInOut);
    tween(C.l1, p === 'charging' ? 1 : 0, 0.18, easeInOut);
    tween(C.l2, ok ? 1 : 0, 0.18, easeInOut);
    if (ok) tween(C.check, 1, 0.4, easeOut, 0.16); else tween(C.check, 0, 0.15, easeIn);
    if (onPhase) onPhase(p);
  }
  function beginCharge() {
    if (S.phase !== 'idle' && S.phase !== 'draining') return;
    const t = clock(); S.anchorP = raw(t); S.anchorAt = t; setPhase('charging');
    if (onPress) onPress();
    const mine = ++S.token;
    setTimeout(() => { if (mine === S.token && S.phase === 'charging') complete(); }, (1 - S.anchorP) * T.hold * 1000);
  }
  function releaseCharge() {
    if (S.phase !== 'charging') return;
    const t = clock(); S.anchorP = raw(t); S.anchorAt = t; setPhase('draining');
    const mine = ++S.token;
    setTimeout(() => { if (mine === S.token && S.phase === 'draining') { S.anchorP = 0; setPhase('idle'); } }, S.anchorP * T.drain * 1000 + 20);
  }
  function complete() {
    S.anchorP = 1; S.anchorAt = clock(); S.popAt = clock(); setPhase('success');
    if (onSuccess) onSuccess();
    const mine = ++S.token;
    setTimeout(() => { if (mine === S.token && S.phase === 'success') { S.anchorP = 0; setPhase('idle'); } }, T.success * 1000);
  }
  // 成功瞬间压扁再弹回：横向 0.11 秒到 1.07、纵向到 0.88，再用弹簧回到 1
  S.pop = t => {
    const u = t - S.popAt;
    if (u < 0 || u > 1.2) return [1, 1];
    if (u < 0.11) { const e = easeInOut(u / 0.11); return [lerp(1, 1.07, e), lerp(1, 0.88, e)]; }
    return [springAt(1.07, 1, 0.30, 0.42, u - 0.11), springAt(0.88, 1, 0.32, 0.38, u - 0.11)];
  };
  S.step = () => {
    const now = clock(), dt = Math.min(0.05, Math.max(0, now - last)); last = now;
    for (const k in C) stepChan(C[k], dt, now);
  };
  // 手势：按下开始灌；手指移出按钮外 30 以外算放弃；松手退空
  S.down = () => { S.touch = true; S.cancelled = false; S.pauseUntil = Infinity; beginCharge(); };
  S.move = inside => { if (S.touch && !S.cancelled && !inside) { S.cancelled = true; releaseCharge(); } };
  S.up = () => {
    if (!S.touch) return;
    S.touch = false; S.pauseUntil = clock() + T.userPause;
    if (!S.cancelled) releaseCharge();
  };
  S.kill = () => { S.dead = true; S.token++; };
  if (autoplay) (async () => {   // 演示：没人碰时每 5.2 秒自己按一次
    while (!S.dead) {
      await sleep(T.leadIn); if (S.dead) return;
      if (clock() < S.pauseUntil || S.phase !== 'idle' || S.touch) continue;
      beginCharge();
      await sleep(T.afterPress);
    }
  })();
  return S;
}

// —— 画按钮：g 已经按像素比缩放；(ox, oy) 是按钮左上角在画布里的位置，W 是按钮宽 ——
function capsule(g, x, y, w, h) {
  const r = Math.min(h, w) / 2;
  g.beginPath(); g.moveTo(x + r, y); g.arcTo(x + w, y, x + w, y + h, r); g.arcTo(x + w, y + h, x, y + h, r);
  g.arcTo(x, y + h, x, y, r); g.arcTo(x, y, x + w, y, r); g.closePath();
}
// 液面：从左边灌到一条会动的波浪线；两头波浪变小，空和满的时候边缘是直的
function liquid(g, w, h, p, time, amp0, lead) {
  g.beginPath();
  if (p <= 0.002) return false;
  if (p >= 0.998) { g.rect(0, 0, w, h); return true; }
  const env = Math.min(1, p * 7) * Math.min(1, (1 - p) * 9), amp = amp0 * env, front = w * p + lead * env;
  g.moveTo(0, 0);
  for (let i = 0; i <= 26; i++) {
    const f = i / 26;
    const x = front + Math.sin(f * Math.PI * 2.3 + time * 5.2) * amp + Math.sin(f * Math.PI * 4.6 - time * 3.4) * amp * 0.45 + Math.sin(f * Math.PI) * amp * 0.9;
    g.lineTo(x, h * f);
  }
  g.lineTo(0, h); g.closePath();
  return true;
}
const hasFilter = g => typeof g.filter === 'string';
// 模糊光晕：支持 filter 就用 blur，不支持（部分小程序）就用投影代替
function glow(g, x, y, w, h, fill, alpha, blur, px) {
  if (alpha <= 0.003) return;
  g.save(); g.globalAlpha = alpha;
  if (hasFilter(g)) { g.filter = `blur(${blur}px)`; capsule(g, x, y, w, h); g.fillStyle = fill; g.fill(); }
  else { g.shadowColor = typeof fill === 'string' ? fill : HEAT[1]; g.shadowBlur = blur * 2 * px; g.shadowOffsetX = 10000 * px; capsule(g, x - 10000, y, w, h); g.fill(); }
  g.restore();
}
function drawHold(g, S, W, ox, oy, px, fonts) {
  const H = BTN_H, C = S.C, t = clock(), time = t % 600, p = S.progress(t);
  const sealed = S.phase === 'success', charging = S.phase === 'charging', charge = sealed ? 0 : p;
  const sealK = clamp01((1 - C.wk.v) / 0.24), pressK = clamp01((1 - C.cs.v) / 0.032);
  g.save(); g.translate(ox, oy);
  const [sx, sy] = S.pop(t);
  g.translate(W / 2, H / 2); g.scale(sx, sy); g.translate(-W / 2, -H / 2);
  if (charge > 0.002) {   // 灌进去的部分上方飘着一层暖光
    const gw = Math.max(W * charge, 1), gr = g.createLinearGradient(0, 0, gw, 0);
    HEAT.forEach((c, i) => gr.addColorStop(i / 2, c));
    glow(g, 0, H * 0.15 - 9, gw, H * 0.7, gr, charge * 0.62, 18, px);
  }
  glow(g, W * 0.2, H * 0.15 - 4, W * 0.6, H * 0.7, SEAL[0], sealK * 0.42, 22, px);
  // 胶囊：宽度、按压缩放、快满时的细微抖动
  const cw = W * C.wk.v, sc = (1 - 0.022 * charge) * C.cs.v;
  let tx = 0, ty = 0;
  if (charging) {
    const a = Math.pow(charge, 1.6) * 1.25;
    tx = Math.sin(time * 61) * a + Math.sin(time * 37) * a * 0.4; ty = Math.cos(time * 53) * a * 0.55;
  }
  g.translate(W / 2 + tx, H / 2 + ty); g.scale(sc, sc); g.translate(-cw / 2, -H / 2);
  const base = g.createLinearGradient(0, 0, 0, H); base.addColorStop(0, '#2b2b35'); base.addColorStop(1, '#17171c');
  g.save(); g.shadowColor = 'rgba(20,10,40,.28)'; g.shadowBlur = lerp(20, 8, pressK) * px; g.shadowOffsetY = lerp(6, 2, pressK) * px;
  capsule(g, 0, 0, cw, H); g.fillStyle = base; g.fill(); g.restore();
  g.save(); capsule(g, 0, 0, cw, H); g.clip();
  if (!sealed) {
    const heat = g.createLinearGradient(0, 0, cw, 0); HEAT.forEach((c, i) => heat.addColorStop(i / 2, c));
    if (liquid(g, cw, H, p, time * 0.8 + 1.7, 7, 9)) { g.globalAlpha = 0.42; g.fillStyle = heat; g.fill(); g.globalAlpha = 1; }   // 走在前面的一层浅色浪头
    if (liquid(g, cw, H, p, time, 5, 0)) {
      g.fillStyle = heat; g.fill();
      g.save(); g.clip();
      const sh = g.createLinearGradient(0, 0, 0, H);
      sh.addColorStop(0, 'rgba(255,255,255,.30)'); sh.addColorStop(0.48, 'rgba(255,255,255,.04)'); sh.addColorStop(1, 'rgba(0,0,0,.14)');
      g.fillStyle = sh; g.fillRect(0, 0, cw, H); g.restore();
    }
  }
  if (C.seal.v > 0.002) {   // 成功：换成绿色
    g.globalAlpha = C.seal.v;
    const sg = g.createLinearGradient(0, 0, 0, H); sg.addColorStop(0, SEAL[0]); sg.addColorStop(1, SEAL[1]);
    g.fillStyle = sg; g.fillRect(0, 0, cw, H);
    const hl = g.createLinearGradient(0, 0, 0, H / 2); hl.addColorStop(0, 'rgba(255,255,255,.28)'); hl.addColorStop(1, 'rgba(255,255,255,0)');
    g.fillStyle = hl; g.fillRect(0, 0, cw, H / 2); g.globalAlpha = 1;
  }
  // 文字
  g.textBaseline = 'middle';
  if (C.l0.v > 0.01) {   // 待按：一个按压图标 + 「按住提交审核」
    g.globalAlpha = C.l0.v; g.font = fonts.label; g.fillStyle = '#f3f4f7';
    const txt = '按住提交审核', tw = g.measureText(txt).width, x0 = (cw - (16 + 9 + tw)) / 2;
    g.strokeStyle = '#f0abfc'; g.lineWidth = 1.8; g.beginPath(); g.arc(x0 + 8, H / 2, 7, 0, Math.PI * 2); g.stroke();
    g.fillStyle = '#f0abfc'; g.beginPath(); g.arc(x0 + 8, H / 2, 3.2, 0, Math.PI * 2); g.fill();
    g.fillStyle = '#f3f4f7'; g.fillText(txt, x0 + 25, H / 2);
  }
  if (C.l1.v > 0.01) {   // 按住中：「继续按住」+ 百分比
    g.globalAlpha = C.l1.v; g.save(); g.shadowColor = 'rgba(0,0,0,.28)'; g.shadowBlur = 6 * px; g.shadowOffsetY = 1 * px;
    g.fillStyle = '#fff'; g.font = fonts.label; g.textAlign = 'left'; g.fillText('继续按住', 26, H / 2);
    g.font = fonts.mono; g.textAlign = 'right'; g.globalAlpha = C.l1.v * 0.9; g.fillText(Math.round(p * 100) + '%', cw - 26, H / 2);
    g.restore(); g.textAlign = 'left';
  }
  if (C.l2.v > 0.01) {   // 成功：画出来的对勾 + 「已提交」
    const s = lerp(0.86, 1, C.l2.v);
    g.globalAlpha = C.l2.v; g.font = fonts.bold;
    const txt = '已提交', tw = g.measureText(txt).width, x0 = (cw - (20 + 9 + tw)) / 2;
    g.save(); g.translate(cw / 2, H / 2); g.scale(s, s); g.translate(-cw / 2, -H / 2);
    const pts = [[0.14, 0.54], [0.40, 0.79], [0.87, 0.24]].map(([a, b]) => [x0 + 20 * a, H / 2 - 10 + 20 * b]);
    const L1 = Math.hypot(pts[1][0] - pts[0][0], pts[1][1] - pts[0][1]), L2 = Math.hypot(pts[2][0] - pts[1][0], pts[2][1] - pts[1][1]);
    let rest = (L1 + L2) * C.check.v;
    if (rest > 0.01) {
      g.strokeStyle = SEAL_INK; g.lineWidth = 3; g.lineCap = 'round'; g.lineJoin = 'round'; g.beginPath(); g.moveTo(...pts[0]);
      const k1 = Math.min(1, rest / L1); g.lineTo(lerp(pts[0][0], pts[1][0], k1), lerp(pts[0][1], pts[1][1], k1)); rest -= L1;
      if (rest > 0) { const k2 = Math.min(1, rest / L2); g.lineTo(lerp(pts[1][0], pts[2][0], k2), lerp(pts[1][1], pts[2][1], k2)); }
      g.stroke();
    }
    g.fillStyle = SEAL_INK; g.fillText(txt, x0 + 29, H / 2);
    g.restore();
  }
  g.globalAlpha = 1;
  g.restore();   // 结束裁剪
  const rim = g.createLinearGradient(0, 0, 0, H);   // 顶边一圈亮线
  rim.addColorStop(0, `rgba(255,255,255,${lerp(0.16, 0.45, sealK)})`); rim.addColorStop(1, 'rgba(255,255,255,.03)');
  capsule(g, 0.45, 0.45, cw - 0.9, H - 0.9); g.strokeStyle = rim; g.lineWidth = 0.9; g.stroke();
  g.restore();
}

// —— 小程序接线 ——
Component({
  properties: { autoplay: { type: Boolean, value: true } },
  data: { phase: 'idle', copy: COPY.idle, cardW: 320, btnW: 280 },
  lifetimes: {
    ready() {
      const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync()
      this.createSelectorQuery().select('.c-hf').boundingClientRect(r => {
        const cardW = Math.min(r.width * 0.9, 430), btnW = cardW - 40   // 卡片宽 = min(宽×0.9, 430)
        this.setData({ cardW, btnW }, () => this.initCanvas(Math.min(2, info.pixelRatio), btnW))
      }).exec()
    },
    detached() { this.dead = true; if (this.hold) this.hold.kill() }
  },
  methods: {
    initCanvas(dpr, btnW) {
      this.createSelectorQuery().select('#hf').fields({ node: true }).exec(res => {
        const node = res[0].node
        node.width = (btnW + 48) * dpr; node.height = 144 * dpr
        const g = node.getContext('2d')
        const fonts = { label: '600 17px sans-serif', bold: 'bold 17px sans-serif', mono: '600 15px monospace' }
        this.hold = makeHold({
          autoplay: this.data.autoplay,
          onPress: () => wx.vibrateShort({ type: 'light' }),
          onSuccess: () => wx.vibrateShort({ type: 'heavy' }),
          onPhase: p => this.setData({ phase: p, copy: COPY[p] })
        })
        const loop = () => {
          if (this.dead) return
          this.hold.step()
          g.setTransform(dpr, 0, 0, dpr, 0, 0); g.clearRect(0, 0, btnW + 48, 144)
          drawHold(g, this.hold, btnW, 24, 40, dpr, fonts)
          node.requestAnimationFrame(loop)
        }
        loop()
      })
    },
    onDown() {
      if (!this.hold) return
      this.hold.down()
      this.rect = null
      this.createSelectorQuery().select('.hf-btn').boundingClientRect(r => { this.rect = r }).exec()
    },
    // 手指移出按钮四周 30px 以外就算放弃
    onMove(e) {
      if (!this.hold || !this.rect) return
      const t = e.touches[0], r = this.rect
      this.hold.move(t.clientX > r.left - 30 && t.clientX < r.right + 30 && t.clientY > r.top - 30 && t.clientY < r.bottom + 30)
    },
    onUp() { if (this.hold) this.hold.up() }
  }
})
