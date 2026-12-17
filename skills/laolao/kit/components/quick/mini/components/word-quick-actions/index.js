// 例子：背单词 app 的生词本。长按一个单词：它浮起来、其他行变虚，上方弹出一排快捷操作
// 弹簧沿用参考实现（SwiftUI spring(response, dampingFraction)）
const SP = { lift: [0.40, 0.82], pop: [0.36, 0.80], settle: [0.42, 0.86], glide: [0.52, 0.90], tap: [0.24, 0.80] };
const WORDS = [
  { word: 'serendipity', when: '今天', mean: '意外发现的美好' },
  { word: 'resilient', when: '周四', mean: '能很快恢复的' },
  { word: 'meticulous', when: '周一', mean: '一丝不苟的' }
];
const ACTIONS = ['known', 'speak', 'star', 'trash'];   // 已掌握、发音、收藏、删除
const L = { card: 350, inset: 12, rowTop: 78, rowH: 60, gap: 4, pillH: 52, pillGap: 10, btn: 44 };
const rowMidY = i => L.rowTop + i * (L.rowH + L.gap) + L.rowH / 2;
const pillMidY = i => L.rowTop + i * (L.rowH + L.gap) - L.pillGap - L.pillH / 2;
const btnMidX = a => { const w = 8 + 4 * L.btn + 16 + 0.5; return L.card / 2 - w / 2 + 4 + L.btn / 2 + a * (L.btn + 4) + (a === 3 ? 4.5 : 0); };
const clamp01 = v => Math.min(1, Math.max(0, v)), lerp = (a, b, t) => a + (b - a) * t;
const easeOut = t => 1 - (1 - clamp01(t)) ** 2, easeInOut = t => { const x = clamp01(t); return x < 0.5 ? 2 * x * x : 1 - 2 * (1 - x) ** 2; };
const nowS = () => Date.now() / 1000;
const wait = s => new Promise(r => setTimeout(r, Math.max(0, s) * 1000));

