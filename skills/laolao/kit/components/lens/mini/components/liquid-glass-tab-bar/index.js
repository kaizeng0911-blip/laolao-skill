// 需要基础库 2.16.1 及以上（canvas type="webgl" + wx.createOffscreenCanvas 画贴图）
// 例子：剪辑 App 的玻璃底栏。整块画面是一个着色器：底栏、抬起的放大镜、右边的「+」都是会折射的真玻璃
//（边缘弯折、色散、放大），下面压着一页彩色内容。5.5 秒一轮：按住拖动放大镜划过标签 → 点标签 → 「+」变成工具抽屉 → 关上
// 弹簧、着色器、时序都照搬参考实现，文字换成中文
const LOOP = 5.5, DW = 393, DH = 852, PAGE_K = DW / 324, PAGE_H = 960 * PAGE_K;   // 内容页按 324 宽设计，铺满 393 宽的屏
const TAB_TITLES = ['首页', '收件箱', '通知', '应用'];
const TILE_NAMES = ['剪辑', '裁剪', '增强', '文字', '音频', '变速', '复制', '撤销', '分享', '保存', '删除'];
const clamp01 = v => Math.min(1, Math.max(0, v)), smooth = v => { const t = clamp01(v); return t * t * (3 - 2 * t); };
const hex = (h, a = 1) => `rgba(${(h >> 16) & 255},${(h >> 8) & 255},${h & 255},${a})`;

// —— 布局（设计尺寸 393 × 852，整块就是屏幕）——
function lensLayout() {
  const s = 1, W = DW, H = DH, m = 15, bh = 54, plusR = bh / 2, plusC = [W - m - bh / 2, H - m - bh / 2];
  const x0 = m, x1 = plusC[0] - plusR - 9, bar = { x: x0, y: H - m - bh, w: x1 - x0, h: bh };
  const tabPad = 5, tabW = (bar.w - 2 * tabPad) / 4, rowH = 56, panelTopPad = 14, panelH = panelTopPad + rowH * 3 + 2;
  const L = { s, W, H, bar, plusC, plusR, tabPad, tabW, rowH, panelTopPad, panelH };
  L.tabCenter = i => [bar.x + tabPad + tabW * (i + 0.5), bar.y + bar.h / 2];
  L.tabIndex = x => (x - bar.x - tabPad) / tabW - 0.5;
  L.panelFull = { x: bar.x, y: bar.y + bar.h - panelH, w: bar.w, h: panelH };
  L.tileCenter = i => { const col = i % 4, row = Math.floor(i / 4), padX = 7, colW = (bar.w - 2 * padX) / 4, p = L.panelFull; return [p.x + padX + colW * (col + 0.5), p.y + panelTopPad + rowH * row + 17]; };
  return L;
}

// —— 引擎：弹簧（刚度 k、阻尼 c，按 1/240 秒细分）+ 自动脚本 + 触摸 ——
function makeLens({ onHaptic } = {}) {
  const Sp = (x, k, c) => ({ x, v: 0, target: x, k, c });
  const E = { sel: Sp(0, 230, 22), lift: Sp(0, 340, 27), open: Sp(0, 150, 15), plusPress: Sp(0, 520, 30), titleT: Sp(1, 130, 23), tilePress: Array.from({ length: 11 }, () => Sp(0, 420, 30)),
    selected: 0, titleFrom: 0, titleTo: 0, isOpen: false, auto: true, cycle: 0, clock: 0, nextEvent: 0, autoDragging: false, last: null, touching: false, mode: null, lastUser: -1000 };
  const EVENTS = [[0.30, 1], [1.66, 2], [2.12, 3], [2.30, 4], [2.70, 5], [2.88, 4], [3.16, 6], [3.28, 7], [4.42, 6], [4.54, 8]];
  const buzz = k => onHaptic && onHaptic(k);
  const dragPos = p => p < 1.12 ? 3 * smooth((p - 0.46) / 0.58) : 3 - smooth((p - 1.16) / 0.36);
  E.select = i => { E.selected = i; E.sel.target = i; if (E.titleTo !== i) { E.titleFrom = E.titleTo; E.titleTo = i; E.titleT.x = 0; E.titleT.v = 0; E.titleT.target = 1; } };
  E.setOpen = o => { E.isOpen = o; E.open.target = o ? 1 : 0; E.open.c = o ? 14.5 : 19; };
  const fire = code => {
    if (code === 1) { E.autoDragging = true; E.lift.target = 1; E.sel.k = 420; E.sel.c = 30; }           // 手指按在「首页」→ 放大镜抬起
    else if (code === 2) { E.autoDragging = false; E.lift.target = 0; E.sel.k = 230; E.sel.c = 22; E.select(2); }   // 在「通知」松手
    else if (code === 3) { E.lift.target = 0.6; E.select(3); }
    else if (code === 4) E.lift.target = 0;
    else if (code === 5) { E.lift.target = 0.6; E.select(0); }
    else if (code === 6) E.plusPress.target = 1;
    else if (code === 7) { E.plusPress.target = 0; E.setOpen(true); }
    else if (code === 8) { E.plusPress.target = 0; E.setOpen(false); }
  };
  E.update = now => {
    if (E.last === null) { E.last = now; return; }
    let dt = now - E.last; E.last = now; if (dt <= 0) return; dt = Math.min(dt, 0.1); E.clock += dt;
    if (!E.auto && !E.touching && now - E.lastUser > 3.5) {   // 闲置 3.5 秒后接着演示
      E.auto = true; E.cycle = -0.9; E.nextEvent = 0; E.autoDragging = false; E.lift.target = 0; E.plusPress.target = 0; E.sel.k = 230; E.sel.c = 22; E.select(0); E.setOpen(false);
    }
    if (E.auto) {
      E.cycle += dt;
      if (E.cycle >= LOOP) { while (E.nextEvent < EVENTS.length) fire(EVENTS[E.nextEvent++][1]); E.cycle -= LOOP; E.nextEvent = 0; }
      while (E.nextEvent < EVENTS.length && EVENTS[E.nextEvent][0] <= E.cycle) fire(EVENTS[E.nextEvent++][1]);
      if (E.autoDragging) E.sel.target = dragPos(E.cycle);
    }
    const n = Math.max(1, Math.ceil(dt * 240)), h = dt / n, all = [E.sel, E.lift, E.open, E.plusPress, E.titleT, ...E.tilePress];
    for (let i = 0; i < n; i++) for (const s of all) { const a = -s.k * (s.x - s.target) - s.c * s.v; s.v += a * h; s.x += s.v * h; }
  };
  const stopAuto = () => { if (E.auto) { E.auto = false; E.autoDragging = false; E.lift.target = 0; E.plusPress.target = 0; E.sel.k = 230; E.sel.c = 22; E.sel.target = E.selected; } };
  E.down = (p, L) => {
    stopAuto(); E.touching = true;
    const dx = p[0] - L.plusC[0], dy = p[1] - L.plusC[1];
    if (dx * dx + dy * dy < (L.plusR + 10) ** 2) { E.mode = 'plus'; E.plusPress.target = 1; return; }
    if (E.isOpen) {
      const pf = L.panelFull;
      if (p[0] >= pf.x && p[0] <= pf.x + pf.w && p[1] >= pf.y && p[1] <= pf.y + pf.h) {
        let best = -1, bd = 30;
        for (let i = 0; i < 11; i++) { const c = L.tileCenter(i), d = Math.hypot(p[0] - c[0], p[1] - (c[1] + 6)); if (d < bd) { bd = d; best = i; } }
        if (best >= 0) { E.mode = best; E.tilePress[best].target = 1; } else E.mode = null;
      } else E.mode = 'outside';
      return;
    }
    const b = L.bar;
    if (p[0] > b.x - 8 && p[0] < b.x + b.w + 8 && p[1] > b.y - 12 && p[1] < b.y + b.h + 12) {
      E.mode = 'bar'; E.lift.target = 1; E.sel.k = 420; E.sel.c = 30; E.sel.target = Math.min(3, Math.max(0, L.tabIndex(p[0]))); buzz('lift');
    } else E.mode = null;
  };
  E.move = (p, L) => { if (E.mode === 'bar') E.sel.target = Math.min(3.12, Math.max(-0.12, L.tabIndex(p[0]))); };
  E.up = now => {
    E.touching = false; E.lastUser = now;
    if (E.mode === 'bar') { E.lift.target = 0; E.sel.k = 230; E.sel.c = 22; const i = Math.min(3, Math.max(0, Math.round(E.sel.target))); if (i !== E.selected) buzz('select'); E.select(i); }
    else if (E.mode === 'plus') { E.plusPress.target = 0; E.setOpen(!E.isOpen); buzz('plus'); }
    else if (typeof E.mode === 'number') { E.tilePress[E.mode].target = 0; E.setOpen(false); buzz('tile'); }
    else if (E.mode === 'outside') E.setOpen(false);
    E.mode = null;
  };
  return E;
}

