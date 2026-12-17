// 需要基础库 2.9.0 及以上（canvas 2d）
// 例子：喝水打卡。每点一下喝一杯，数字像滚轮一样往上翻、水位涨一格；满 8 杯后再点会把水放掉
// 颜色、弹簧、时序都沿用参考实现。整个画面是「纯函数时间线」：给一个时间就能算出这一帧
const LOOP = 16 / 3, DRAIN = 0.8, IDLE = 3.2, TAIL = 1.1;   // 演示 5.33 秒一轮；停手 3.2 秒后放水，放水 0.8 秒
const WATER = '16,166,207', WATER_BACK = '92,204,230', WATER_DEEP = '13,153,199';
const LABEL = '喝一杯水';
const springAt = (tau, w, z) => { if (tau <= 0) return 0; const wd = w * Math.sqrt(1 - z * z); return 1 - Math.exp(-z * w * tau) * (Math.cos(wd * tau) + z * w / wd * Math.sin(wd * tau)); };
const smoother = u => { const x = Math.min(Math.max(u, 0), 1); return x * x * x * (x * (x * 6 - 15) + 10); };
const win = u => (u <= 0 || u >= 1) ? 0 : Math.min(u / 0.08, 1) * (1 - u) * (1 - u);
const hash = x => { const s = Math.sin(x * 127.1 + 311.7) * 43758.5453; return s - Math.floor(s); };
const levelFraction = lv => 0.10 + (Math.min(lv, 8) - 1) * 0.111 + Math.max(0, lv - 8) * 0.22;   // 1 杯 10%，每杯涨 11.1%
const pullOf = (fingerY, base) => 90 * Math.tanh((fingerY - base) / 90);   // 拖动水面的橡皮筋，最多 90

function rawLevels(s, t) {
  let lv = s.startLv, v = s.startV;
  for (const tap of s.taps) {
    const tau = t - tap.t; if (tau <= 0) continue;
    lv += tap.dLv * springAt(tau, 9.5, 0.42);   // 水位：ω 9.5、阻尼 0.42，会晃
    v += tap.dV * springAt(tau, 21, 0.62);      // 数字滚轮：ω 21、阻尼 0.62，更利落
  }
  return [lv, v];
}
function evaluate(s, t) {
  const out = { lv: 1, v: 1, energy: 0, press: 0 };
  if (s.drainT !== null && t >= s.drainT) {
    const [l0, v0] = rawLevels(s, s.drainT), u = (t - s.drainT) / DRAIN;
    out.lv = l0 + (1 - l0) * smoother(u); out.v = v0 + (1 - v0) * smoother(u * 1.04);
    if (u < 1) out.energy += Math.sin(Math.PI * u) * 0.9 * Math.min(1, (l0 - 1) / 3);
  } else [out.lv, out.v] = rawLevels(s, t);
  for (const tap of s.taps) {
    const tau = t - tap.t;
    out.energy += win(tau / 1.25);
    if (tau > 0 && tau < 0.3) { const u = tau / 0.3; out.press = Math.max(out.press, u < 0.2 ? u / 0.2 : 1 - smoother((u - 0.2) / 0.8)); }
  }
  return out;
}
const AUTO = { startLv: 1, startV: 1, taps: Array.from({ length: 7 }, (_, k) => ({ t: 0.35 + 0.48 * k, x: 0.5, dLv: 1, dV: 1 })), drainT: 4.3 };   // 1 → 8 再放水

function makeWater({ autoplay = true, onTap } = {}) {
  const t0 = Date.now() / 1000;
  const M = { manual: autoplay ? null : { startLv: 1, startV: 1, taps: [], drainT: null }, target: 1, lastTap: autoplay ? -100 : 1e9, drag: null, dragDown: 0, relX: 0, relT: -100, relPull: 0 };
  M.now = () => Date.now() / 1000 - t0;
  const mod = (a, b) => ((a % b) + b) % b;
  // 现在该用哪段时间线：用户点过就用手动的，放完水再回到自动演示
  M.current = t => {
    if (M.manual) {
      const d = M.manual.drainT !== null ? M.manual.drainT : M.lastTap + IDLE;
      if (t < d + TAIL) return [t >= d ? Object.assign({}, M.manual, { drainT: d }) : M.manual, t];
      if (autoplay) return [AUTO, mod(t - (d + TAIL), LOOP)];
      M.manual = { startLv: 1, startV: 1, taps: [], drainT: null }; M.target = 1; M.lastTap = 1e9;
      return [M.manual, t];
    }
    return [AUTO, mod(t, LOOP)];
  };
  M.tap = (t, x) => {
    if (onTap) onTap();
    if (M.manual) {
      const d = M.manual.drainT !== null ? M.manual.drainT : M.lastTap + IDLE;
      if (t < d) {   // 还没放水：直接再加一杯；满了再点就放水
        if (M.target >= 9) M.manual.drainT = t;
        else { M.manual.taps.push({ t, x, dLv: 1, dV: 1 }); M.target++; }
        M.lastTap = t; return;
      }
    }
    // 其他情况：从当前画面接手
    const [s, tl] = M.current(t), st = evaluate(s, tl);
    let base = 1;
    if (s.drainT === null || tl < s.drainT) { base = 1 + s.taps.filter(p => p.t <= tl).length; if (M.manual) base = M.target; }
    const target = Math.min(base + 1, 9);
    M.manual = { startLv: st.lv, startV: st.v, taps: [{ t, x, dLv: target - st.lv, dV: target - st.v }], drainT: null };
    M.target = target; M.lastTap = t;
  };
  M.dragMove = (t, x, y) => { if (!M.drag) M.dragDown = t; M.drag = { x, y }; };
  M.dragEnd = (t, H) => {
    const p = M.drag; if (!p) return;
    const [s, tl] = M.current(t), st = evaluate(s, tl);
    M.relPull = pullOf(p.y, H * (1 - levelFraction(st.lv))) * Math.min(1, (t - M.dragDown) / 0.18);
    M.relX = p.x; M.relT = t; M.drag = null;
  };
  return M;
}

