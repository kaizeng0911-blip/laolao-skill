// 例子：习惯打卡日历。一周的那一行原地展开成整月，下面的打卡记录收成一条；选中的黑圆点用较利落的弹簧追过去，细圈晚半拍跟上
// 颜色、尺寸、弹簧、演示脚本都照搬参考实现，内容换成打卡：过去的日子是打卡记录，今天之后是待打卡
const M = { side: 352, pad: 22, col: 44, row: 32, rows: 5, fold: 26, weekInset: 4, gridTop: 108, monthH: 160, weekH: 40, gap: 10, bottom: 20, entry: 54, disk: 30, ring: 36, segW: 124 };
const MOTION = { morph: [0.42, 0.84], track: [0.34, 0.80], trail: [0.44, 0.80], swap: [0.36, 0.86], tap: [0.3, 0.7] }, LEAD = 1.15, CYCLE = 5.5, HOLD = 6;
const DAYS = 30, TODAY = 19, CANON = 18;   // 2026 年 11 月 1 日是周日，所以 序号 = 日 − 1
const WD = ['日', '一', '二', '三', '四', '五', '六'];
const TONE = { sage: '#9DB193', mist: '#9AA9C4', clay: '#D4A78C' }, ACCENT = '#FF5A2D';
const E = (title, detail, time, tone, done = true) => ({ title, detail, time, tone: TONE[tone], done });
// 每天的打卡（过去 = 打卡记录和打卡时间；今天之后 = 待打卡和提醒时间）
const LOG = {
  3: [E('早起', '已打卡 · 连续 3 天', '6:50', 'clay')],
  5: [E('夜跑 3 公里', '已打卡 · 用时 19 分钟', '20:15', 'clay')],
  9: [E('背单词 30 个', '已打卡 · 正确率 92%', '7:40', 'sage'), E('读书 20 页', '已打卡 · 《小王子》', '22:10', 'mist')],
  12: [E('喝水 8 杯', '已打卡 · 8/8 杯', '21:30', 'mist')],
  14: [E('冥想 10 分钟', '已打卡 · 睡前', '23:00', 'sage')],
  16: [E('背单词 30 个', '已打卡 · 正确率 88%', '7:35', 'sage'), E('夜跑 3 公里', '已打卡 · 用时 18 分钟', '20:40', 'clay')],
  17: [E('背单词 30 个', '已打卡 · 连续 8 天', '7:45', 'sage'), E('喝水 8 杯', '已打卡 · 8/8 杯', '21:20', 'mist')],
  18: [E('背单词 30 个', '已打卡 · 连续 9 天', '7:42', 'sage'), E('夜跑 3 公里', '已打卡 · 用时 18 分钟', '20:30', 'clay'), E('喝水 8 杯', '已打卡 · 8/8 杯', '21:05', 'mist')],
  19: [E('背单词 30 个', '已打卡 · 连续 10 天', '7:38', 'sage'), E('喝水 8 杯', '还差 3 杯 · 5/8', '待打卡', 'mist', false)],
  20: [E('夜跑 3 公里', '待打卡 · 河边一圈', '20:30', 'clay', false), E('读书 20 页', '待打卡 · 《小王子》', '22:00', 'mist', false)],
  23: [E('早起', '待打卡 · 闹钟 6:40', '6:40', 'clay', false)],
  24: [E('冥想 10 分钟', '待打卡 · 睡前', '23:00', 'sage', false)],
  26: [E('背单词 30 个', '待打卡 · 第 17 天', '7:40', 'sage', false), E('喝水 8 杯', '待打卡 · 每 2 小时提醒', '9:00', 'mist', false), E('夜跑 3 公里', '待打卡 · 河边一圈', '20:30', 'clay', false)],
  29: [E('读书 20 页', '待打卡 · 周末多读一点', '10:00', 'mist', false)],
};
const rowOf = d => Math.floor((d - 1) / 7), colOf = d => (d - 1) % 7;
function caption(d) {
  const es = LOG[d] || [], n = es.length;
  const tail = n === 0 ? '没有打卡' : d > TODAY ? `${n} 项待打卡` : `打卡 ${es.filter(e => e.done).length}/${n}`;
  return `周${WD[colOf(d)]} ${d} 日 · ${tail}`;
}
// 35 个格子：30 天 + 下个月 1–5 号（灰色，点不了）
const CELLS = Array.from({ length: 35 }, (_, i) => {
  const inMonth = i < DAYS, day = inMonth ? i + 1 : i - DAYS + 1, today = inMonth && day === TODAY;
  return { day, inMonth, today, color: !inMonth ? 'rgba(20,21,24,.20)' : today ? ACCENT : '#141518', dot: inMonth && LOG[day] ? (today ? 'rgba(255,90,45,.7)' : 'rgba(20,21,24,.24)') : '' };
});
const clamp01 = v => Math.min(1, Math.max(0, v)), lerp = (a, b, t) => a + (b - a) * t;
const easeOut = t => 1 - (1 - clamp01(t)) ** 2;
// timingCurve(0.4, 0, 0.2, 1)：手指移动的曲线
function bezier(x1, y1, x2, y2) {
  const f = (a, b, t) => 3 * a * (1 - t) ** 2 * t + 3 * b * (1 - t) * t * t + t ** 3;
  return x => { x = clamp01(x); let lo = 0, hi = 1, t = x; for (let i = 0; i < 24; i++) { t = (lo + hi) / 2; if (f(x1, x2, t) < x) lo = t; else hi = t; } return f(y1, y2, t); };
}
const glide = bezier(0.4, 0, 0.2, 1);