// —— 贴图：用 2d 画布画好，再传给 WebGL（mk(w, h) 返回一块 2d 画布）——
const VIVID = [[0xFF8A3D, 0xFF2D78], [0x12C2A9, 0x1E5BFF], [0xFFD23D, 0xFF6A1A], [0x7B3DFF, 0x19B5FF], [0xFF4D6D, 0xA5179E], [0x3DDC84, 0x0A7F6B], [0x1B2A8A, 0x19B5FF], [0xFFB347, 0xFF4E62]];
const FONT = '"PingFang SC","Noto Sans SC",system-ui,sans-serif';
function tx(c, s, x, y, size, weight, color, align = 'left') { c.font = `${weight} ${size}px ${FONT}`; c.fillStyle = color; c.textAlign = align; c.textBaseline = 'top'; c.fillText(s, x, y); }
function rrp(c, x, y, w, h, r) { c.beginPath(); c.moveTo(x + r, y); c.arcTo(x + w, y, x + w, y + h, r); c.arcTo(x + w, y + h, x, y + h, r); c.arcTo(x, y + h, x, y, r); c.arcTo(x, y, x + w, y, r); c.closePath(); }
function grad(c, x, y, w, h, cols, vertical = false) { const g = c.createLinearGradient(x, y, vertical ? x : x + w, y + h); cols.forEach((v, i) => g.addColorStop(cols.length > 1 ? i / (cols.length - 1) : 0, hex(v))); c.fillStyle = g; c.fillRect(x, y, w, h); }
function artCard(c, x, y, w, h, rad, cols, motif, title, sub) {
  c.save(); rrp(c, x, y, w, h, rad); c.clip(); grad(c, x, y, w, h, cols); c.translate(x, y);
  if (motif === 0) {   // 太阳 + 山丘
    c.fillStyle = hex(0xFFF3B0, 0.95); c.beginPath(); c.arc(w * 0.60 + h * 0.22, h * 0.14 + h * 0.22, h * 0.22, 0, 7); c.fill();
    [0x7A1FA2, 0x4A148C, 0x2A0845].forEach((hc, k) => { c.beginPath(); c.moveTo(0, h); for (let xx = 0; xx <= w + 4; xx += 4) c.lineTo(xx, h * (0.56 + 0.13 * k) + Math.sin(xx * 0.034 + k * 1.9) * h * 0.075); c.lineTo(w, h); c.closePath(); c.fillStyle = hex(hc, 0.55 + 0.15 * k); c.fill(); });
  } else if (motif === 1) { c.strokeStyle = hex(0xFFFFFF, 0.62); c.lineWidth = h * 0.04; for (let k = 1; k <= 7; k++) { c.beginPath(); c.arc(w * 0.70, h * 0.34, k * h * 0.115, 0, 7); c.stroke(); } }
  else if (motif === 2) { c.save(); c.rotate(-0.62); c.fillStyle = hex(0xFFFFFF, 0.30); for (let xx = -w * 1.5; xx < w * 2; xx += 23) c.fillRect(xx, -w, 10, w * 3 + h); c.restore(); }
  else if (motif === 3) { c.fillStyle = hex(0xFFFFFF, 0.85); let row = 0; for (let gy = 12; gy < h * 0.62; gy += 14, row++) for (let gx = 12 + (row % 2 ? 8 : 0); gx < w - 6; gx += 16) { c.beginPath(); c.arc(gx, gy, 2.4, 0, 7); c.fill(); } c.fillStyle = hex(0xFFE680); c.beginPath(); c.arc(w * 0.74 + h * 0.2, h * 0.16 + h * 0.2, h * 0.2, 0, 7); c.fill(); }
  else if (motif === 4) { [[0xE8FF6A, 0.95, 0.06, 0.06, 0.52], [0xFFFFFF, 0.55, 0.56, 0.10, 0.36], [0x053B2C, 0.60, 0.36, 0.44, 0.62]].forEach(([hc, a, fx, fy, fr]) => { c.fillStyle = hex(hc, a); c.beginPath(); c.arc(w * fx + h * fr / 2, h * fy + h * fr / 2, h * fr / 2, 0, 7); c.fill(); }); }
  else { c.strokeStyle = hex(0xFFFFFF, 0.68); c.lineWidth = 3.6; for (let k = 0; k < 6; k++) { c.beginPath(); for (let xx = -4; xx <= w + 4; xx += 3) { const yy = h * (0.14 + 0.115 * k) + Math.sin(xx * 0.085 + k * 1.1) * 6.5; xx === -4 ? c.moveTo(xx, yy) : c.lineTo(xx, yy); } c.stroke(); } }
  if (title) { if (sub) { tx(c, title, 13, h - 43, 15.5, 700, '#fff'); tx(c, sub, 13, h - 23, 11, 500, hex(0xFFFFFF, 0.88)); } else tx(c, title, 13, h - 30, 15, 700, '#fff'); }
  c.restore();
}
// 一页内容（逻辑尺寸 324 × 960）
function drawPage(c, page) {
  const W = 324, ink = hex(0x111114), gray = hex(0x6B6B76);
  c.fillStyle = hex(0xF2F2F5); c.fillRect(0, 0, W, 960);
  if (page === 0) {
    tx(c, '早上好', 18, 212, 23, 700, ink); tx(c, '今天给你挑的', 18, 242, 13, 500, gray);
    artCard(c, 16, 270, 292, 166, 26, [0xFFB03D, 0xFF3D77, 0x7B3DFF], 0, '海边的早晨', '12 张照片  ·  今天更新');
    artCard(c, 16, 448, 140, 128, 24, VIVID[1], 1, '潮汐池'); artCard(c, 168, 448, 140, 128, 24, VIVID[2], 2, '柠檬实验室');
    artCard(c, 16, 588, 292, 120, 26, VIVID[6], 3, '夜骑', '环线 8.4 公里  ·  42 分钟');
    artCard(c, 16, 720, 140, 150, 24, VIVID[4], 5, '花开'); artCard(c, 168, 720, 140, 150, 24, VIVID[5], 4, '蕨类小径'); artCard(c, 16, 882, 292, 120, 26, VIVID[7], 2);
  } else if (page === 1) {
    tx(c, '收件箱', 18, 212, 23, 700, ink); tx(c, '6 个未读对话', 18, 242, 13, 500, gray);
    const names = ['林米拉', '工作室笔记', '朴西奥', '周末小队', '昆艾达', '印刷店', '伊藤六月', '登山俱乐部', '诺尔'];
    const lines = ['发给你新的配色了', '第三版草稿可以看了', '周五的午饭还约吗？', '徒步的打包清单', '很喜欢上一组照片', '你的订单已发货', '落地了给我打电话', '六点日出集合', '谢谢你的反馈'];
    for (let i = 0, y = 272; i < 9; i++, y += 82) {
      const cols = VIVID[(i * 3 + 1) % VIVID.length];
      c.save(); rrp(c, 16, y, 292, 72, 22); c.clip(); c.fillStyle = '#fff'; c.fillRect(16, y, 292, 72); c.fillStyle = hex(cols[0], 0.20); c.fillRect(16, y, 292, 72);
      grad(c, 308 - 76, y, 76, 72, cols); c.fillStyle = hex(0xFFFFFF, 0.35); c.beginPath(); c.arc(308 - 58 + 20, y + 16 + 20, 20, 0, 7); c.fill(); c.restore();
      c.save(); c.beginPath(); c.arc(28 + 22, y + 14 + 22, 22, 0, 7); c.clip(); grad(c, 28, y + 14, 44, 44, cols); c.restore();
      tx(c, names[i].slice(0, 1), 50, y + 24, 19, 700, '#fff', 'center');
      tx(c, names[i], 84, y + 16, 15, 600, ink); tx(c, lines[i], 84, y + 38, 12, 400, gray);
    }
  } else if (page === 2) {
    tx(c, '最近', 18, 212, 23, 700, ink); tx(c, '昨天以来的全部动态', 18, 242, 13, 500, gray);
    const syms = ['♥', '★', '⚡︎', '❦', '✹', '☾', '●', '✦'];
    const ts = ['你的帖子收到新的赞', '本周精选来了', '充电完成', '浇花提醒', '连续 14 天', '准备睡觉的时间到了', '喝水目标达成', '三条新建议'];
    const ss = ['2 分钟前', '18 分钟前', '1 小时前', '2 小时前', '今天 9:20', '今天 8:05', '昨天', '昨天'];
    for (let i = 0, y = 272; i < 8; i++, y += 88) {
      const cols = VIVID[(i * 5 + 3) % VIVID.length];
      c.save(); rrp(c, 16, y, 292, 78, 24); c.clip(); grad(c, 16, y, 292, 78, cols);
      c.fillStyle = hex(0xFFFFFF, 0.16); c.beginPath(); c.arc(308 - 96 + 65, y - 34 + 65, 65, 0, 7); c.fill();
      c.fillStyle = hex(0xFFFFFF, 0.28); c.beginPath(); c.arc(28 + 24, y + 15 + 24, 24, 0, 7); c.fill(); c.restore();
      tx(c, syms[i], 52, y + 28, 20, 700, '#fff', 'center');
      tx(c, ts[i], 88, y + 18, 15, 700, '#fff'); tx(c, ss[i], 88, y + 41, 12, 500, hex(0xFFFFFF, 0.88));
    }
  } else {
    tx(c, '应用库', 18, 212, 23, 700, ink); tx(c, '18 个工具，按常用排序', 18, 242, 13, 500, gray);
    const names = ['相机', '地图', '音乐', '图书', '画板', '游戏', '天气', '骑行', '咖啡', '浏览', '笔记', '照片', '时钟', '礼物', '旅行', '花园', '收藏', '能量'];
    for (let i = 0; i < 18; i++) {
      const col = i % 3, row = Math.floor(i / 3), x = 16 + col * 102, y = 272 + row * 120;
      c.save(); rrp(c, x, y, 88, 88, 24); c.clip(); grad(c, x, y, 88, 88, VIVID[(i * 3 + Math.floor(i / 3)) % VIVID.length]);
      c.fillStyle = hex(0xFFFFFF, 0.18); c.beginPath(); c.ellipse(x + 35, y, 55, 40, 0, 0, 7); c.fill(); c.restore();
      tx(c, names[i].slice(0, 1), x + 44, y + 28, 30, 700, '#fff', 'center'); tx(c, names[i], x + 44, y + 94, 12, 600, ink, 'center');
    }
  }
}
// 简单的线条图标（黑色，着色器只取透明度）
function glyph(c, name, x, y, size) {
  c.save(); c.translate(x, y); const k = size / 20; c.scale(k, k); c.strokeStyle = '#000'; c.fillStyle = '#000'; c.lineWidth = 1.9; c.lineCap = 'round'; c.lineJoin = 'round';
  const P = (pts, close) => { c.beginPath(); c.moveTo(pts[0][0], pts[0][1]); for (const q of pts.slice(1)) c.lineTo(q[0], q[1]); if (close) c.closePath(); c.stroke(); };
  if (name === 'house') { P([[-8, -1], [0, -8], [8, -1]]); P([[-6, -3], [-6, 7], [6, 7], [6, -3]]); }
  else if (name === 'tray') { rrp(c, -8, -6, 16, 13, 3); c.stroke(); P([[-8, 1], [-3, 1], [-2, 3.5], [2, 3.5], [3, 1], [8, 1]]); }
  else if (name === 'bell') { c.beginPath(); c.moveTo(-6.5, 4); c.quadraticCurveTo(-5, 2, -5.5, -2); c.quadraticCurveTo(-5, -7.5, 0, -7.5); c.quadraticCurveTo(5, -7.5, 5.5, -2); c.quadraticCurveTo(5, 2, 6.5, 4); c.closePath(); c.stroke(); P([[-2, 7], [2, 7]]); }
  else if (name === 'stack') { P([[0, -8], [8, -4], [0, 0], [-8, -4]], true); P([[-8, 0], [0, 4], [8, 0]]); P([[-8, 4], [0, 8], [8, 4]]); }
  else if (name === 'plus') { c.lineWidth = 2.3; P([[-7, 0], [7, 0]]); P([[0, -7], [0, 7]]); }
  else if (name === 'scissors') { c.beginPath(); c.arc(-4, 5, 2.6, 0, 7); c.stroke(); c.beginPath(); c.arc(4, 5, 2.6, 0, 7); c.stroke(); P([[-2.5, 3], [5, -7]]); P([[2.5, 3], [-5, -7]]); }
  else if (name === 'crop') { P([[-5, -8], [-5, 5], [8, 5]]); P([[-8, -5], [5, -5], [5, 8]]); }
  else if (name === 'wand') { P([[-7, 7], [4, -4]]); P([[5, -8], [5, -5]]); P([[8, -5], [5, -5]]); P([[7.5, -7.5], [6, -6]]); }
  else if (name === 'text') { P([[-6, -6], [6, -6]]); P([[0, -6], [0, 7]]); }
  else if (name === 'music') { P([[-3, 5], [-3, -6], [6, -8], [6, 3]]); c.beginPath(); c.arc(-5, 5, 2.2, 0, 7); c.fill(); c.beginPath(); c.arc(4, 3, 2.2, 0, 7); c.fill(); }
  else if (name === 'hare') { c.beginPath(); c.ellipse(1, 3, 6, 4, 0, 0, 7); c.stroke(); P([[-2, -1], [-4, -8]]); P([[1, -1], [1, -8]]); }
  else if (name === 'dup') { rrp(c, -7, -4, 10, 10, 2); c.stroke(); rrp(c, -3, -8, 10, 10, 2); c.stroke(); }
  else if (name === 'undo') { c.beginPath(); c.arc(1, 1, 6, -Math.PI * 0.9, Math.PI * 0.6); c.stroke(); P([[-8, -5], [-5, 0], [0, -3]]); }
  else if (name === 'share') { P([[0, 3], [0, -8]]); P([[-3.5, -4.5], [0, -8], [3.5, -4.5]]); P([[-4, -1], [-7, -1], [-7, 8], [7, 8], [7, -1], [4, -1]]); }
  else if (name === 'bookmark') { P([[-5, -8], [5, -8], [5, 8], [0, 4], [-5, 8]], true); }
  else { P([[-7, -5], [7, -5]]); P([[-2, -8], [2, -8]]); P([[-5, -5], [-4, 8], [4, 8], [5, -5]]); }
  c.restore();
}
const TAB_ICONS = ['house', 'tray', 'bell', 'stack'];
const TILE_ICONS = ['scissors', 'crop', 'wand', 'text', 'music', 'hare', 'dup', 'undo', 'share', 'bookmark', 'trash'];
// 一张 2 的幂尺寸的贴图：在 pw × ph 像素里画逻辑尺寸 w × h 的内容
function buildTexture(mk, w, h, pw, ph, draw) {
  const cv = mk(pw, ph), c = cv.getContext('2d');
  c.clearRect(0, 0, pw, ph); c.save(); c.scale(pw / w, ph / h); draw(c); c.restore();
  const img = c.getImageData(0, 0, pw, ph), d = img.data;
  for (let i = 0; i < d.length; i += 4) { const a = d[i + 3] / 255; d[i] *= a; d[i + 1] *= a; d[i + 2] *= a; }   // 预乘透明度
  return { w: pw, h: ph, data: new Uint8Array(d.buffer.slice(0)) };
}
// q：内容页清晰图每点几个像素（网页 1.5，小程序 1）；另外各配一张 256 × 512 的小图生成 mipmap，专门给玻璃里的模糊取样
function buildTextures(mk, L, q = 1.5) {
  const pages = [0, 1, 2, 3].map(i => ({
    sharp: buildTexture(mk, 324, 960, Math.round(DW * q), Math.round(PAGE_H * q), c => drawPage(c, i)),
    blur: buildTexture(mk, 324, 960, 256, 512, c => drawPage(c, i)) }));
  const tab = buildTexture(mk, L.bar.w, L.bar.h, 512, 128, c => TAB_ICONS.forEach((n, i) => { const p = L.tabCenter(i); glyph(c, n, p[0] - L.bar.x, p[1] - L.bar.y, 22); }));
  const pf = L.panelFull;
  const tile = buildTexture(mk, pf.w, pf.h, 512, 256, c => {
    for (let i = 0; i < 11; i++) {
      const c0 = L.tileCenter(i), cx = c0[0] - pf.x, cy = c0[1] - pf.y;
      rrp(c, cx - 20, cy - 17, 40, 34, 11.5); c.fillStyle = hex(0xFFFFFF, 0.40); c.fill();
      c.save(); c.clip(); const g = c.createLinearGradient(0, cy - 17, 0, cy); g.addColorStop(0, hex(0xFFFFFF, 0.55)); g.addColorStop(1, hex(0xFFFFFF, 0)); c.fillStyle = g; c.fillRect(cx - 20, cy - 17, 40, 17); c.restore();
      rrp(c, cx - 19.6, cy - 16.6, 39.2, 33.2, 11.1); c.strokeStyle = hex(0xFFFFFF, 0.85); c.lineWidth = 0.8; c.stroke();
      c.save(); c.globalAlpha = 0.9; glyph(c, TILE_ICONS[i], cx, cy, 17); c.restore();
      tx(c, TILE_NAMES[i], cx, cy + 20, 7.6, 600, hex(0x16161C, 0.92), 'center');
    }
  });
  const plus = buildTexture(mk, 30, 30, 64, 64, c => glyph(c, 'plus', 15, 15, 22));
  const title = buildTexture(mk, 220, 120, 256, 128, c => TAB_TITLES.forEach((t, i) => { c.font = `600 16px ${FONT}`; c.fillStyle = '#000'; c.textAlign = 'center'; c.textBaseline = 'middle'; c.fillText(t, 110, i * 30 + 15); }));
  return { pages, tab, tile, plus, title };
}

