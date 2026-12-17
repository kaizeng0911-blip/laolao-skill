// 例子：一个记账 app 的账本卡包。卡片颜色、弹簧、时序都沿用参考实现
const SKINS = [
  { kind: '日常', name: '生活开销', amt: '¥ 2,486.30', c0: '143,230,173', c1: '20,158,143', orb: '217,255,204', glyph: 0, tint: '26,168,143' },
  { kind: '旅行', name: '旅行基金', amt: '¥ 8,600.00', c0: '38,15,92', c1: '158,107,242', orb: '242,153,242', glyph: 1, tint: '115,71,209' },
  { kind: '零钱', name: '零钱包', amt: '¥ 326.80', c0: '15,15,20', c1: '56,56,71', orb: '140,148,179', glyph: 2, tint: '41,41,51' },
  { kind: '人情', name: '人情往来', amt: '¥ 1,200.00', c0: '255,168,87', c1: '237,64,117', orb: '255,235,158', glyph: 3, tint: '240,97,102' },
  { kind: '储蓄', name: '存钱计划', amt: '¥ 23,500.00', c0: '26,48,133', c1: '128,173,245', orb: '204,230,255', glyph: 4, tint: '51,92,199' }
];
const BILLS = [
  { c: '餐', name: '午饭 · 街角面馆', time: '今天 12:18', amt: '−32.00' },
  { c: '行', name: '地铁通勤', time: '今天 08:41', amt: '−6.00' },
  { c: '购', name: '超市采购', time: '昨天 19:05', amt: '−186.40' },
  { c: '薪', name: '工资到账', time: '周五 10:00', amt: '+12,800.00' },
  { c: '娱', name: '电影票', time: '周四 20:30', amt: '−78.00' },
  { c: '医', name: '药店', time: '周三 18:12', amt: '−45.50' },
  { c: '书', name: '周末书店', time: '周二 15:03', amt: '−112.00' }
];
const clamp = (v, a, b) => Math.min(b, Math.max(a, v)), clamp01 = v => clamp(v, 0, 1);