function makeQuick({ autoplay = true, onOpen, onToggle } = {}) {
  const chan = v => ({ v, vel: 0, mode: 'still', to: v, start: 0 });
  const N = WORDS.length;
  const C = {
    lift: WORDS.map(() => chan(0)), press: WORDS.map(() => chan(0)), dim: WORDS.map(() => chan(0)), gone: WORDS.map(() => chan(0)),
    known: WORDS.map(() => chan(0)), star: WORDS.map(() => chan(0)), btn: ACTIONS.map(() => chan(0)), hot: ACTIONS.map(() => chan(0)),
    rec: chan(0), cap: chan(0), div: chan(0), tipX: chan(304), tipY: chan(262), pOn: chan(0), pDown: chan(0)
  };
  const Q = { C, active: null, pressed: null, host: 1, starred: new Set(), knownSet: new Set(), hotA: null, autoGen: 0, resumeGen: 0, dead: false, last: nowS() };
  const spring = (c, to, [r, z], delay = 0) => Object.assign(c, { mode: 'spring', to, k: (2 * Math.PI / r) ** 2, d: 4 * Math.PI * z / r, start: nowS() + delay });
  const tween = (c, to, dur, ease, delay = 0) => Object.assign(c, { mode: 'tween', to, dur, ease, start: nowS() + delay, from: null });
  const snap = (c, v) => Object.assign(c, { mode: 'still', v, to: v, vel: 0 });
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
  const all = () => [].concat(C.lift, C.press, C.dim, C.gone, C.known, C.star, C.btn, C.hot, [C.rec, C.cap, C.div, C.tipX, C.tipY, C.pOn, C.pDown]);

  function setPressed(i) { Q.pressed = i; C.press.forEach((c, j) => spring(c, j === i ? 1 : 0, SP.tap)); }
  function setHot(a, sp = SP.tap) { Q.hotA = a; C.hot.forEach((c, j) => spring(c, j === a ? 1 : 0, sp)); }
  // 打开：这一行浮起来（放大 3.5%、出白底和阴影），其他行和标题变虚，胶囊从下往上弹出，四个按钮依次晚 0.05 秒
  function open(i) {
    Q.host = i; Q.pressed = null; Q.active = i;
    C.press.forEach(c => spring(c, 0, SP.lift));
    C.lift.forEach((c, j) => spring(c, j === i ? 1 : 0, SP.lift));
    C.dim.forEach((c, j) => spring(c, j === i ? 0 : 1, SP.lift));
    spring(C.rec, 1, SP.lift); spring(C.cap, 1, SP.pop);
    C.btn.forEach((c, k) => spring(c, 1, SP.pop, 0.07 + k * 0.05));
    tween(C.div, 1, 0.2, easeOut, 0.2);
    if (onOpen) onOpen();
  }
  function close() {
    if (Q.active === null) return;
    Q.active = null;
    C.lift.forEach(c => spring(c, 0, SP.settle)); C.dim.forEach(c => spring(c, 0, SP.settle)); spring(C.rec, 0, SP.settle);
    setHot(null, SP.settle);
    tween(C.cap, 0, 0.13, easeOut); C.btn.forEach(c => tween(c, 0, 0.10, easeOut)); tween(C.div, 0, 0.1, easeOut);
  }
  const closeSoon = s => setTimeout(() => { if (!Q.dead) close(); }, s * 1000);
  function toggle(set, ch, i) { if (set.has(i)) { set.delete(i); spring(ch[i], 0, SP.pop); } else { set.add(i); spring(ch[i], 1, SP.pop); } if (onToggle) onToggle(); }
  Q.perform = a => {
    const i = Q.active; if (i === null) return;
    if (a === 0) { toggle(Q.knownSet, C.known, i); closeSoon(0.5); }
    else if (a === 2) { toggle(Q.starred, C.star, i); closeSoon(0.6); }
    else if (a === 1) closeSoon(0.12);   // 发音：真实 app 里在这里播放读音
    else {
      close(); tween(C.gone[i], 1, 0.22, easeOut, 0.1);
      setTimeout(() => { if (!Q.dead) spring(C.gone[i], 0, SP.settle); }, 1600);   // 演示：1.6 秒后放回来
    }
  };

  // —— 演示：5.5 秒一轮。手指滑到第 2 行、按住、弹出胶囊、去点「收藏」、离开、收起 ——
  function userTouched() {
    if (!autoplay) return;
    Q.autoGen++;
    tween(C.pOn, 0, 0.15, easeOut); spring(C.pDown, 0, SP.tap); setHot(null);
    const g = ++Q.resumeGen;
    setTimeout(() => {   // 停手 6 秒后复原，再接着演示
      if (Q.dead || g !== Q.resumeGen) return;
      close(); Q.pressed = null; C.press.forEach(c => spring(c, 0, SP.settle));
      Q.starred.clear(); Q.knownSet.clear(); C.star.forEach(c => spring(c, 0, SP.settle)); C.known.forEach(c => spring(c, 0, SP.settle));
      startAuto(0.9);
    }, 6000);
  }
  async function playOnce(t0, ok) {
    const at = async s => { await wait(t0 + s - nowS()); ok(); };
    snap(C.tipX, 304); snap(C.tipY, 262); tween(C.pOn, 1, 0.2, easeOut);
    spring(C.tipX, 290, SP.glide); spring(C.tipY, rowMidY(1) + 3, SP.glide);
    await at(0.55); spring(C.pDown, 1, SP.tap); setPressed(1);
    await at(0.95); open(1);
    await at(1.25); spring(C.pDown, 0, SP.tap);
    await at(1.50); spring(C.tipX, btnMidX(2) + 5, SP.glide); spring(C.tipY, pillMidY(1) + 9, SP.glide);
    await at(2.00); spring(C.pDown, 1, SP.tap); setHot(2);
    await at(2.12); Q.starred.add(1); spring(C.star[1], 1, SP.pop);
    await at(2.26); spring(C.pDown, 0, SP.tap); Q.hotA = null; C.hot.forEach(c => tween(c, 0, 0.25, easeOut));
    await at(2.50); spring(C.tipX, 268, SP.glide); spring(C.tipY, 226, SP.glide); tween(C.pOn, 0, 0.28, easeOut, 0.12);
    await at(2.85); close();
    await at(3.65); Q.starred.delete(1); tween(C.star[1], 0, 0.3, easeInOut);
  }
  function startAuto(delay) {
    const g = ++Q.autoGen, ok = () => { if (Q.dead || g !== Q.autoGen) throw 0; };
    (async () => {
      try {
        await wait(delay); ok();
        for (;;) { const t0 = nowS(); await playOnce(t0, ok); await wait(t0 + 5.5 - nowS()); ok(); }
      } catch (_) {}
    })();
  }
  // —— 手势：按住 0.32 秒打开（手指移动超过 24 取消）；点空白处收起；点胶囊里的按钮执行 ——
  let lpTimer = null, lpRow = null, lpX = 0, lpY = 0;
  Q.rowDown = (i, x, y) => {
    userTouched();
    if (Q.active !== null) { close(); return; }   // 打开时其他行不响应，点了等于点空白处
    setPressed(i); lpRow = i; lpX = x; lpY = y;
    clearTimeout(lpTimer); lpTimer = setTimeout(() => { if (lpRow === i) { lpRow = null; userTouched(); open(i); } }, 320);
  };
  Q.rowMove = (x, y) => { if (lpRow !== null && Math.hypot(x - lpX, y - lpY) > 24) Q.rowUp(); };
  Q.rowUp = () => { if (lpRow === null) return; lpRow = null; clearTimeout(lpTimer); if (Q.active === null) setPressed(null); };
  Q.bgTap = () => { userTouched(); close(); };
  Q.btnDown = a => { userTouched(); spring(C.hot[a], 1, SP.tap); };
  Q.btnUp = (a, fire) => { if (Q.hotA !== a) spring(C.hot[a], 0, SP.tap); if (fire) Q.perform(a); };
  Q.step = () => { const now = nowS(), dt = Math.min(0.05, Math.max(0, now - Q.last)); Q.last = now; all().forEach(c => stepChan(c, dt, now)); };
  Q.kill = () => { Q.dead = true; Q.autoGen++; Q.resumeGen++; };
  // 每帧要改的样式（350×350 的卡片坐标）
  Q.styles = () => {
    const rec = C.rec.v, cap = C.cap.v;
    return {
      title: `filter:blur(${(2.5 * rec).toFixed(2)}px);opacity:${(1 - 0.66 * clamp01(rec)).toFixed(3)}`,
      foot: `filter:blur(${(2.5 * rec).toFixed(2)}px);opacity:${(1 - 0.66 * clamp01(rec)).toFixed(3)}`,
      rows: WORDS.map((_, i) => {
        const lf = C.lift[i].v, pr = C.press[i].v * (1 - clamp01(lf)), dm = C.dim[i].v;
        return `z-index:${Q.host === i ? 2 : 1};transform:scale(${(1 + 0.035 * lf - 0.025 * pr).toFixed(4)});filter:blur(${(2.5 * Math.max(0, dm)).toFixed(2)}px);opacity:${((1 - 0.66 * clamp01(dm)) * (1 - clamp01(C.gone[i].v))).toFixed(3)};background:rgba(23,23,28,${(0.055 * clamp01(pr)).toFixed(3)})`;
      }),
      bgs: WORDS.map((_, i) => { const lf = clamp01(C.lift[i].v); return `opacity:${lf.toFixed(3)};box-shadow:inset 0 0 0 .5px rgba(0,0,0,.06),0 14px 44px rgba(40,20,90,${(0.16 * lf).toFixed(3)}),0 1px 2px rgba(40,20,90,${(0.08 * lf).toFixed(3)})`; }),
      known: WORDS.map((_, i) => { const v = C.known[i].v; return v < 0.01 ? 'display:none' : `transform:scale(${(0.3 + 0.7 * v).toFixed(3)});opacity:${clamp01(v).toFixed(3)}`; }),
      star: WORDS.map((_, i) => { const v = C.star[i].v; return v < 0.01 ? 'display:none' : `transform:scale(${(0.3 + 0.7 * v).toFixed(3)});opacity:${clamp01(v).toFixed(3)}`; }),
      cap: `top:${(pillMidY(Q.host) - L.pillH / 2).toFixed(1)}px;transform:translateY(${(8 * (1 - cap)).toFixed(2)}px) scale(${(0.7 + 0.3 * cap).toFixed(4)});opacity:${clamp01(cap).toFixed(3)};pointer-events:${Q.active !== null ? 'auto' : 'none'}`,
      btns: ACTIONS.map((_, k) => { const b = C.btn[k].v, h = C.hot[k].v; return `transform:scale(${((0.3 + 0.7 * b) * (1 - 0.08 * h)).toFixed(4)});opacity:${clamp01(b).toFixed(3)};background:rgba(255,255,255,${(0.16 * clamp01(h)).toFixed(3)})`; }),
      lit: [Q.knownSet.has(Q.host), false, Q.starred.has(Q.host), false],
      div: `opacity:${clamp01(C.div.v).toFixed(3)}`,
      tip: `opacity:${clamp01(C.pOn.v).toFixed(3)};transform:translate(${(C.tipX.v - 17).toFixed(1)}px,${(C.tipY.v - 17).toFixed(1)}px) scale(${(1 - 0.12 * C.pDown.v).toFixed(3)})`
    };
  };
  if (autoplay) startAuto(1.5);
  return Q;
}