// —— 着色器（WebGL 1 版，照搬参考实现的 Metal 着色器；只渲染屏幕，去掉了手机外壳）——
const LENS_VS = 'attribute vec2 a; void main() { gl_Position = vec4(a, 0.0, 1.0); }';
const LENS_FS = `
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
uniform vec4 uView, uScreen, uPanel, uPanelP, uBar, uPlus, uLens, uLensP, uFeed, uTitle, uPfull, uTileG, uMisc, uTp0, uTp1, uTp2;
uniform sampler2D tFa, tFb, tFaB, tFbB, tTab, tTile, tPlus, tTitle;
float sdRR(vec2 p, vec2 c, vec2 hs, float r) { r = min(r, min(hs.x, hs.y)); vec2 q = abs(p - c) - hs + r; return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r; }
float aa(float d, float px) { return clamp(0.5 - d * px, 0.0, 1.0); }
vec3 feedAt(vec2 p, float lod) {
  vec2 smin = uScreen.xy - uScreen.zw; vec2 sz = vec2(uScreen.z * 2.0, uFeed.w);
  float x = (p.x - smin.x) / sz.x;
  vec2 ub = vec2(x, (p.y - smin.y + uFeed.y) / sz.y), ua = vec2(x, (p.y - smin.y + uFeed.x) / sz.y);
  // lod 0 用清晰图；要模糊时用小图的 mipmap（小图每点约 0.65 像素，所以少偏 1.6 级）
  vec3 c = lod < 0.5 ? texture2D(tFb, ub).rgb : texture2D(tFbB, ub, max(0.0, lod - 1.6)).rgb;
  if (uFeed.z < 0.999) { vec3 c0 = lod < 0.5 ? texture2D(tFa, ua).rgb : texture2D(tFaB, ua, max(0.0, lod - 1.6)).rgb; c = mix(c0, c, uFeed.z); }
  return c;
}
vec3 feedBlur(vec2 p, float r) {
  float lod = log2(max(1.0, r * uView.z * 0.9)); float k = r * 0.8;
  vec3 c = feedAt(p, lod) * 0.28;
  c += feedAt(p + vec2(k, k * 0.45), lod) * 0.18; c += feedAt(p + vec2(-k * 0.45, k), lod) * 0.18;
  c += feedAt(p + vec2(-k, -k * 0.45), lod) * 0.18; c += feedAt(p + vec2(k * 0.45, -k), lod) * 0.18;
  return c;
}
float sdGlass(vec2 p) { return min(sdRR(p, uPanel.xy, uPanel.zw, uPanelP.x), length(p - uPlus.xy) - uPlus.z); }
float tilePress(int idx) {
  if (idx == 0) return uTp0.x; if (idx == 1) return uTp0.y; if (idx == 2) return uTp0.z; if (idx == 3) return uTp0.w;
  if (idx == 4) return uTp1.x; if (idx == 5) return uTp1.y; if (idx == 6) return uTp1.z; if (idx == 7) return uTp1.w;
  if (idx == 8) return uTp2.x; if (idx == 9) return uTp2.y; return uTp2.z;
}
// 内容 + 会折射的玻璃板（底栏 / 抽屉 / 加号）+ 印在玻璃上的图标
vec3 layer1(vec2 p, bool chroma) {
  float s = uView.w, px = uView.z;
  float d = sdGlass(p);
  vec3 outc = vec3(0.0);
  if (d > -1.0) {
    outc = feedAt(p, 0.0);
    float ds = sdGlass(p - vec2(0.0, 8.0 * s)); float sh = 1.0 - smoothstep(-8.0 * s, 24.0 * s, ds);
    outc *= 1.0 - (0.26 + 0.08 * uPanelP.z) * sh * sh;
    outc *= 1.0 - 0.12 * (1.0 - smoothstep(0.0, 2.5 * s, d));
  }
  if (d >= 1.0) return outc;
  vec2 e = vec2(0.75, 0.0);
  vec2 n = vec2(sdGlass(p + e.xy) - sdGlass(p - e.xy), sdGlass(p + e.yx) - sdGlass(p - e.yx));
  float nl = length(n); n = nl > 1e-4 ? n / nl : vec2(0.0, -1.0);
  float oc = uPanelP.z, bev = 17.0 * s, x = 1.0 - clamp(-d / bev, 0.0, 1.0), f = x * x, K = 17.0 * s, r = (1.5 + 2.6 * oc) * s;
  vec3 g;
  if (chroma) { g.r = feedBlur(p - n * f * K * 0.82, r).r; g.g = feedBlur(p - n * f * K, r).g; g.b = feedBlur(p - n * f * K * 1.18, r).b; }
  else g = feedBlur(p - n * f * K, r);
  g = mix(g, vec3(1.0), 0.10 + 0.20 * oc);
  g += 0.16 * x * x * clamp(-n.y, 0.0, 1.0);
  g *= 1.0 - 0.14 * x * x * x * clamp(n.y, 0.0, 1.0);
  float rim = smoothstep(-1.7 * s, -0.3 * s, d), spec = pow(abs(dot(n, normalize(vec2(-0.55, -0.83)))), 2.5);
  g += rim * (0.20 + 0.75 * spec);
  float rim2 = smoothstep(-4.5 * s, -1.2 * s, d) * (1.0 - rim); g += rim2 * 0.10 * spec;
  g = clamp(g, 0.0, 1.0);
  float tabA = uPanelP.w; vec3 ink = vec3(0.067, 0.067, 0.078);
  float rest = uLensP.z * tabA;
  if (rest > 0.01) {
    float dp = sdRR(p, uLens.xy, uLens.zw, 999.0); float a = aa(dp, px) * rest;
    g = mix(g, vec3(0.07, 0.08, 0.11), 0.05 * a); g = mix(g, vec3(1.0), 0.34 * a); g += smoothstep(-1.3 * s, -0.2 * s, dp) * a * 0.25; g = min(g, vec3(1.0));
  }
  if (tabA > 0.01) {
    float tabW = (uBar.z - 2.0 * uMisc.w) / 4.0;
    float i = clamp(floor((p.x - uBar.x - uMisc.w) / tabW), 0.0, 3.0);
    vec2 ci = vec2(uBar.x + uMisc.w + tabW * (i + 0.5), uBar.y + uBar.w * 0.5);
    float near = clamp(1.0 - abs(uLensP.w - i), 0.0, 1.0); float k = uMisc.x * (1.0 + 0.06 * near);
    vec2 q = ci + (p - ci) / k; vec2 uv = (q - uBar.xy) / uBar.zw;
    if (abs(q.x - ci.x) < tabW * 0.5 && uv.y > 0.0 && uv.y < 1.0) {
      float lod = log2(max(1.0, uMisc.y * px * 0.6));
      float a = texture2D(tTab, uv, lod).a * tabA * (0.82 + 0.18 * near); g = mix(g, ink, a);
    }
  }
  float o = uPanelP.y;
  if (o > 0.02) {
    float dpn = sdRR(p, uPanel.xy, uPanel.zw, uPanelP.x); vec2 lp = p - uPfull.xy;
    float colf = floor((lp.x - uTileG.x) / uTileG.y), rowf = floor((lp.y - uTileG.z + 3.0 * s) / uTileG.w);
    if (dpn < 0.0 && colf >= 0.0 && colf <= 3.0 && rowf >= 0.0 && rowf <= 2.0) {
      int idx = int(rowf) * 4 + int(colf);
      if (idx < 11) {
        float dl = ((2.0 - rowf) * 0.5 + (3.0 - colf) * 0.25) / 1.75; float local = clamp((o - dl * 0.34) / 0.66, 0.0, 1.25);
        float press = tilePress(idx); float l1 = min(local, 1.0); float sc = (0.5 + 0.5 * local) * (1.0 - 0.1 * press);
        vec2 c0 = uPfull.xy + vec2(uTileG.x + uTileG.y * (colf + 0.5), uTileG.z + uTileG.w * rowf + 17.0 * s);
        vec2 q = c0 + (p - c0 - vec2(0.0, (1.0 - l1) * 14.0 * s)) / sc;
        vec2 cmin = uPfull.xy + vec2(uTileG.x + uTileG.y * colf, uTileG.z + uTileG.w * rowf - 3.0 * s);
        if (q.x > cmin.x && q.x < cmin.x + uTileG.y && q.y > cmin.y && q.y < cmin.y + uTileG.w) {
          float lod = log2(max(1.0, (1.0 - l1) * 7.0 * s * px * 0.6));
          vec4 t = texture2D(tTile, (q - uPfull.xy) / uPfull.zw, lod); float a = min(1.0, local * 1.2);
          g = g * (1.0 - t.a * a) + t.rgb * a;
        }
      }
    }
  }
  vec2 lp2 = p - uPlus.xy; float pp = uMisc.z;
  if (length(lp2) < uPlus.z) g = mix(g, vec3(0.07, 0.08, 0.11), 0.08 * pp);
  float cr = cos(uPlus.w), sr = sin(uPlus.w);
  vec2 q2 = vec2(lp2.x * cr + lp2.y * sr, -lp2.x * sr + lp2.y * cr) / (1.0 - 0.1 * pp); float hb = 15.0 * s;
  if (abs(q2.x) < hb && abs(q2.y) < hb) { float a = texture2D(tPlus, q2 / (2.0 * hb) + 0.5).a; g = mix(g, ink, a); }
  return mix(outc, g, aa(d, px));
}
float titleA(vec2 p, float row, float dy, float blurPt) {
  float s = uView.w; vec2 l = vec2(p.x - uScreen.x, p.y - (uTitle.w + dy)); vec2 hsz = vec2(110.0 * s, 15.0 * s);
  if (abs(l.x) >= hsz.x || abs(l.y) >= hsz.y) return 0.0;
  vec2 uv = vec2(l.x / (2.0 * hsz.x) + 0.5, (row + l.y / (2.0 * hsz.y) + 0.5) / 4.0);
  return texture2D(tTitle, uv, log2(max(1.0, blurPt * uView.z * 0.6))).a;
}
void main() {
  float px = uView.z, s = uView.w;
  vec2 p = vec2(gl_FragCoord.x, uView.y * px - gl_FragCoord.y) / px;
  vec3 sc = layer1(p, true);
  // 抬起的放大镜
  float la = min(uLensP.x, 1.0);
  if (la > 0.01) {
    float dl = sdRR(p, uLens.xy, uLens.zw, 999.0), dls = sdRR(p - vec2(0.0, 7.0 * s), uLens.xy, uLens.zw, 999.0);
    float sh = 1.0 - smoothstep(-9.0 * s, 17.0 * s, dls); vec3 base = sc * (1.0 - 0.30 * la * sh * sh);
    if (dl < 1.0) {
      vec2 e = vec2(0.75, 0.0);
      vec2 n = vec2(sdRR(p + e.xy, uLens.xy, uLens.zw, 999.0) - sdRR(p - e.xy, uLens.xy, uLens.zw, 999.0), sdRR(p + e.yx, uLens.xy, uLens.zw, 999.0) - sdRR(p - e.yx, uLens.xy, uLens.zw, 999.0));
      float nl = length(n); n = nl > 1e-4 ? n / nl : vec2(0.0, -1.0);
      float bev = uLens.w * 0.80, x = 1.0 - clamp(-dl / bev, 0.0, 1.0), f = x * x * x, K = uLens.w * 0.80 * la;
      vec2 q0 = uLens.xy + (p - uLens.xy) / uLensP.y;
      vec3 g; g.r = layer1(q0 - n * f * K * 0.76, false).r; g.g = layer1(q0 - n * f * K, false).g; g.b = layer1(q0 - n * f * K * 1.24, false).b;
      g = mix(g, vec3(1.0), 0.04); g += 0.20 * x * x * clamp(-n.y, 0.0, 1.0); g *= 1.0 - 0.20 * x * x * x * clamp(n.y, 0.0, 1.0);
      float rim = smoothstep(-1.9 * s, -0.35 * s, dl), spec = pow(abs(dot(n, normalize(vec2(-0.55, -0.83)))), 2.0);
      g += rim * (0.26 + 0.74 * spec); float rim2 = smoothstep(-6.0 * s, -1.6 * s, dl) * (1.0 - rim); g += rim2 * 0.16 * spec;
      g = clamp(g, 0.0, 1.0);
      sc = mix(base, mix(sc, g, la), aa(dl, px));
    } else sc = base;
  }
  // 顶部导航渐隐 + 标题
  float nav = 1.0 - smoothstep(116.0 * s, 150.0 * s, p.y); sc = mix(sc, vec3(0.949, 0.949, 0.961), nav);
  float T = clamp(uTitle.z, 0.0, 1.0); float ta = 0.0;
  if (T < 0.995) ta = titleA(p, uTitle.x, -7.0 * T * s, 5.0 * T * s) * (1.0 - smoothstep(0.0, 1.0, T * 1.6));
  float tb = titleA(p, uTitle.y, 7.0 * (1.0 - T) * s, 5.0 * (1.0 - T) * s) * smoothstep(0.0, 1.0, T * 1.3 - 0.15);
  sc = mix(sc, vec3(0.067, 0.067, 0.078), clamp(ta + tb, 0.0, 1.0));
  gl_FragColor = vec4(sc, 1.0);
}`;