// 画一帧（W×H 是画布的逻辑尺寸）
function drawWater(g, M, W, H, fonts) {
  const t = M.now(), [script, tl] = M.current(t), st = evaluate(script, tl);
  const baseY = H * (1 - levelFraction(st.lv));
  const w1 = 2 * Math.PI * 2 * t / LOOP, w2 = 2 * Math.PI * 3 * t / LOOP;
  const amp = W * (0.024 + 0.020 * Math.min(st.energy, 1.5));   // 点完会更晃
  const taps = script.taps, dp = M.drag, dragRamp = Math.min(1, (t - M.dragDown) / 0.18);
  const relTau = t - M.relT, relAmp = relTau > 0 && relTau < 2.2 ? M.relPull * Math.exp(-2.6 * relTau) * Math.cos(11 * relTau) : 0;
  function surface(x, phase, k) {
    const u = x / W;
    let y = baseY + amp * k * (0.72 * Math.sin(2 * Math.PI * u / 1.22 + w1 + phase) + 0.36 * Math.sin(2 * Math.PI * u / 0.68 - w2 + phase * 1.7));
    for (const tap of taps) {   // 点的位置荡开一圈涟漪
      const tau = tl - tap.t; if (tau <= 0 || tau > 1.3) continue;
      const dx = u - tap.x, spread = 0.16 + 0.75 * tau;
      y += W * 0.026 * k * win(tau / 1.3) * Math.exp(-(dx * dx) / (spread * spread)) * Math.cos(12 * tau);
    }
    if (dp) { const dx = (x - dp.x) / (W * 0.24); y += pullOf(dp.y, baseY) * dragRamp * Math.exp(-dx * dx) * k; }   // 手指拨着水面
    if (relAmp !== 0) { const dx = (x - M.relX) / (W * (0.24 + 0.25 * relTau)); y += relAmp * Math.exp(-dx * dx) * k; }   // 松手后回弹
    return y;
  }
  function wave(phase, k, lift) {
    g.beginPath(); g.moveTo(-2, H + 4);
    for (let x = -2; x <= W + 4; x += 3) g.lineTo(x, surface(x, phase, k) - lift);
    g.lineTo(W + 4, H + 4); g.closePath();
  }
  // 数字滚轮：当前数和下一个数上下错开，越远越淡越小
  const fs = W * 0.50, cy = H * 0.415;
  function digits(color) {
    g.font = fonts.digit(fs); g.textAlign = 'center'; g.textBaseline = 'middle'; g.fillStyle = color;
    const lo = Math.floor(st.v);
    for (const n of [lo, lo + 1]) {
      const d = n - st.v, a = Math.max(0, 1 - Math.abs(d) * 1.45);
      if (a <= 0.01 || n < 0) continue;
      const s = 1 - 0.22 * Math.abs(d);
      g.save(); g.globalAlpha = a * a * (3 - 2 * a); g.translate(W / 2, cy + d * fs * 0.62); g.scale(s, s); g.fillText(String(n), 0, fs * 0.04); g.restore();
    }
  }
  g.fillStyle = '#fff'; g.fillRect(0, 0, W, H);
  digits(`rgb(${WATER})`);   // 1. 水面以上：蓝色数字
  wave(2.3, 1.15, W * 0.008 + amp * 0.22); g.fillStyle = `rgba(${WATER_BACK},.42)`; g.fill();   // 2. 后面一层浅色浪
  const grad = g.createLinearGradient(0, baseY, 0, H); grad.addColorStop(0, `rgb(${WATER})`); grad.addColorStop(1, `rgb(${WATER_DEEP})`);
  wave(0, 1, 0); g.fillStyle = grad; g.fill();   // 3. 前面的水
  g.save(); wave(0, 1, 0); g.clip();   // 4. 水下：气泡 + 白色数字
  taps.forEach((tap, i) => {
    const tau = tl - tap.t; if (tau <= 0 || tau > 1.5) return;
    for (let j = 0; j < 5; j++) {
      const h1 = hash(i * 7.13 + j * 3.71 + tap.x * 5), h2 = hash(i * 1.37 + j * 9.19 + 4.2), h3 = hash(j * 5.77 + i * 2.9 + 1.1);
      const u = (tau - h3 * 0.15) / (0.85 + 0.6 * h2); if (u <= 0 || u >= 1) continue;
      const x = tap.x * W + (h1 - 0.5) * W * 0.5 + Math.sin(tau * 6 + h2 * 9) * 5;
      const y = H + 12 - (H + 12 - baseY) * (1 - (1 - u) * (1 - u)) * (0.75 + 0.25 * h3), r = 2.5 + 5.5 * h2;
      g.globalAlpha = Math.sin(Math.PI * u) * 0.24; g.fillStyle = '#fff'; g.beginPath(); g.arc(x, y, r, 0, Math.PI * 2); g.fill();
    }
  });
  g.globalAlpha = 1; digits('#fff'); g.restore();
  // 5. 按钮：白色胶囊，按下缩 5%、阴影变淡
  const bw = Math.min(W * 0.42, 190), bh = bw * 0.215, bs = 1 - 0.05 * st.press, r = bh / 2;
  g.save(); g.translate(W / 2, H * 0.868); g.scale(bs, bs);
  g.beginPath(); g.moveTo(-bw / 2 + r, -bh / 2); g.arcTo(bw / 2, -bh / 2, bw / 2, bh / 2, r); g.arcTo(bw / 2, bh / 2, -bw / 2, bh / 2, r); g.arcTo(-bw / 2, bh / 2, -bw / 2, -bh / 2, r); g.arcTo(-bw / 2, -bh / 2, bw / 2, -bh / 2, r); g.closePath();
  g.save(); g.shadowColor = `rgba(0,64,102,${(0.16 * (1 - 0.62 * st.press)).toFixed(3)})`; g.shadowBlur = 18 * fonts.px; g.shadowOffsetY = 3 * fonts.px; g.fillStyle = '#fff'; g.fill(); g.restore();
  g.globalAlpha = 1 - 0.55 * st.press; g.fillStyle = 'rgb(18,23,31)'; g.font = fonts.label(bh * 0.40); g.textAlign = 'center'; g.textBaseline = 'middle'; g.fillText(LABEL, 0, bh * 0.03);
  g.restore(); g.globalAlpha = 1;
}