function makeWallet({ autoplay = true, onPick } = {}) {
  const N = SKINS.length, LOOP = 5.5;
  const M = {
    W: 390, H: 680, top: 20, sel: null, last: 1, pull: 0, auto: autoplay, script: 0, lastT: null, idleAt: 0, reset: false, inited: false,
    dot: { x: 0, y: 0, a: 0, s: 1 }, ys: new Array(N).fill(0), vs: new Array(N).fill(0), sc: new Array(N).fill(1), sv: new Array(N).fill(0), sheet: 0, sheetV: 0
  };
  M.geo = () => { const cardW = M.W - 32, cardH = Math.round(cardW * 0.62); return { cardW, cardH, selY: M.top + 54, sheetTop: M.top + 54 + cardH + 22 }; };
  const baseY = i => M.top + 56 + i * 58;   // 叠着时每张露出 58
  function target(i) {
    const G = M.geo();
    if (M.sel !== null) {
      if (i === M.sel) return G.selY + Math.max(0, M.pull) * 0.6;
      return M.H + 30 + (i < M.sel ? i : i - 1) * 26;   // 其他卡沉到屏幕下面
    }
    // 往下拉时越下面的卡跟得越多，所以会张开；往上推只轻微收拢
    return baseY(i) + M.pull * (M.pull >= 0 ? 0.25 + 0.2 * i : 0.12 + 0.06 * i);
  }
  M.resize = (W, H) => { M.W = W; M.H = H; if (!M.inited) { M.inited = true; for (let i = 0; i < N; i++) M.ys[i] = target(i); } };
  function select(i, byUser) { M.sel = i; M.last = i; M.pull = 0; M.sv[i] -= 1.6; if (byUser && onPick) onPick(); }
  function deselect() { if (M.sel !== null) M.sv[M.sel] -= 0.9; M.sel = null; M.pull = 0; }
  function hit(x, y) {
    const G = M.geo();
    if (x <= 16 || x >= M.W - 16) return null;
    for (let i = N - 1; i >= 0; i--) if (y >= M.ys[i] && y <= M.ys[i] + G.cardH) return i;
    return null;
  }
  // —— 手势：上下拖有橡皮筋；点卡片选中，点左上角或再点这张收回；选中后往下拖超过 70 也收回 ——
  M.touch = now => { if (M.auto) { M.auto = false; M.dot.a = 0; M.pull = 0; } M.idleAt = now; M.reset = false; };
  M.drag = (ty, now) => { M.touch(now); const lim = 260; M.pull = (ty >= 0 ? 1 : -1) * lim * (1 - 1 / (Math.abs(ty) / lim * 0.9 + 1)); };
  M.end = (sx, sy, tx, ty, now) => {
    M.touch(now);
    if (Math.hypot(tx, ty) < 9) {
      if (M.sel !== null) { if ((sy < M.top + 50 && sx < 70) || hit(sx, sy) === M.sel) deselect(); }
      else { const i = hit(sx, sy); if (i !== null) select(i, true); }
    } else if (M.sel !== null && ty > 70) deselect();
    M.pull = 0;
  };
  // —— 演示脚本：5.5 秒一轮，先往下拉一把，再点开第 2 张、收回，点开第 4 张、收回 ——
  const crossed = (t, a, b) => a < t && b >= t;
  function tap(t, s, a, b, x, y, act) {
    if (s >= t - 0.16 && s < t + 0.2) {
      const d = s - t; M.dot.x = x; M.dot.y = y;
      if (d < 0) { M.dot.a = clamp01((d + 0.16) / 0.1); M.dot.s = 1.25 - 0.4 * ((d + 0.16) / 0.16); }
      else { M.dot.a = clamp01(1 - d / 0.2); M.dot.s = 0.85 + d * 3; }
    }
    if (crossed(t, a, b)) act();
  }
  function run(a, b) {
    const s = b;
    if (s >= 0.35 && s < 1.12) {
      const u = clamp01((s - 0.40) / 0.52), e = 1 - Math.pow(1 - u, 3);
      M.pull = 165 * e;
      Object.assign(M.dot, { x: M.W * 0.52, y: baseY(2) + 30 + M.pull * 0.65, a: Math.min(1, (s - 0.35) / 0.08), s: 1 });
    } else if (crossed(1.12, a, b)) M.pull = 0;
    if (s >= 1.12 && s < 1.3) { M.dot.a = Math.max(0, 1 - (s - 1.12) / 0.14); M.dot.s = 1 + (s - 1.12) * 2; }
    tap(1.80, s, a, b, M.W * 0.46, baseY(1) + 30, () => select(1));
    tap(3.02, s, a, b, 36, M.top + 24, deselect);
    tap(3.62, s, a, b, M.W * 0.58, baseY(3) + 30, () => select(3));
    tap(4.70, s, a, b, 36, M.top + 24, deselect);
  }
  M.step = now => {
    if (M.lastT === null) { M.lastT = now; return; }
    const raw = clamp(now - M.lastT, 0, 0.1); M.lastT = now;
    if (M.auto) {
      const a = M.script; let b = a + raw;
      if (b >= LOOP) { run(a, LOOP); b -= LOOP; M.dot.a = 0; run(-0.0001, b); } else run(a, b);
      M.script = b;
    } else if (autoplay) {   // 停手 3.2 秒收回，4.1 秒后接着演示
      const idle = now - M.idleAt;
      if (idle > 3.2 && !M.reset) { M.reset = true; deselect(); }
      if (idle > 4.1) { M.auto = true; M.script = 0; }
    }
    // 每张卡一根弹簧，按 240 Hz 细分积分；越下面的卡越「懒」，拉动时像扇子一样张开
    const sub = Math.max(1, Math.ceil(raw * 240)), dt = raw / sub;
    for (let k = 0; k < sub; k++) {
      for (let i = 0; i < N; i++) {
        const isSel = M.sel === i;
        const K = isSel ? 210 : (M.sel !== null ? 150 - i * 8 : 230 - i * 16);
        const C = isSel ? 21 : (M.sel !== null ? 21 : 23 - i * 0.8);
        M.vs[i] += (-K * (M.ys[i] - target(i)) - C * M.vs[i]) * dt; M.ys[i] += M.vs[i] * dt;
        M.sv[i] += (-320 * (M.sc[i] - 1) - 20 * M.sv[i]) * dt; M.sc[i] += M.sv[i] * dt;
      }
      M.sheetV += (-190 * (M.sheet - (M.sel !== null ? 1 : 0)) - 23 * M.sheetV) * dt; M.sheet += M.sheetV * dt;
    }
  };
  // 每帧要改的样式，统一算成字符串；网页直接写到元素上，小程序 setData
  M.styles = () => {
    const G = M.geo(), p = M.sheet, pc = clamp01(p), persp = G.cardW / 0.55;
    const sheetH = Math.max(100, M.H - G.sheetTop + 60);
    const out = {
      glow: `opacity:${(1 - pc).toFixed(3)}`,
      sheet: `transform:translateY(${(G.sheetTop + (1 - p) * (M.H - G.sheetTop + 40)).toFixed(2)}px);height:${sheetH}px`,
      tint: SKINS[M.last].tint,
      bills: BILLS.map((_, i) => { const a = clamp01(pc * 1.9 - i * 0.12); return `opacity:${a.toFixed(3)};transform:translateY(${((1 - a) * 18).toFixed(2)}px)`; }),
      cards: [], sheens: [],
      head: `width:${M.W - 32}px;transform:translateY(${(M.top + 4 + clamp(M.pull, -20, 400) * 0.12 * (1 - pc)).toFixed(2)}px)`,
      h0: `opacity:${clamp01(1 - pc * 1.6).toFixed(3)};transform:translateY(${(-10 * pc).toFixed(2)}px)`,
      h1: `opacity:${clamp01(pc * 1.6 - 0.6).toFixed(3)};transform:scale(${(0.8 + 0.2 * pc).toFixed(3)})`,
      dot: `opacity:${M.dot.a.toFixed(3)};transform:translate(${(M.dot.x - 19).toFixed(1)}px,${(M.dot.y - 19).toFixed(1)}px) scale(${M.dot.s.toFixed(3)})`
    };
    for (let i = 0; i < N; i++) {
      const tilt = clamp(-M.vs[i] * 0.011, -16, 16);   // 卡片移动越快，绕横轴倾斜越多
      out.cards.push(`width:${G.cardW}px;height:${G.cardH}px;z-index:${i + 2};transform:translate(16px,${M.ys[i].toFixed(2)}px) perspective(${persp.toFixed(0)}px) rotateX(${tilt.toFixed(2)}deg) scale(${M.sc[i].toFixed(4)})`);
      const a = (0.1 - tilt / 28) * 100, b = (0.7 - tilt / 28) * 100;   // 一道跟着倾斜移动的反光
      out.sheens.push(`opacity:${(Math.abs(tilt) / 16 * 0.9 + 0.08).toFixed(3)};background:linear-gradient(180deg,rgba(255,255,255,0) ${a.toFixed(1)}%,rgba(255,255,255,.22) ${((a + b) / 2).toFixed(1)}%,rgba(255,255,255,0) ${b.toFixed(1)}%)`);
    }
    return out;
  };
  // 卡片上两个装饰圆的位置（尺寸变了才需要重算）
  M.orbs = () => {
    const G = M.geo(), w = G.cardW, h = G.cardH, r1 = h * 1.55, r2 = h * 0.9;
    return {
      o1: `width:${r1}px;height:${r1}px;left:${w * 0.72 - r1 / 2}px;top:${h * 0.30}px`,
      o2: `width:${r2}px;height:${r2}px;left:${w * 0.08 - r2 / 2}px;top:${h * 1.05 - r2 / 2}px`
    };
  };
  M.glowBg = 'background:' + [[0, 'c0', 0.2], [3, 'c0', 0.5], [1, 'c1', 0.8]].map(([k, key, x]) => `radial-gradient(circle at ${x * 100}% 86%,rgba(${SKINS[k][key]},.22),rgba(${SKINS[k][key]},0) 45%)`).join(',');
  return M;
}
// 卡片右上角的小图形、顶栏图标（SVG）
const GLYPH = ["<svg viewBox=\"0 0 30 30\"><circle cx=\"15\" cy=\"15\" r=\"11.4\" fill=\"none\" stroke-width=\"3.3\"/><circle cx=\"15\" cy=\"15\" r=\"3.6\" stroke=\"none\"/></svg>", "<svg viewBox=\"0 0 30 30\"><path d=\"M15 3L27.6 25.8H2.4Z\" fill=\"none\" stroke-width=\"3.3\" stroke-linejoin=\"round\"/></svg>", "<svg viewBox=\"0 0 30 30\"><path d=\"M15 1.8L28.2 15L15 28.2L1.8 15ZM15 9L9 15L15 21L21 15Z\" fill-rule=\"evenodd\" stroke=\"none\"/></svg>", "<svg viewBox=\"0 0 30 30\"><rect x=\"2.4\" y=\"17.1\" width=\"4.5\" height=\"10.5\" rx=\"2.25\" stroke=\"none\"/><rect x=\"9.3\" y=\"11.7\" width=\"4.5\" height=\"15.9\" rx=\"2.25\" stroke=\"none\"/><rect x=\"16.2\" y=\"6.3\" width=\"4.5\" height=\"21.3\" rx=\"2.25\" stroke=\"none\"/><rect x=\"23.1\" y=\".9\" width=\"4.5\" height=\"26.7\" rx=\"2.25\" stroke=\"none\"/></svg>", "<svg viewBox=\"0 0 30 30\"><circle cx=\"8.1\" cy=\"8.1\" r=\"5.4\" stroke=\"none\"/><circle cx=\"21.9\" cy=\"8.1\" r=\"3.6\" stroke=\"none\"/><circle cx=\"8.1\" cy=\"21.9\" r=\"3.6\" stroke=\"none\"/><circle cx=\"21.9\" cy=\"21.9\" r=\"5.4\" stroke=\"none\"/></svg>"];
const ICON = {"plus": "<svg viewBox=\"0 0 24 24\"><path d=\"M12 5v14M5 12h14\"/></svg>", "search": "<svg viewBox=\"0 0 24 24\"><circle cx=\"11\" cy=\"11\" r=\"6.5\"/><path d=\"m20 20-4.2-4.2\"/></svg>", "more": "<svg viewBox=\"0 0 24 24\"><path d=\"M5.5 12h.01M12 12h.01M18.5 12h.01\" stroke-width=\"3.6\"/></svg>", "close": "<svg viewBox=\"0 0 24 24\"><path d=\"M6 6l12 12M18 6 6 18\"/></svg>", "chart": "<svg viewBox=\"0 0 24 24\"><path d=\"M6 19v-6M12 19V5M18 19v-9\"/></svg>"};