// 编译着色器、上传贴图，返回 draw(像素宽, 像素高, 每点像素数, 引擎)
function makeLensGL(gl, T, L) {
  const sh = (type, src) => { const s = gl.createShader(type); gl.shaderSource(s, src); gl.compileShader(s); if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(s)); return s; };
  const prog = gl.createProgram(); gl.attachShader(prog, sh(gl.VERTEX_SHADER, LENS_VS)); gl.attachShader(prog, sh(gl.FRAGMENT_SHADER, LENS_FS)); gl.linkProgram(prog); gl.useProgram(prog);
  gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer()); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW);
  const loc = gl.getAttribLocation(prog, 'a'); gl.enableVertexAttribArray(loc); gl.vertexAttribPointer(loc, 2, gl.FLOAT, false, 0, 0);
  const mkTex = (t, mip = true) => { const tx = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, tx); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, t.w, t.h, 0, gl.RGBA, gl.UNSIGNED_BYTE, t.data);
    if (mip) gl.generateMipmap(gl.TEXTURE_2D);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, mip ? gl.LINEAR_MIPMAP_LINEAR : gl.LINEAR); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE); return tx; };
  const pages = T.pages.map(pg => ({ sharp: mkTex(pg.sharp, false), blur: mkTex(pg.blur) })), tab = mkTex(T.tab), tile = mkTex(T.tile), plus = mkTex(T.plus), title = mkTex(T.title);
  const U = n => gl.getUniformLocation(prog, n);
  const names = ['uView', 'uScreen', 'uPanel', 'uPanelP', 'uBar', 'uPlus', 'uLens', 'uLensP', 'uFeed', 'uTitle', 'uPfull', 'uTileG', 'uMisc', 'uTp0', 'uTp1', 'uTp2'], ul = names.map(U);
  ['tFa', 'tFb', 'tFaB', 'tFbB', 'tTab', 'tTile', 'tPlus', 'tTitle'].forEach((n, i) => gl.uniform1i(U(n), i));
  const bind = (unit, t) => { gl.activeTexture(gl.TEXTURE0 + unit); gl.bindTexture(gl.TEXTURE_2D, t); };
  bind(4, tab); bind(5, tile); bind(6, plus); bind(7, title);
  return (pw, ph, px, e) => {
    const s = L.s, o = e.open.x, oc = clamp01(o), lift = Math.max(0, Math.min(1.15, e.lift.x)), bh = L.bar.h;
    // 玻璃板：底栏 ↔ 抽屉
    const hgt = Math.max(bh * 0.86, bh + (L.panelH - bh) * o), squash = Math.min(0, o) * 10 * s, grow = lift * 1.6 * s, wob = Math.max(-1.5, Math.min(1.5, e.open.v / 9)) * 2.2 * s;
    const dx1 = -grow + squash, dy1 = -grow * 0.6;   // CGRect.insetBy 两次：先按抬起量放大，再按弹簧速度左右晃
    const px0 = L.bar.x + dx1 - wob, pw0 = L.bar.w - 2 * dx1 + 2 * wob, py0 = L.bar.y + bh - hgt + dy1, ph0 = hgt - 2 * dy1;
    const rad = Math.min(ph0 / 2, bh / 2 + (31 * s - bh / 2) * smooth(oc * 1.8));
    // 放大镜 / 选中胶囊：速度越快拉得越长
    const vel = e.sel.v, stretch = 1 + Math.min(0.5, Math.abs(vel) * 0.055), squashY = 1 - Math.min(0.14, Math.abs(vel) * 0.014);
    const lw = (L.tabW - 4 * s) * (1 + 0.34 * lift) * stretch, lh = (bh - 11 * s) * (1 + 0.52 * lift) * squashY;
    const pc = L.tabCenter(e.sel.x), lead = Math.max(-1, Math.min(1, vel * 0.02)) * 3 * s, lensC = [pc[0] + lead, pc[1] - lift * 1.5 * s];
    const pp = e.plusPress.x, pr = L.plusR * (1 - 0.11 * pp) * (1 + Math.max(-0.6, Math.min(0.6, e.open.v / 12)) * 0.05);
    const drift = 88 * s * 0.5 * (1 - Math.cos(2 * Math.PI * e.clock / LOOP)), T = clamp01(e.titleT.x), Ts = smooth(T * 1.25);
    const pf = L.panelFull, padX = 7, tp = i => e.tilePress[i].x;
    const vals = [
      [DW, DH, px, s], [DW / 2, DH / 2, DW / 2, DH / 2], [px0 + pw0 / 2, py0 + ph0 / 2, pw0 / 2, ph0 / 2], [rad, o, oc, 1 - smooth(o * 2.6)],
      [L.bar.x, L.bar.y, L.bar.w, L.bar.h], [L.plusC[0], L.plusC[1], pr, Math.PI * 0.75 * o], [lensC[0], lensC[1], lw / 2, lh / 2], [lift, 1 + 0.30 * lift, Math.max(0, 1 - lift), e.sel.x],
      [drift - T * 16 * s, drift + (1 - T) * 16 * s, Ts, PAGE_H * s], [e.titleFrom, e.titleTo, T, Math.max(150 * s, 96 * s)], [pf.x, pf.y, pf.w, pf.h], [padX, (L.bar.w - 2 * padX) / 4, L.panelTopPad, L.rowH],
      [1 - 0.18 * oc, oc * 7 * s, pp, L.tabPad], [tp(0), tp(1), tp(2), tp(3)], [tp(4), tp(5), tp(6), tp(7)], [tp(8), tp(9), tp(10), 0],
    ];
    vals.forEach((v, i) => gl.uniform4f(ul[i], v[0], v[1], v[2], v[3]));
    const pa = pages[Math.min(3, Math.max(0, e.titleFrom))], pb = pages[Math.min(3, Math.max(0, e.titleTo))];
    bind(0, pa.sharp); bind(1, pb.sharp); bind(2, pa.blur); bind(3, pb.blur);
    gl.viewport(0, 0, pw, ph); gl.drawArrays(gl.TRIANGLES, 0, 3);
  };
}
// 放进容器：按 393 × 852 的手机屏设计，整体缩放
function lensFit(W, H) { const k = Math.min((H - 24) / DH, (W * 0.9) / DW, 1); return { k, ox: (W - DW * k) / 2, oy: (H - DH * k) / 2 }; }

