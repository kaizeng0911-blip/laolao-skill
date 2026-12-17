// 需要基础库 2.16.1 及以上（卡背先画在离屏 canvas 上）
// 卡背：白边 + 奶油底，上面随机撒一些界面小元素（小图标、爱心、开关、四角星、加载点、单选、小按钮）
// 每张牌种子不同，图案都不一样；iOS、安卓用同一套随机数，四端画出来一模一样
const ART = { deep: '#3b1f9c', vio: '#7350e6', pink: '#ec4899', fuch: '#d946ef', lilac: '#d8ccf7', cream: '#f8f1e6' };
function seeded(seed) {
  let s = (Math.imul(seed, 2654435761) + 88172645) >>> 0;
  const next = () => { s = (Math.imul(s, 1664525) + 1013904223) >>> 0; return (s >>> 8) / 16777216; };
  return { next, range: (a, b) => a + (b - a) * next(), int: n => Math.min(n - 1, Math.floor(next() * n)) };
}
function rrect(g, x, y, w, h, r) {
  g.beginPath(); g.moveTo(x + r, y); g.arcTo(x + w, y, x + w, y + h, r); g.arcTo(x + w, y + h, x, y + h, r);
  g.arcTo(x, y + h, x, y, r); g.arcTo(x, y, x + w, y, r); g.closePath();
}
function dot(g, x, y, r) { g.beginPath(); g.arc(x, y, r, 0, Math.PI * 2); g.fill(); }
function heart(g, s) {
  const p = (x, y) => [x * s, y * s];
  g.beginPath(); g.moveTo(...p(0, 0.38));
  g.bezierCurveTo(...p(-0.06, 0.32), ...p(-0.5, 0.08), ...p(-0.5, -0.14));
  g.bezierCurveTo(...p(-0.5, -0.34), ...p(-0.36, -0.46), ...p(-0.22, -0.46));
  g.bezierCurveTo(...p(-0.11, -0.46), ...p(-0.03, -0.4), ...p(0, -0.31));
  g.bezierCurveTo(...p(0.03, -0.4), ...p(0.11, -0.46), ...p(0.22, -0.46));
  g.bezierCurveTo(...p(0.36, -0.46), ...p(0.5, -0.34), ...p(0.5, -0.14));
  g.bezierCurveTo(...p(0.5, 0.08), ...p(0.06, 0.32), ...p(0, 0.38));
  g.closePath(); g.fill();
}
function sparkle(g, s) {
  const h = s / 2; g.beginPath(); g.moveTo(0, -h);
  g.quadraticCurveTo(0, 0, h, 0); g.quadraticCurveTo(0, 0, 0, h); g.quadraticCurveTo(0, 0, -h, 0); g.quadraticCurveTo(0, 0, 0, -h);
  g.closePath(); g.fill();
}
function motif(g, kind, pick, s) {
  if (kind < 0.26) {                                   // 小 app 图标
    const t = s * 0.92; g.fillStyle = pick === 1 ? ART.vio : ART.deep; rrect(g, -t / 2, -t / 2, t, t, t * 0.24); g.fill();
    g.fillStyle = '#fff';
    if (pick === 0) heart(g, t * 0.5);
    else if (pick === 1) sparkle(g, t * 0.56);
    else if (pick === 2) dot(g, 0, 0, t * 0.16);
    else { rrect(g, -t * 0.22, -t * 0.05, t * 0.44, t * 0.1, t * 0.05); g.fill(); rrect(g, -t * 0.05, -t * 0.22, t * 0.1, t * 0.44, t * 0.05); g.fill(); }
  } else if (kind < 0.44) {                            // 爱心
    g.fillStyle = pick === 0 ? ART.fuch : ART.pink; heart(g, s * 0.8);
  } else if (kind < 0.58) {                            // 开关：开是紫底圆点在右，关是浅紫圆点在左
    const on = pick < 2, w = s * 0.92, h = w * 0.54;
    g.fillStyle = on ? ART.vio : ART.lilac; rrect(g, -w / 2, -h / 2, w, h, h / 2); g.fill();
    g.fillStyle = '#fff'; dot(g, (on ? 1 : -1) * (w / 2 - h / 2), 0, h * 0.36);
  } else if (kind < 0.70) {                            // 四角星
    g.fillStyle = pick < 2 ? ART.vio : ART.pink; sparkle(g, s * 0.7);
  } else if (kind < 0.80) {                            // 加载中的三个点
    [ART.deep, ART.vio, ART.pink].forEach((c, k) => { g.fillStyle = c; dot(g, (k - 1) * s * 0.3, 0, s * 0.1); });
  } else if (kind < 0.90) {                            // 单选按钮
    g.strokeStyle = ART.deep; g.lineWidth = s * 0.09; g.beginPath(); g.arc(0, 0, s * 0.3, 0, Math.PI * 2); g.stroke();
    g.fillStyle = ART.pink; dot(g, 0, 0, s * 0.14);
  } else {                                             // 小按钮
    g.fillStyle = ART.pink; rrect(g, -s * 0.45, -s * 0.18, s * 0.9, s * 0.36, s * 0.18); g.fill();
    g.fillStyle = '#fff'; rrect(g, -s * 0.21, -s * 0.035, s * 0.42, s * 0.07, s * 0.035); g.fill();
  }
}
// 把一张卡背连阴影画进画布 c（S 是像素倍数）；阴影参数不跟着 scale 走，所以要乘 S
function paintCard(c, seed, w, h, pad, S) {
  const g = c.getContext('2d'); g.scale(S, S); g.translate(pad, pad);
  const r = w * 0.09, b = w * 0.034, ir = r - b * 0.55, iw = w - 2 * b, ih = h - 2 * b;
  g.save(); g.shadowColor = 'rgba(24,10,70,.34)'; g.shadowBlur = pad * 0.62 * S; g.shadowOffsetY = pad * 0.2 * S;
  rrect(g, 0, 0, w, h, r); g.fillStyle = '#fff'; g.fill(); g.restore();
  g.save(); g.shadowColor = 'rgba(24,10,70,.35)'; g.shadowBlur = w * 0.011 * S;
  rrect(g, 0, 0, w, h, r); g.fillStyle = '#fff'; g.fill(); g.restore();
  rrect(g, b, b, iw, ih, ir); g.fillStyle = ART.cream; g.fill();
  g.save(); g.clip();
  const R = seeded(seed), cell = iw / 5, rows = Math.ceil(ih / cell) + 1;
  for (let row = -1; row < rows; row++) for (let col = -1; col <= 5; col++) {
    const st = row & 1 ? 0.5 : 0, jx = R.range(-0.2, 0.2), jy = R.range(-0.2, 0.2);
    const x = b + (col + 0.5 + st + jx) * cell, y = b + (row + 0.5 + jy) * cell;
    const kind = R.next(), rot = R.range(-0.6, 0.6), sz = cell * R.range(0.66, 0.84), pick = R.int(4);
    g.save(); g.translate(x, y); g.rotate(rot); motif(g, kind, pick, sz); g.restore();
    if (R.next() < 0.7) {                               // 图案之间的小圆点
      const side = R.next() < 0.5 ? -1 : 1, ox = R.range(0.38, 0.6), oy = R.range(0.38, 0.55), fr = R.range(0.035, 0.065);
      g.fillStyle = R.next() < 0.5 ? ART.deep : ART.pink; dot(g, x + side * ox * cell, y + oy * cell, fr * cell);
    }
  }
  g.restore();
  rrect(g, b, b, iw, ih, ir); g.strokeStyle = 'rgba(59,31,156,.10)'; g.lineWidth = w * 0.0045; g.stroke();
}

