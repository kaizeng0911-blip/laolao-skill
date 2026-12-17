// 例子：演出电子票的购票数量。按 ± 时胶囊往那一侧歪一下、拉长一点；数量和小计像里程表一样滚动
// 弹簧、时序、几何都沿用参考实现（SwiftUI spring(response, dampingFraction)）
const SP = { settle: [0.40, 0.80], roll: [0.38, 0.82], layout: [0.36, 0.86] }, PRESS_IN = 0.11;
const PRICE = 68, MIN = 1, MAX = 8, START = 2, DIGIT_W = 20.5;
const SCRIPT = [[2.10, 1], [2.74, 1], [3.38, 1], [4.30, -1], [4.94, -1], [5.58, -1]], CYCLE = 5.5, RESET_AT = 6.7, USER_HOLD = 3.0;
const clamp01 = v => Math.min(1, Math.max(0, v)), lerp = (a, b, t) => a + (b - a) * t;
const easeOut = t => 1 - (1 - clamp01(t)) ** 2;

function makeStepper({ autoplay = true, onStep } = {}) {
  const clock = () => Date.now() / 1000, T0 = clock();
  const chan = v => ({ v, vel: 0, mode: 'still', to: v, start: 0 });
  const spring = (c, to, [r, z], delay = 0) => Object.assign(c, { mode: 'spring', to, k: (2 * Math.PI / r) ** 2, d: 4 * Math.PI * z / r, start: clock() + delay });
  const tween = (c, to, dur, ease) => Object.assign(c, { mode: 'tween', to, dur, ease, start: clock(), from: null });
  const roll = (cur, dist) => ({ cur, prev: '', dir: 1, target: 0, t: chan(0), dist });
  const S = {
    qty: START, lastTouch: -100, pressed: 0, prevT: 0,
    tilt: chan(0), press: [chan(0), chan(0)], lim: [chan(0), chan(0)],
    q: roll(String(START), 19), cols: [0, 1, 2].map(i => roll(String(START * PRICE).split('').reverse()[i] || '', 17)),
    vis: [0, 1, 2].map(i => chan(i < String(START * PRICE).length ? 1 : 0)), ncol: chan(String(START * PRICE).length)
  };
  const all = () => [S.tilt, ...S.press, ...S.lim, S.q.t, ...S.cols.map(c => c.t), ...S.vis, S.ncol];
  function stepChan(c, dt, now) {
    if (c.mode === 'still' || now < c.start) return;
    if (c.mode === 'tween') {
      if (c.from === null) c.from = c.v;
      const u = (now - c.start) / c.dur; c.v = lerp(c.from, c.to, c.ease(u)); c.vel = 0;
      if (u >= 1) { c.v = c.to; c.mode = 'still'; }
      return;
    }
    const h = dt / 4;
    for (let i = 0; i < 4; i++) { c.vel += (-c.k * (c.v - c.to) - c.d * c.vel) * h; c.v += c.vel * h; }
    if (Math.abs(c.v - c.to) < 1e-4 && Math.abs(c.vel) < 1e-3) { c.v = c.to; c.vel = 0; c.mode = 'still'; }
  }
  // 换一个字：目标 +1，t 用弹簧追上去；连点很快时也不会乱
  function change(r, next, dir, delay) {
    if (r.cur === next || next === '') return;   // 消失的那一位保留原来的字，跟着整列淡出
    if (r.cur === '') { r.cur = next; return; }   // 新冒出来的一位不滚，直接淡入
    r.prev = r.cur; r.cur = next; r.dir = dir; r.target += 1; spring(r.t, r.target, SP.roll, delay);
  }
  function setQty(n, dir) {
    const was = String(S.qty * PRICE).split('').reverse(), now = String(n * PRICE).split('').reverse();
    S.qty = n;
    change(S.q, String(n), dir, 0);
    S.cols.forEach((c, i) => change(c, now[i] || '', dir, 0.035 * i));   // 小计从个位开始，每往左一位晚 0.035 秒
    S.vis.forEach((c, i) => spring(c, i < now.length ? 1 : 0, SP.layout));
    spring(S.ncol, now.length, SP.layout);
    spring(S.lim[0], n === MIN ? 1 : 0, SP.layout); spring(S.lim[1], n === MAX ? 1 : 0, SP.layout);
  }
  S.press = S.press;
  S.down = side => { S.pressed = side; tween(S.tilt, side, PRESS_IN, easeOut); tween(S.press[side > 0 ? 1 : 0], 1, PRESS_IN, easeOut); };
  S.up = () => { S.pressed = 0; spring(S.tilt, 0, SP.settle); S.press.forEach(c => spring(c, 0, SP.settle)); };
  S.commit = (side, byUser) => { const n = S.qty + side; if (n < MIN || n > MAX) return; setQty(n, side); if (byUser && onStep) onStep(); };
  S.userDown = side => { S.lastTouch = clock(); S.down(side); };
  S.userUp = side => { S.lastTouch = clock(); S.commit(side, true); S.up(); };
  // 演示：5.5 秒一轮（绝对时钟），+ + + 再 − − −；用户 3 秒内碰过就跳过
  S.step = () => {
    const now = clock(), t = now - T0, prev = S.prevT, dt = Math.min(0.05, Math.max(0, t - prev)); S.prevT = t;
    all().forEach(c => stepChan(c, dt, now));
    if (!autoplay) return;
    for (let n = Math.max(0, Math.floor((prev - RESET_AT) / CYCLE)); n * CYCLE <= t; n++) {
      const base = n * CYCLE;
      for (const [at, side] of SCRIPT) {
        if (prev < base + at && t >= base + at && now - S.lastTouch >= USER_HOLD) {
          S.down(side); setTimeout(() => { S.commit(side, false); S.up(); }, 120);
        }
      }
      if (prev < base + RESET_AT && t >= base + RESET_AT && S.qty !== START && now - S.lastTouch > USER_HOLD) setQty(START, START > S.qty ? 1 : -1);
    }
  };
  // 一个字的样式：新字从 dir 方向滚进来（放大、去模糊），旧字往反方向滚出去（缩小、变模糊）
  function glyph(r, entering) {
    const p = Math.max(0, r.t.v - (r.target - 1)), c = Math.min(1, p);
    if (entering) return `opacity:${Math.min(1, 1.7 * c).toFixed(3)};filter:blur(${(2.4 * (1 - c)).toFixed(2)}px);transform:translateY(${(r.dir * r.dist * (1 - p)).toFixed(2)}px) scale(${(0.74 + 0.26 * c).toFixed(4)})`;
    return `opacity:${Math.max(0, 1 - 1.9 * c).toFixed(3)};filter:blur(${(2.4 * c).toFixed(2)}px);transform:translateY(${(-r.dir * r.dist * p).toFixed(2)}px) scale(${(1 - 0.26 * c).toFixed(4)})`;
  }
  S.styles = () => {
    const t = S.tilt.v, a = Math.abs(t);
    return {
      // 歪向按的那一侧：横向拉长 2.2%、纵向压 1.2%，绕竖轴转 13°、平面转 3.2°，阴影跟着偏
      // 顺序和参考实现一致：先以按住的那一侧为轴拉伸，再绕中心转，最后整体平移
      step: `transform:translate(${(2.5 * t).toFixed(2)}px,${(1.2 * a).toFixed(2)}px) rotate(${(3.2 * t).toFixed(2)}deg) perspective(276px) rotateY(${(13 * t).toFixed(2)}deg) translateX(${((t >= 0 ? 1 : -1) * 0.022 * a * 76).toFixed(2)}px) scale(${(1 + 0.022 * a).toFixed(4)},${(1 - 0.012 * a).toFixed(4)});box-shadow:inset 0 0 0 .5px rgba(255,255,255,.14),0 1px 4px rgba(91,33,182,.10),${(2.5 * t).toFixed(2)}px 9px 28px rgba(91,33,182,.28)`,
      btns: S.press.map((c, i) => `transform:scale(${(1 - 0.10 * c.v).toFixed(4)});background:rgba(255,255,255,${(0.12 + 0.16 * clamp01(c.v)).toFixed(3)});box-shadow:inset 0 0 0 .5px rgba(255,255,255,.14)`),
      icos: S.lim.map(c => `opacity:${(0.96 - 0.64 * clamp01(c.v)).toFixed(3)}`),   // 到上限 / 下限时只有符号变淡
      q: [S.q.prev, S.q.cur], qs: [glyph(S.q, false), glyph(S.q, true)],
      cols: S.cols.map(c => [c.prev, c.cur]), cs: S.cols.map(c => [glyph(c, false), glyph(c, true)]),
      vis: S.vis.map((c, i) => `right:${i * DIGIT_W}px;opacity:${clamp01(c.v).toFixed(3)};transform:scale(${(0.7 + 0.3 * c.v).toFixed(4)})`),
      colsW: `width:${(S.ncol.v * DIGIT_W).toFixed(2)}px`
    };
  };
  return S;
}