// —— 小程序接线 ——
Component({
  properties: { height: { type: Number, value: 640 } },
  data: { h: 640, scr: '' },
  lifetimes: {
    ready() {
      this.L = lensLayout();
      this.E = makeLens({ onHaptic: k => wx.vibrateShort({ type: k === 'select' ? 'light' : 'medium' }) });
      this.createSelectorQuery().select('.c-ln').boundingClientRect(r => {
        const H = this.data.height, F = lensFit(r.width, H);
        this.F = F;
        this.setData({ h: H, scr: `width: ${DW}px; height: ${DH}px; transform: translate(${F.ox}px, ${F.oy}px) scale(${F.k})` }, () => {
          this.measureRect();
          this.createSelectorQuery().select('#ln-gl').fields({ node: true }).exec(res => {
            const canvas = res[0] && res[0].node; if (!canvas) return;
            const info = wx.getWindowInfo ? wx.getWindowInfo() : wx.getSystemInfoSync();
            this.dpr = Math.max(0.5, Math.min(2, info.pixelRatio || 2) * F.k);
            canvas.width = Math.round(DW * this.dpr); canvas.height = Math.round(DH * this.dpr);
            this.canvas = canvas;
            try {
              // 小程序内存紧：内容页清晰图每点 1 像素
              const T = buildTextures((w, h) => wx.createOffscreenCanvas({ type: '2d', width: w, height: h }), this.L, 1);
              this.draw = makeLensGL(canvas.getContext('webgl'), T, this.L);
            } catch (e) { console.error(e); return; }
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
      this.E.update(Date.now() / 1000);
      this.draw(this.canvas.width, this.canvas.height, this.dpr, this.E);
      this.canvas.requestAnimationFrame(() => this.loop());
    },
    measureRect() { this.createSelectorQuery().select('.ln-scr').boundingClientRect(r => { if (r) this.rect = r; }).exec(); },
    pt(t) { const r = this.rect || { left: 0, top: 0 }, k = this.F.k; return [(t.clientX - r.left) / k, (t.clientY - r.top) / k]; },
    onStart(e) { this.measureRect(); if (this.draw) this.E.down(this.pt(e.touches[0]), this.L); },
    onMove(e) { if (this.draw) this.E.move(this.pt(e.touches[0]), this.L); },
    onEnd() { if (this.draw) this.E.up(Date.now() / 1000); }
  }
})