// 参数和参考实现一致：24 张牌，每张间隔 0.100 弧度，两侧再张开 1 格
const N = 24, STEP = 0.100, PART = 1.0, PERIOD = 5.5;
const FAN_AUTO = [210, 22.5], FAN_USER = [150, 19.0], LIFT = [320, 19];
const AUTO_KEYS = [[0.30, 1.20, 6, 13], [2.15, 0.95, 13, 8], [3.50, 0.50, 8, 7], [4.45, 0.50, 7, 6]];   // 6→13→8→7→6
const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
const smoothstep = (a, b, x) => { const t = clamp((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); };
const smoother = u => { const t = clamp(u, 0, 1); return t * t * t * (t * (6 * t - 15) + 10); };
const bump = d => 1 - smoothstep(0.18, 1.0, d);
const rubber = x => 1.6 * (1 - 1 / (x * 0.55 / 1.6 + 1));
function autoTarget(t) {
  const tt = ((t % PERIOD) + PERIOD) % PERIOD; let p = 6;
  for (const [st, du, a, b] of AUTO_KEYS) if (tt >= st) p = a + (b - a) * smoother((tt - st) / du);
  return p;
}
// 一个扇面的全部状态；时间单位是秒
function makeDeck(autoplay) {
  const d = {
    pos: 6, vel: 0, target: 6, user: !autoplay, dragging: false, from: 6, lastTouch: -100, autoStart: 0, last: null, now: 0,
    lift: [], liftV: [], selected: 6, previous: 6, changedAt: -10, dir: 1, onSelect: null,
    W: 0, H: 0, cardW: 0, cardH: 0, pad: 0, R: 0, cx: 0, cy: 0, spacing: 46
  };
  for (let i = 0; i < N; i++) { d.lift[i] = bump(Math.abs(i - 6)); d.liftV[i] = 0; }
  d.resize = (W, H) => {
    Object.assign(d, { W, H });
    d.cardW = Math.round(Math.min(W, H * 0.62) * 0.32); d.cardH = Math.round(d.cardW * 1.25); d.pad = Math.round(d.cardW * 0.11);
    d.R = (d.cardW / 0.32) * 1.25; d.cx = W / 2; d.cy = H * 0.64 + d.R; d.spacing = d.R * STEP;
  };
  d.step = t => {
    d.now = t;
    if (d.last === null) { d.last = t; d.autoStart = t; return; }
    const dt = Math.min(0.05, Math.max(0, t - d.last)); d.last = t; if (dt <= 0) return;
    // 停手 2.4 秒、而且牌已经停稳，才回到自动播放；自动节奏沿着原来的时钟继续，不从头开始
    if (autoplay && d.user && !d.dragging && t - d.lastTouch > 2.4 && Math.abs(d.pos - d.target) < 0.004 && Math.abs(d.vel) < 0.02) d.user = false;
    if (!d.user) d.target = autoTarget(t - d.autoStart);
    if (!d.dragging) {
      const [K, C] = d.user ? FAN_USER : FAN_AUTO, h = dt / 4;
      for (let k = 0; k < 4; k++) { d.vel += (-K * (d.pos - d.target) - C * d.vel) * h; d.pos += d.vel * h; }
    }
    const calm = 1 - 0.28 * smoothstep(2, 12, Math.abs(d.vel)), h = dt / 3;   // 滑得快时抬牌压低一点，停下再弹起
    for (let i = 0; i < N; i++) {
      const tg = bump(Math.abs(i - d.pos)) * calm;
      if (Math.abs(tg - d.lift[i]) < 1e-5 && Math.abs(d.liftV[i]) < 1e-5) { d.lift[i] = tg; d.liftV[i] = 0; continue; }
      for (let k = 0; k < 3; k++) { d.liftV[i] += (-LIFT[0] * (d.lift[i] - tg) - LIFT[1] * d.liftV[i]) * h; d.lift[i] += d.liftV[i] * h; }
    }
    const s = clamp(Math.round(d.pos), 0, N - 1);
    if (s !== d.selected) {
      d.dir = s > d.selected ? 1 : -1; d.previous = d.selected; d.selected = s; d.changedAt = t;
      if (d.user && d.onSelect) d.onSelect();
    }
  };
  d.place = i => {
    const k = i - d.pos, e = k + PART * Math.tanh(2.5 * k), ang = e * STEP, r = d.R + d.cardH * 0.47 * d.lift[i];
    return { i, ang, x: d.cx + r * Math.sin(ang), y: d.cy - r * Math.cos(ang), s: 1 + 0.03 * Math.max(0, d.lift[i]) };
  };
  // 从外往里叠：每张压住外侧的邻居，中间那张在最上面
  d.placed = () => [...Array(N).keys()].map(d.place).filter(p => Math.abs(p.ang) <= 0.80)
    .sort((a, b) => Math.abs(b.i - d.pos) - Math.abs(a.i - d.pos));
  d.hit = (px, py) => {
    const list = d.placed();
    for (let n = list.length - 1; n >= 0; n--) {
      const p = list[n], dx = px - p.x, dy = py - p.y, c = Math.cos(-p.ang), s = Math.sin(-p.ang);
      if (Math.abs((dx * c - dy * s) / p.s) <= d.cardW / 2 && Math.abs((dx * s + dy * c) / p.s) <= d.cardH / 2) return p.i;
    }
    return -1;
  };
  d.down = () => { d.dragging = true; d.user = true; d.from = d.pos; d.lastTouch = d.now; };
  d.move = (tx, vx) => {
    d.lastTouch = d.now;
    const raw = d.from - tx / d.spacing;
    d.pos = raw < 0 ? -rubber(-raw) : raw > N - 1 ? N - 1 + rubber(raw - (N - 1)) : raw;
    d.vel = clamp(-vx / d.spacing, -40, 40);       // 拖动中也记下速度，拖得快时抬牌会压低
  };
  // 返回 'card'（点到了牌）、'empty'（点到空白）或 'drag'（拖动）
  d.up = (tx, ty, px, py, vx) => {
    d.dragging = false; d.lastTouch = d.now;
    if (Math.abs(tx) < 8 && Math.abs(ty) < 8) {    // 位移不到 8 算点按
      const i = d.hit(px, py);
      if (i >= 0 && i === Math.round(d.pos)) d.liftV[i] += 5.5;   // 点选中的牌：轻轻一跳
      else if (i >= 0) d.target = i;                              // 点别的牌：扇面转过去，把它翻到正中
      else d.target = clamp(Math.round(d.pos), 0, N - 1);
      d.vel = 0; return i >= 0 ? 'card' : 'empty';
    }
    d.vel = clamp(-vx / d.spacing, -40, 40);
    d.target = clamp(Math.round(d.pos - (vx * 0.25) / d.spacing * 0.75), 0, N - 1);   // 没有系统预测落点，按速度估算
    return 'drag';
  };
  return d;
}
// 背景 + 卡片 + 「已选」文字。只有数字滚动：往大翻从下往上，往小翻从上往下，0.26 秒三次缓出
function drawDeck(g, d, imgs, font) {
  const { W, H, cardW, cardH, pad } = d;
  const bg = g.createLinearGradient(0, 0, 0, H);
  bg.addColorStop(0, '#5a3ecf'); bg.addColorStop(0.5, '#4f33bf'); bg.addColorStop(1, '#4229a9');
  g.fillStyle = bg; g.fillRect(0, 0, W, H);
  const gr = W * 0.75, glow = g.createRadialGradient(W / 2, H * 0.56, 0, W / 2, H * 0.56, gr);
  glow.addColorStop(0, 'rgba(180,155,255,.22)'); glow.addColorStop(1, 'rgba(180,155,255,0)');
  g.fillStyle = glow; g.fillRect(0, 0, W, H);
  for (const p of d.placed()) {
    g.save(); g.translate(p.x, p.y); g.rotate(p.ang); g.scale(p.s, p.s);
    g.drawImage(imgs[p.i], -cardW / 2 - pad, -cardH / 2 - pad, cardW + pad * 2, cardH + pad * 2);
    g.restore();
  }
  g.font = font; g.textBaseline = 'middle'; g.textAlign = 'left'; g.fillStyle = '#fff';
  const pre = '已选：第 ', suf = ' 张', cur = String(d.selected + 1), old = String(d.previous + 1);
  const u = clamp((d.now - d.changedAt) / 0.26, 0, 1), e = 1 - Math.pow(1 - u, 3);
  const pw = g.measureText(pre).width, sw = g.measureText(suf).width, cw = g.measureText(cur).width, ow = g.measureText(old).width;
  const nw = u < 1 ? ow + (cw - ow) * e : cw, x0 = (W - pw - nw - sw) / 2, y = H * 0.135, nx = x0 + pw;
  g.fillText(pre, x0, y);
  if (u < 1) { g.globalAlpha = 1 - e; g.fillText(old, nx, y - d.dir * 9 * e); }
  g.globalAlpha = e; g.fillText(cur, nx, y + d.dir * 9 * (1 - e)); g.globalAlpha = 1;
  g.fillText(suf, nx + nw, y);
}

// —— 小程序接线 ——
Component({
  properties: { autoplay: { type: Boolean, value: true } },
  lifetimes: {
    ready() {
      const deck = this.deck = makeDeck(this.data.autoplay)
      deck.onSelect = () => wx.vibrateShort({ type: 'light' })
      this.createSelectorQuery().select('#fan').fields({ node: true, size: true }).exec(res => {
        const { node, width, height } = res[0]
        const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync()
        const dpr = Math.min(2, info.pixelRatio)
        node.width = width * dpr; node.height = height * dpr
        const ctx = node.getContext('2d'); ctx.scale(dpr, dpr)
        deck.resize(width, height)
        const imgs = []
        for (let i = 0; i < N; i++) {
          const c = wx.createOffscreenCanvas({ type: '2d', width: Math.ceil((deck.cardW + deck.pad * 2) * dpr), height: Math.ceil((deck.cardH + deck.pad * 2) * dpr) })
          paintCard(c, i * 7 + 3, deck.cardW, deck.cardH, deck.pad, dpr)
          imgs.push(c)
        }
        const loop = () => {
          if (this.dead) return
          deck.step(Date.now() / 1000)
          drawDeck(ctx, deck, imgs, '600 14px sans-serif')
          node.requestAnimationFrame(loop)
        }
        loop()
      })
    },
    detached() { this.dead = true }
  },
  methods: {
    speed() {
      const [t0, x0] = this.track[0], [t1, x1] = this.track[this.track.length - 1]
      return t1 > t0 ? (x1 - x0) / ((t1 - t0) / 1000) : 0
    },
    onStart(e) {
      const t = e.touches[0]
      this.sx = this.lx = t.x; this.sy = this.ly = t.y; this.track = [[e.timeStamp, t.x]]
      this.deck.down()
    },
    onMove(e) {
      if (!this.deck.dragging) return
      const t = e.touches[0]
      this.lx = t.x; this.ly = t.y
      this.track.push([e.timeStamp, t.x]); if (this.track.length > 5) this.track.shift()
      this.deck.move(t.x - this.sx, this.speed())
    },
    onEnd(e) {
      if (!this.deck.dragging) return
      const t = e.changedTouches[0]
      this.deck.up(t.x - this.sx, t.y - this.sy, t.x, t.y, this.speed())   // 点别的牌会把它翻到正中
    },
    // 系统中途取消触摸：按最后的位置收尾，不当成甩动
    onCancel() {
      if (!this.deck.dragging) return
      this.deck.up(this.lx - this.sx, this.ly - this.sy, this.lx, this.ly, 0)
    }
  }
})