// —— 小程序接线 ——
Component({
  properties: { height: { type: Number, value: 420 }, autoplay: { type: Boolean, value: true } },
  data: { h: 420, k: 1, ox: 0, oy: 0, st: null },
  lifetimes: {
    ready() {
      this.sp = makeStepper({ autoplay: this.data.autoplay, onStep: () => wx.vibrateShort({ type: 'light' }) })
      this.createSelectorQuery().select('.c-sp').boundingClientRect(r => {
        const h = this.data.height, k = Math.min(r.width, h) / 393   // 卡片按 346 设计，按短边缩放
        this.prev = {}
        this.setData({ h, k, ox: (r.width - 346 * k) / 2, oy: (h - 346 * k) / 2, st: this.sp.styles() }, () => this.loop())
      }).exec()
    },
    detached() { this.dead = true }
  },
  methods: {
    // 每帧只把变了的样式 setData 过去
    loop() {
      if (this.dead) return
      this.sp.step()
      const st = this.sp.styles(), d = {}, prev = this.prev
      const walk = (k, v) => { if (Array.isArray(v)) v.forEach((x, i) => walk(`${k}[${i}]`, x)); else if (prev[k] !== v) { prev[k] = v; d['st.' + k] = v } }
      for (const k in st) walk(k, st[k])
      if (Object.keys(d).length) this.setData(d)
      setTimeout(() => this.loop(), 16)
    },
    onDown(e) { if (this.sp) this.sp.userDown(+e.currentTarget.dataset.s) },
    onUp(e) { if (this.sp) this.sp.userUp(+e.currentTarget.dataset.s) }
  }
})