// —— 小程序接线 ——
Component({
  properties: { height: { type: Number, value: 0 }, autoplay: { type: Boolean, value: true } },   // height 不传就用屏幕高度
  data: { h: 600 },
  lifetimes: {
    ready() {
      const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync()
      this.setData({ h: this.data.height || info.windowHeight }, () => {
        this.createSelectorQuery().select('#wt').fields({ node: true, size: true }).exec(res => {
          const { node, width, height } = res[0], dpr = Math.min(2, info.pixelRatio)
          node.width = width * dpr; node.height = height * dpr
          const g = node.getContext('2d')
          this.W = width; this.H = height
          this.wt = makeWater({ autoplay: this.data.autoplay, onTap: () => wx.vibrateShort({ type: 'light' }) })
          const fonts = { digit: s => `900 ${s}px sans-serif`, label: s => `bold ${s}px sans-serif`, px: dpr }
          const loop = () => {
            if (this.dead) return
            g.setTransform(dpr, 0, 0, dpr, 0, 0)
            drawWater(g, this.wt, width, height, fonts)
            node.requestAnimationFrame(loop)
          }
          loop()
        })
      })
    },
    detached() { this.dead = true }
  },
  methods: {
    // 点一下加一杯；拖动超过 10 就是在拨水面（canvas 的触摸坐标就是画布里的位置）
    onStart(e) { const t = e.touches[0]; this.sx = t.x; this.sy = t.y; this.moved = false },
    onMove(e) {
      if (!this.wt) return
      const t = e.touches[0]
      if (this.moved || Math.hypot(t.x - this.sx, t.y - this.sy) > 10) { this.moved = true; this.wt.dragMove(this.wt.now(), t.x, t.y) }
    },
    onEnd(e) {
      if (!this.wt) return
      if (this.moved) this.wt.dragEnd(this.wt.now(), this.H)
      else if (e.type === 'touchend') this.wt.tap(this.wt.now(), this.sx / this.W)
    }
  }
})