function makeCalendar({ autoplay = true, onPick } = {}) {
  const clock = () => Date.now() / 1000;
  const chan = v => ({ v, vel: 0, mode: 'still', to: v, start: 0 });
  const spring = (c, to, [r, z], delay = 0) => Object.assign(c, { mode: 'spring', to, k: (2 * Math.PI / r) ** 2, d: 4 * Math.PI * z / r, start: clock() + delay });
  const tween = (c, to, dur, ease = easeOut, delay = 0) => Object.assign(c, { mode: 'tween', to, dur, ease, start: clock() + delay, from: null });
  const set = (c, v) => Object.assign(c, { v, to: v, vel: 0, mode: 'still' });
  const S = {
    expanded: false, selected: CANON, holdUntil: -1, lastT: clock(),
    gridH: chan(M.weekH), rowsY: [], rowsOp: [], wd: WD.map((_, c) => chan(c === colOf(CANON) ? 1 : 0)), thumb: chan(0),
    dx: chan(0), dy: chan(0), rx: chan(0), ry: chan(0),
    listOff: chan(6), restOp: chan(1), badge: chan(0), cap: chan(1), capText: caption(CANON),
    lists: [{ day: CANON, op: chan(1) }, { day: null, op: chan(0) }], front: 0,
    tx: chan(299), ty: chan(39), tvis: chan(0), tdown: chan(0),
  };
  const weekRow = () => rowOf(S.selected);
  const rowY = r => S.expanded ? r * M.row : M.weekInset + (r - weekRow()) * M.fold;
  const visible = r => S.expanded || r === weekRow();
  for (let r = 0; r < M.rows; r++) { S.rowsY.push(chan(rowY(r))); S.rowsOp.push(chan(visible(r) ? 1 : 0)); }
  const selX = () => (colOf(S.selected) + 0.5) * M.col, selY = () => rowY(weekRow()) + M.row / 2;
  set(S.dx, selX()); set(S.dy, selY()); set(S.rx, selX()); set(S.ry, selY());
  const all = () => [S.gridH, ...S.rowsY, ...S.rowsOp, ...S.wd, S.thumb, S.dx, S.dy, S.rx, S.ry, S.listOff, S.restOp, S.badge, S.cap, ...S.lists.map(l => l.op), S.tx, S.ty, S.tvis, S.tdown];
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
    if (Math.abs(c.v - c.to) < 1e-3 && Math.abs(c.vel) < 1e-2) { c.v = c.to; c.vel = 0; c.mode = 'still'; }
  }
  // 每一行的位置：展开时按 32 排开，收起时以选中那周为准按 26 叠起来；离选中那行越远晚 0.016 秒
  function layoutRows(opacityAnim) {
    const wr = weekRow();
    for (let r = 0; r < M.rows; r++) {
      spring(S.rowsY[r], rowY(r), MOTION.morph, 0.016 * Math.abs(r - wr));
      if (opacityAnim === 'open') tween(S.rowsOp[r], visible(r) ? 1 : 0, 0.26, easeOut, 0.03);
      else tween(S.rowsOp[r], visible(r) ? 1 : 0, 0.12);
    }
  }
  S.setExpanded = v => {
    if (v === S.expanded) return false;
    S.expanded = v;
    spring(S.gridH, v ? M.monthH : M.weekH, MOTION.morph);
    layoutRows(v ? 'open' : 'close');
    spring(S.dy, selY(), MOTION.morph); spring(S.ry, selY(), MOTION.morph);
    spring(S.thumb, v ? 1 : 0, MOTION.morph);
    spring(S.listOff, v ? 0 : 6, MOTION.morph); spring(S.restOp, v ? 0 : 1, MOTION.morph); spring(S.badge, v ? 1 : 0, MOTION.morph);
    return true;
  };
  S.select = day => {
    if (day === S.selected) return false;
    const oldRow = weekRow();
    S.selected = day;
    if (!S.expanded && weekRow() !== oldRow) layoutRows('close');
    // 黑圆点：利落的弹簧；细圈：软一点，晚半拍到
    spring(S.dx, selX(), MOTION.track); spring(S.dy, selY(), MOTION.track);
    spring(S.rx, selX(), MOTION.trail); spring(S.ry, selY(), MOTION.trail);
    S.wd.forEach((c, i) => tween(c, i === colOf(day) ? 1 : 0, 0.14));
    S.capText = caption(day); set(S.cap, 0); spring(S.cap, 1, MOTION.swap);
    // 下面的打卡记录：旧的 0.11 秒淡出变糊，新的晚 0.07 秒、用 0.22 秒淡入
    const old = S.lists[S.front]; S.front = 1 - S.front;
    tween(old.op, 0, 0.11);
    const nw = S.lists[S.front]; nw.day = day; set(nw.op, 0); tween(nw.op, 1, 0.22, easeOut, 0.07);
    return true;
  };
  const held = () => clock() < S.holdUntil;
  // 用户一碰：停 6 秒演示，演示用的手指立刻消失
  S.hold = () => { S.holdUntil = clock() + HOLD; set(S.tvis, 0); set(S.tdown, 0); };
  S.userSelect = day => { S.hold(); if (S.select(day) && onPick) onPick(); };
  S.userExpand = v => { S.hold(); if (S.setExpanded(v) && onPick) onPick(); };

  // —— 自动演示：手指点「月」→ 26 日 → 18 日 →「周」，一轮 5.5 秒 ——
  const dayPoint = d => [M.pad + (colOf(d) + 0.5) * M.col, M.gridTop + (rowOf(d) + 0.5) * M.row];
  const MONTH_SEG = [M.side - M.pad - M.segW * 0.25, 39], WEEK_SEG = [M.side - M.pad - M.segW * 0.75, 39];
  function* tap([x, y], travel, action) {
    if (held()) return false;
    if (S.tvis.to > 0.5) {
      tween(S.tx, x, travel || 0.001, glide); tween(S.ty, y, travel || 0.001, glide);
      yield travel + 0.12;
    } else {
      set(S.tx, x); set(S.ty, y); tween(S.tvis, 1, 0.18);
      yield 0.30;
    }
    if (held()) return false;
    tween(S.tdown, 1, 0.09);
    yield 0.09;
    if (held()) return false;
    action();
    spring(S.tdown, 0, MOTION.tap);
    return true;
  }
  function* demo() {
    yield LEAD;
    for (;;) {
      if (held()) { yield 0.4; continue; }
      const started = clock();
      // 回到起点：收起、选中 18 日
      if (S.expanded || S.selected !== CANON) { S.setExpanded(false); S.select(CANON); yield 0.9; continue; }
      script: {
        if (!(yield* tap(MONTH_SEG, 0, () => S.setExpanded(true)))) break script;
        yield 0.32;
        if (!(yield* tap(dayPoint(26), 0.36, () => S.select(26)))) break script;
        yield 0.30;
        if (!(yield* tap(dayPoint(18), 0.32, () => S.select(18)))) break script;
        yield 0.26;
        if (!(yield* tap(WEEK_SEG, 0.38, () => S.setExpanded(false)))) break script;
        yield 0.26;
        tween(S.tvis, 0, 0.2);
      }
      const rest = CYCLE - (clock() - started);
      if (rest > 0) yield rest;
    }
  }
  const gen = autoplay ? demo() : null;
  let wakeAt = clock();
  S.step = () => {
    const now = clock(), dt = Math.min(0.05, Math.max(0, now - S.lastT)); S.lastT = now;
    all().forEach(c => stepChan(c, dt, now));
    while (gen && now >= wakeAt) { const r = gen.next(); if (r.done) break; wakeAt = now + (r.value || 0); }
  };

  const px = v => v.toFixed(2) + 'px';
  S.styles = () => {
    const dx = S.dx.v - M.disk / 2, dy = S.dy.v - M.disk / 2, wellTop = M.gridTop + S.gridH.v + M.gap;
    const ink = a => `color:rgba(20,21,24,${a.toFixed(3)})`;
    return {
      cap: S.capText, capSt: `opacity:${(0.35 + 0.65 * clamp01(S.cap.v)).toFixed(3)};filter:blur(${(1.6 * (1 - clamp01(S.cap.v))).toFixed(2)}px)`,
      wd: S.wd.map(c => ink(0.28 + 0.72 * c.v)),
      thumb: `transform:translateX(${(2.5 + (M.segW / 2 - 2) * S.thumb.v).toFixed(2)}px)`,
      seg: [ink(1 - 0.54 * S.thumb.v), ink(0.46 + 0.54 * S.thumb.v)],
      gclip: `height:${px(S.gridH.v + 10)}`,
      rows: S.rowsY.map((c, r) => `transform:translateY(${px(c.v)});opacity:${clamp01(S.rowsOp[r].v).toFixed(3)}`),
      disk: `transform:translate(${px(dx)},${px(dy)})`,
      ring: `transform:translate(${px(S.rx.v - M.ring / 2)},${px(S.ry.v - M.ring / 2)})`,
      mask: `transform:translate(${px(dx)},${px(dy)})`, inv: `transform:translate(${px(-dx)},${px(-dy)})`,
      well: `transform:translateY(${px(wellTop)});height:${px(M.side - M.bottom - wellTop)}`,
      lists: S.lists.map(l => `opacity:${clamp01(l.op.v).toFixed(3)};filter:blur(${(2 * (1 - clamp01(l.op.v))).toFixed(2)}px)`),
      listDays: S.lists.map(l => l.day),
      ents: [0, 1, 2].map(i => `transform:translateY(${px(S.listOff.v + i * M.entry)});opacity:${(i === 0 ? 1 : clamp01(S.restOp.v)).toFixed(3)}`),
      empty: `transform:translateY(${px(S.listOff.v)})`,
      badge: `opacity:${clamp01(S.badge.v).toFixed(3)};transform:scale(${(0.8 + 0.2 * clamp01(S.badge.v)).toFixed(4)})`, badgeOn: S.badge.v > 0.01,
      touch: `opacity:${clamp01(S.tvis.v).toFixed(3)};transform:translate(${px(S.tx.v - 12)},${px(S.ty.v - 12)}) scale(${(1 - 0.2 * S.tdown.v).toFixed(4)})`,
    };
  };
  return S;
}