// —— 小程序接线 ——
const ICON_URI = {"known": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZT0iI2ZmZmZmZiIgc3Ryb2tlLW9wYWNpdHk9Ii45NCIgc3Ryb2tlLXdpZHRoPSIxLjciIHN0cm9rZS1saW5lY2FwPSJyb3VuZCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIgdmlld0JveD0iMCAwIDI0IDI0Ij48Y2lyY2xlIGN4PSIxMiIgY3k9IjEyIiByPSI4LjUiLz48cGF0aCBkPSJNOC4zIDEyLjNsMi42IDIuNSA0LjgtNS4yIi8+PC9zdmc+", "knownOn": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZS13aWR0aD0iMS43IiBzdHJva2UtbGluZWNhcD0icm91bmQiIHN0cm9rZS1saW5lam9pbj0icm91bmQiIHZpZXdCb3g9IjAgMCAyNCAyNCI+PGNpcmNsZSBjeD0iMTIiIGN5PSIxMiIgcj0iOSIgZmlsbD0iI2ZmZiIgc3Ryb2tlPSJub25lIi8+PHBhdGggZD0iTTguMyAxMi4zbDIuNiAyLjUgNC44LTUuMiIgc3Ryb2tlPSIjMTIxMzE3Ii8+PC9zdmc+", "speak": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZT0iI2ZmZmZmZiIgc3Ryb2tlLW9wYWNpdHk9Ii45NCIgc3Ryb2tlLXdpZHRoPSIxLjciIHN0cm9rZS1saW5lY2FwPSJyb3VuZCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIgdmlld0JveD0iMCAwIDI0IDI0Ij48cGF0aCBkPSJNNC41IDkuNWgzbDQuNS0zLjh2MTIuNkw3LjUgMTQuNWgtM1oiLz48cGF0aCBkPSJNMTUuNiA5LjJhNCA0IDAgMCAxIDAgNS42TTE4LjMgNi42YTcuNiA3LjYgMCAwIDEgMCAxMC44Ii8+PC9zdmc+", "star": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZT0iI2ZmZmZmZiIgc3Ryb2tlLW9wYWNpdHk9Ii45NCIgc3Ryb2tlLXdpZHRoPSIxLjciIHN0cm9rZS1saW5lY2FwPSJyb3VuZCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIgdmlld0JveD0iMCAwIDI0IDI0Ij48cGF0aCBkPSJNMTIgMy44bDIuNSA1LjIgNS42LjctNC4xIDMuOSAxIDUuNi01LTIuOC01IDIuOCAxLTUuNi00LjEtMy45IDUuNi0uN1oiLz48L3N2Zz4=", "starOn": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHN0cm9rZS13aWR0aD0iMS43IiBzdHJva2UtbGluZWpvaW49InJvdW5kIiB2aWV3Qm94PSIwIDAgMjQgMjQiPjxwYXRoIGQ9Ik0xMiAzLjhsMi41IDUuMiA1LjYuNy00LjEgMy45IDEgNS42LTUtMi44LTUgMi44IDEtNS42LTQuMS0zLjkgNS42LS43WiIgZmlsbD0iI0ZGQjAxRiIgc3Ryb2tlPSIjRkZCMDFGIi8+PC9zdmc+", "trash": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZT0iI2ZmZmZmZiIgc3Ryb2tlLW9wYWNpdHk9Ii45NCIgc3Ryb2tlLXdpZHRoPSIxLjciIHN0cm9rZS1saW5lY2FwPSJyb3VuZCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIgdmlld0JveD0iMCAwIDI0IDI0Ij48cGF0aCBkPSJNNC41IDdoMTVNOS41IDdWNC44aDVWN002LjUgN2wuOSAxMi4yaDkuMkwxNy41IDdNMTAuMiAxMC41djUuNU0xMy44IDEwLjV2NS41Ii8+PC9zdmc+", "plus": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZS13aWR0aD0iMiIgc3Ryb2tlLWxpbmVjYXA9InJvdW5kIiB2aWV3Qm94PSIwIDAgMjQgMjQiPjxwYXRoIGQ9Ik0xMiA1LjV2MTNNNS41IDEyaDEzIiBzdHJva2U9IiMxNzE3MWMiLz48L3N2Zz4=", "badgeKnown": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIGZpbGw9Im5vbmUiIHN0cm9rZS1saW5lY2FwPSJyb3VuZCIgc3Ryb2tlLWxpbmVqb2luPSJyb3VuZCIgdmlld0JveD0iMCAwIDI0IDI0Ij48Y2lyY2xlIGN4PSIxMiIgY3k9IjEyIiByPSI5IiBmaWxsPSIjMTBiOTgxIiBzdHJva2U9Im5vbmUiLz48cGF0aCBkPSJNOC4zIDEyLjNsMi42IDIuNSA0LjgtNS4yIiBzdHJva2U9IiNmZmYiIHN0cm9rZS13aWR0aD0iMi40Ii8+PC9zdmc+", "badgeStar": "data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHN0cm9rZS13aWR0aD0iMS43IiBzdHJva2UtbGluZWpvaW49InJvdW5kIiB2aWV3Qm94PSIwIDAgMjQgMjQiPjxwYXRoIGQ9Ik0xMiAzLjhsMi41IDUuMiA1LjYuNy00LjEgMy45IDEgNS42LTUtMi44LTUgMi44IDEtNS42LTQuMS0zLjkgNS42LS43WiIgZmlsbD0iI0YyOTEwMCIgc3Ryb2tlPSIjRjI5MTAwIi8+PC9zdmc+"};   // 图标是 SVG 转成的 base64 图片
Component({
  properties: { height: { type: Number, value: 420 }, autoplay: { type: Boolean, value: true } },
  data: { h: 420, k: 1, ox: 0, oy: 0, words: WORDS, acts: ACTIONS, icons: ICON_URI, st: null },
  lifetimes: {
    ready() {
      this.qa = makeQuick({ autoplay: this.data.autoplay, onOpen: () => wx.vibrateShort({ type: 'medium' }), onToggle: () => wx.vibrateShort({ type: 'light' }) })
      this.createSelectorQuery().select('.c-qa').boundingClientRect(r => {
        const h = this.data.height, raw = Math.min(r.width, h) * 0.875 / 350, k = Math.abs(raw - 1) < 0.03 ? 1 : raw   // 卡片按 350×350 设计
        this.prev = {}
        this.setData({ h, k, ox: (r.width - 350 * k) / 2, oy: (h - 350 * k) / 2, st: this.qa.styles() }, () => this.loop())
      }).exec()
    },
    detached() { this.dead = true; if (this.qa) this.qa.kill() }
  },
  methods: {
    // 每帧只把变了的样式 setData 过去
    loop() {
      if (this.dead) return
      this.qa.step()
      const st = this.qa.styles(), d = {}, prev = this.prev
      const walk = (k, v) => { if (Array.isArray(v)) v.forEach((x, i) => walk(`${k}[${i}]`, x)); else if (prev[k] !== v) { prev[k] = v; d['st.' + k] = v } }
      for (const k in st) walk(k, st[k])
      if (Object.keys(d).length) this.setData(d)
      setTimeout(() => this.loop(), 16)
    },
    onBg() { if (this.qa) this.qa.bgTap() },
    onRowDown(e) { const t = e.touches[0]; if (this.qa) this.qa.rowDown(+e.currentTarget.dataset.i, t.clientX, t.clientY) },
    onRowMove(e) { const t = e.touches[0]; if (this.qa) this.qa.rowMove(t.clientX, t.clientY) },
    onRowUp() { if (this.qa) this.qa.rowUp() },
    onBtnDown(e) { if (this.qa) this.qa.btnDown(+e.currentTarget.dataset.a) },
    onBtnUp(e) { if (this.qa) this.qa.btnUp(+e.currentTarget.dataset.a, true) }
  }
})