// —— 小程序接线 ——
const GLYPH_URI = ["data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9IiNmZmYiIHN0cm9rZT0iI2ZmZiIgdmlld0JveD0iMCAwIDMwIDMwIj48Y2lyY2xlIGN4PSIxNSIgY3k9IjE1IiByPSIxMS40IiBmaWxsPSJub25lIiBzdHJva2Utd2lkdGg9IjMuMyIvPjxjaXJjbGUgY3g9IjE1IiBjeT0iMTUiIHI9IjMuNiIgc3Ryb2tlPSJub25lIi8+PC9zdmc+", "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9IiNmZmYiIHN0cm9rZT0iI2ZmZiIgdmlld0JveD0iMCAwIDMwIDMwIj48cGF0aCBkPSJNMTUgM0wyNy42IDI1LjhIMi40WiIgZmlsbD0ibm9uZSIgc3Ryb2tlLXdpZHRoPSIzLjMiIHN0cm9rZS1saW5lam9pbj0icm91bmQiLz48L3N2Zz4=", "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9IiNmZmYiIHN0cm9rZT0iI2ZmZiIgdmlld0JveD0iMCAwIDMwIDMwIj48cGF0aCBkPSJNMTUgMS44TDI4LjIgMTVMMTUgMjguMkwxLjggMTVaTTE1IDlMOSAxNUwxNSAyMUwyMSAxNVoiIGZpbGwtcnVsZT0iZXZlbm9kZCIgc3Ryb2tlPSJub25lIi8+PC9zdmc+", "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9IiNmZmYiIHN0cm9rZT0iI2ZmZiIgdmlld0JveD0iMCAwIDMwIDMwIj48cmVjdCB4PSIyLjQiIHk9IjE3LjEiIHdpZHRoPSI0LjUiIGhlaWdodD0iMTAuNSIgcng9IjIuMjUiIHN0cm9rZT0ibm9uZSIvPjxyZWN0IHg9IjkuMyIgeT0iMTEuNyIgd2lkdGg9IjQuNSIgaGVpZ2h0PSIxNS45IiByeD0iMi4yNSIgc3Ryb2tlPSJub25lIi8+PHJlY3QgeD0iMTYuMiIgeT0iNi4zIiB3aWR0aD0iNC41IiBoZWlnaHQ9IjIxLjMiIHJ4PSIyLjI1IiBzdHJva2U9Im5vbmUiLz48cmVjdCB4PSIyMy4xIiB5PSIuOSIgd2lkdGg9IjQuNSIgaGVpZ2h0PSIyNi43IiByeD0iMi4yNSIgc3Ryb2tlPSJub25lIi8+PC9zdmc+", "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9IiNmZmYiIHN0cm9rZT0iI2ZmZiIgdmlld0JveD0iMCAwIDMwIDMwIj48Y2lyY2xlIGN4PSI4LjEiIGN5PSI4LjEiIHI9IjUuNCIgc3Ryb2tlPSJub25lIi8+PGNpcmNsZSBjeD0iMjEuOSIgY3k9IjguMSIgcj0iMy42IiBzdHJva2U9Im5vbmUiLz48Y2lyY2xlIGN4PSI4LjEiIGN5PSIyMS45IiByPSIzLjYiIHN0cm9rZT0ibm9uZSIvPjxjaXJjbGUgY3g9IjIxLjkiIGN5PSIyMS45IiByPSI1LjQiIHN0cm9rZT0ibm9uZSIvPjwvc3ZnPg=="], ICON_URI = {"plus": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZT0iIzI2MjYzMyIgc3Ryb2tlLXdpZHRoPSIyLjIiIHN0cm9rZS1saW5lY2FwPSJyb3VuZCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIgdmlld0JveD0iMCAwIDI0IDI0Ij48cGF0aCBkPSJNMTIgNXYxNE01IDEyaDE0Ii8+PC9zdmc+", "search": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZT0iIzI2MjYzMyIgc3Ryb2tlLXdpZHRoPSIyLjIiIHN0cm9rZS1saW5lY2FwPSJyb3VuZCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIgdmlld0JveD0iMCAwIDI0IDI0Ij48Y2lyY2xlIGN4PSIxMSIgY3k9IjExIiByPSI2LjUiLz48cGF0aCBkPSJtMjAgMjAtNC4yLTQuMiIvPjwvc3ZnPg==", "more": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZT0iIzI2MjYzMyIgc3Ryb2tlLXdpZHRoPSIyLjIiIHN0cm9rZS1saW5lY2FwPSJyb3VuZCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIgdmlld0JveD0iMCAwIDI0IDI0Ij48cGF0aCBkPSJNNS41IDEyaC4wMU0xMiAxMmguMDFNMTguNSAxMmguMDEiIHN0cm9rZS13aWR0aD0iMy42Ii8+PC9zdmc+", "close": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZT0iIzI2MjYzMyIgc3Ryb2tlLXdpZHRoPSIyLjIiIHN0cm9rZS1saW5lY2FwPSJyb3VuZCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIgdmlld0JveD0iMCAwIDI0IDI0Ij48cGF0aCBkPSJNNiA2bDEyIDEyTTE4IDYgNiAxOCIvPjwvc3ZnPg==", "chart": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZT0iIzI2MjYzMyIgc3Ryb2tlLXdpZHRoPSIyLjIiIHN0cm9rZS1saW5lY2FwPSJyb3VuZCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIgdmlld0JveD0iMCAwIDI0IDI0Ij48cGF0aCBkPSJNNiAxOXYtNk0xMiAxOVY1TTE4IDE5di05Ii8+PC9zdmc+"};   // 图形是 SVG 转成的 base64 图片
Component({
  properties: { height: { type: Number, value: 0 }, autoplay: { type: Boolean, value: true } },   // height 不传就用屏幕高度
  data: { h: 680, skins: SKINS.map((k, i) => Object.assign({ icon: GLYPH_URI[k.glyph] }, k)), bills: BILLS.map(b => Object.assign({ isIn: b.amt[0] === '+' }, b)), icons: ICON_URI, st: null, orbs: {}, glowBg: '' },
  lifetimes: {
    ready() {
      const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync()
      const h = this.data.height || info.windowHeight
      this.wal = makeWallet({ autoplay: this.data.autoplay, onPick: () => wx.vibrateShort({ type: 'light' }) })
      this.createSelectorQuery().select('.c-wal').boundingClientRect(r => {
        this.rect = r
        this.wal.resize(r.width, h)
        this.prev = {}
        this.setData({ h, st: this.wal.styles(), orbs: this.wal.orbs(), glowBg: this.wal.glowBg }, () => this.loop())
      }).exec()
    },
    detached() { this.dead = true }
  },
  methods: {
    // 每帧只把变了的样式 setData 过去
    loop() {
      if (this.dead) return
      this.wal.step(Date.now() / 1000)
      const st = this.wal.styles(), d = {}, prev = this.prev
      const walk = (k, v) => { if (Array.isArray(v)) v.forEach((x, i) => walk(`${k}[${i}]`, x)); else if (prev[k] !== v) { prev[k] = v; d['st.' + k] = v } }
      for (const k in st) walk(k, st[k])
      if (Object.keys(d).length) this.setData(d)
      setTimeout(() => this.loop(), 16)
    },
    local(t) { return [t.clientX - this.rect.left, t.clientY - this.rect.top] },
    onStart(e) {
      if (!this.wal) return
      const t = e.touches[0]
      ;[this.sx, this.sy] = this.local(t); this.cx = t.clientX; this.cy = t.clientY
      this.wal.touch(Date.now() / 1000)
    },
    onMove(e) {
      if (!this.wal) return
      const t = e.touches[0], tx = t.clientX - this.cx, ty = t.clientY - this.cy
      if (Math.hypot(tx, ty) > 9) this.wal.drag(ty, Date.now() / 1000); else this.wal.touch(Date.now() / 1000)
    },
    onEnd(e) {
      if (!this.wal) return
      const t = e.changedTouches[0]
      this.wal.end(this.sx, this.sy, t.clientX - this.cx, t.clientY - this.cy, Date.now() / 1000)
    },
    onCancel() { if (this.wal) this.wal.end(this.sx, this.sy, 99, 0, Date.now() / 1000) }
  }
})