// —— 小程序接线 ——
const ROWS = Array.from({ length: 5 }, (_, r) => CELLS.slice(r * 7, r * 7 + 7).map((c, j) => Object.assign({ i: r * 7 + j }, c)));
const listOf = day => (day && LOG[day] ? LOG[day].slice(0, 3) : []);
Component({
  properties: { height: { type: Number, value: 420 }, autoplay: { type: Boolean, value: true } },
  data: { h: 420, k: 1, ox: 0, oy: 0, wd: WD, rows: ROWS, lists: [[], []], st: null },
  lifetimes: {
    ready() {
      this.cal = makeCalendar({ autoplay: this.data.autoplay, onPick: () => wx.vibrateShort({ type: 'light' }) });
      this.createSelectorQuery().select('.c-cl').boundingClientRect(r => {
        const h = this.data.height, k = Math.min(r.width, h) / 393;   // 卡片按 352 设计，按短边缩放
        this.prev = {}; this.days = [undefined, undefined]; this.k = k;
        this.setData({ h, k, ox: (r.width - 352 * k) / 2, oy: (h - 352 * k) / 2, st: this.cal.styles() }, () => this.loop());
      }).exec();
    },
    detached() { this.dead = true; }
  },
  methods: {
    // 每帧只把变了的 setData 过去；换天时才重填那一列打卡记录
    loop() {
      if (this.dead) return;
      this.cal.step();
      const st = this.cal.styles(), d = {}, prev = this.prev;
      const walk = (k, v) => { if (Array.isArray(v)) v.forEach((x, i) => walk(`${k}[${i}]`, x)); else if (prev[k] !== v) { prev[k] = v; d['st.' + k] = v; } };
      for (const k in st) if (k !== 'listDays') walk(k, st[k]);
      st.listDays.forEach((day, i) => { if (this.days[i] !== day) { this.days[i] = day; d[`lists[${i}]`] = listOf(day); } });
      if (Object.keys(d).length) this.setData(d);
      setTimeout(() => this.loop(), 16);
    },
    onDay(e) {
      const d = +e.currentTarget.dataset.d, r = +e.currentTarget.dataset.r;
      if (!d || this.swiped || !(this.cal.expanded || r === rowOf(this.cal.selected))) return;   // 收起时只有选中那一行能点
      this.cal.userSelect(d);
    },
    onSeg(e) { if (!this.swiped) this.cal.userExpand(e.currentTarget.dataset.x === '1'); },
    // 竖着划：往下展开成整月，往上收回一周
    onStart(e) { const t = e.touches[0]; this.sx = t.clientX; this.sy = t.clientY; this.swiped = false; },
    onEnd(e) {
      const t = e.changedTouches[0], dx = (t.clientX - this.sx) / this.k, dy = (t.clientY - this.sy) / this.k;
      if (Math.hypot(dx, dy) >= 14) { this.swiped = true; if (Math.abs(dy) > 24 && Math.abs(dy) > Math.abs(dx)) this.cal.userExpand(dy > 0); }
    }
  }
})
